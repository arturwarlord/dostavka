-- Sushi_Time initial backend schema.
-- This migration is compatible with the current local app model.
-- Money is stored in minor units (kopecks); no client-side order submission is enabled.

begin;

create table public.categories (
    id text primary key check (id ~ '^[a-z0-9_-]+$'),
    name text not null unique,
    sort_order integer not null default 0,
    is_active boolean not null default true,
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now()
);

create table public.products (
    id text primary key check (id ~ '^[a-z0-9_-]+$'),
    category_id text not null references public.categories(id) on update cascade on delete restrict,
    name text not null,
    description text not null default '',
    price_minor bigint not null check (price_minor > 0),
    currency text not null default 'RUB' check (currency ~ '^[A-Z]{3}$'),
    weight_label text not null default '',
    portion_label text not null default '',
    emoji text not null default '',
    image_storage_path text,
    sort_order integer not null default 0,
    is_available boolean not null default true,
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now()
);

create table public.promotions (
    id text primary key check (id ~ '^[a-z0-9_-]+$'),
    title text not null,
    subtitle text not null default '',
    image_storage_path text,
    target_category_id text references public.categories(id) on update cascade on delete set null,
    starts_at timestamptz,
    ends_at timestamptz,
    sort_order integer not null default 0,
    is_active boolean not null default false,
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now(),
    constraint promotions_valid_period check (
        starts_at is null or ends_at is null or ends_at > starts_at
    )
);

-- The authenticated phone number remains owned by Supabase Auth.
-- It is deliberately not duplicated into a client-editable profile column.
create table public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    full_name text not null default '' check (char_length(full_name) <= 60),
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now()
);

create table public.addresses (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    label text not null default 'Дом' check (char_length(label) between 1 and 40),
    address_line text not null check (char_length(btrim(address_line)) >= 5),
    apartment text not null default '',
    entrance text not null default '',
    floor text not null default '',
    intercom text not null default '',
    courier_comment text not null default '',
    is_default boolean not null default false,
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now()
);

create unique index addresses_one_default_per_user_idx
    on public.addresses(user_id)
    where is_default = true;

create table public.user_favorites (
    user_id uuid not null references auth.users(id) on delete cascade,
    product_id text not null references public.products(id) on delete cascade,
    created_at timestamptz not null default pg_catalog.now(),
    primary key (user_id, product_id)
);

create table public.cart_items (
    user_id uuid not null references auth.users(id) on delete cascade,
    product_id text not null references public.products(id) on delete cascade,
    quantity integer not null check (quantity between 1 and 99),
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now(),
    primary key (user_id, product_id)
);

create table public.orders (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete restrict,
    status text not null default 'pending'
        check (status in ('pending', 'confirmed', 'preparing', 'ready', 'delivering', 'completed', 'cancelled')),
    fulfillment_method text not null
        check (fulfillment_method in ('delivery', 'pickup')),
    recipient_name text not null
        check (char_length(btrim(recipient_name)) between 2 and 60),
    recipient_phone text not null
        check (recipient_phone ~ '^\+[0-9]{10,15}$'),
    address_line text,
    apartment text not null default '',
    entrance text not null default '',
    floor text not null default '',
    intercom text not null default '',
    courier_comment text not null default '',
    restaurant_comment text not null default ''
        check (char_length(restaurant_comment) <= 300),
    payment_preference text not null
        check (payment_preference in ('cash_on_receipt', 'card_on_receipt')),
    currency text not null default 'RUB' check (currency ~ '^[A-Z]{3}$'),
    items_subtotal_minor bigint not null check (items_subtotal_minor >= 0),
    delivery_fee_minor bigint check (delivery_fee_minor is null or delivery_fee_minor >= 0),
    total_minor bigint check (total_minor is null or total_minor >= items_subtotal_minor),
    created_at timestamptz not null default pg_catalog.now(),
    updated_at timestamptz not null default pg_catalog.now(),
    constraint orders_delivery_address_required check (
        fulfillment_method <> 'delivery'
        or char_length(btrim(coalesce(address_line, ''))) >= 5
    ),
    constraint orders_total_matches_components check (
        total_minor is null
        or delivery_fee_minor is null
        or total_minor = items_subtotal_minor + delivery_fee_minor
    )
);

create table public.order_items (
    id uuid primary key default gen_random_uuid(),
    order_id uuid not null references public.orders(id) on delete cascade,
    product_id text references public.products(id) on delete set null,
    product_name text not null,
    unit_price_minor bigint not null check (unit_price_minor >= 0),
    quantity integer not null check (quantity between 1 and 99),
    line_total_minor bigint generated always as (unit_price_minor * quantity) stored,
    created_at timestamptz not null default pg_catalog.now()
);

create index products_category_sort_idx
    on public.products(category_id, sort_order);
create index promotions_active_sort_idx
    on public.promotions(is_active, sort_order);
create index addresses_user_created_idx
    on public.addresses(user_id, created_at desc);
create index favorites_user_created_idx
    on public.user_favorites(user_id, created_at desc);
create index cart_items_user_idx
    on public.cart_items(user_id);
create index orders_user_created_idx
    on public.orders(user_id, created_at desc);
create index order_items_order_idx
    on public.order_items(order_id);

create or replace function public.touch_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at := pg_catalog.now();
    return new;
end;
$$;

create trigger profiles_touch_updated_at
    before update on public.profiles
    for each row execute function public.touch_updated_at();

create trigger addresses_touch_updated_at
    before update on public.addresses
    for each row execute function public.touch_updated_at();

create trigger cart_items_touch_updated_at
    before update on public.cart_items
    for each row execute function public.touch_updated_at();

create trigger orders_touch_updated_at
    before update on public.orders
    for each row execute function public.touch_updated_at();

revoke all on function public.touch_updated_at() from public;

alter table public.categories enable row level security;
alter table public.products enable row level security;
alter table public.promotions enable row level security;

create policy "Anyone can read active categories"
    on public.categories for select to anon, authenticated
    using (is_active);

create policy "Anyone can read available products"
    on public.products for select to anon, authenticated
    using (is_available);

create policy "Anyone can read current promotions"
    on public.promotions for select to anon, authenticated
    using (
        is_active
        and (starts_at is null or starts_at <= pg_catalog.now())
        and (ends_at is null or ends_at > pg_catalog.now())
    );

alter table public.profiles enable row level security;
alter table public.addresses enable row level security;
alter table public.user_favorites enable row level security;
alter table public.cart_items enable row level security;

create policy "Users can read their own profile"
    on public.profiles for select to authenticated
    using (id = (select auth.uid()));

create policy "Users can create their own profile"
    on public.profiles for insert to authenticated
    with check (id = (select auth.uid()));

create policy "Users can update their own profile"
    on public.profiles for update to authenticated
    using (id = (select auth.uid()))
    with check (id = (select auth.uid()));

create policy "Users can read their own addresses"
    on public.addresses for select to authenticated
    using (user_id = (select auth.uid()));

create policy "Users can create their own addresses"
    on public.addresses for insert to authenticated
    with check (user_id = (select auth.uid()));

create policy "Users can update their own addresses"
    on public.addresses for update to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

create policy "Users can delete their own addresses"
    on public.addresses for delete to authenticated
    using (user_id = (select auth.uid()));

create policy "Users can read their own favorites"
    on public.user_favorites for select to authenticated
    using (user_id = (select auth.uid()));

create policy "Users can add their own favorites"
    on public.user_favorites for insert to authenticated
    with check (user_id = (select auth.uid()));

create policy "Users can remove their own favorites"
    on public.user_favorites for delete to authenticated
    using (user_id = (select auth.uid()));

create policy "Users can read their own cart"
    on public.cart_items for select to authenticated
    using (user_id = (select auth.uid()));

create policy "Users can add items to their own cart"
    on public.cart_items for insert to authenticated
    with check (user_id = (select auth.uid()));

create policy "Users can update their own cart"
    on public.cart_items for update to authenticated
    using (user_id = (select auth.uid()))
    with check (user_id = (select auth.uid()));

create policy "Users can remove items from their own cart"
    on public.cart_items for delete to authenticated
    using (user_id = (select auth.uid()));

alter table public.orders enable row level security;
alter table public.order_items enable row level security;

create policy "Users can read their own orders"
    on public.orders for select to authenticated
    using (user_id = (select auth.uid()));

create policy "Users can read items from their own orders"
    on public.order_items for select to authenticated
    using (
        exists (
            select 1
            from public.orders
            where public.orders.id = order_items.order_id
              and public.orders.user_id = (select auth.uid())
        )
    );

grant usage on schema public to anon, authenticated;
grant select on public.categories, public.products, public.promotions to anon, authenticated;
grant select, insert, update on public.profiles to authenticated;
grant select, insert, update, delete on public.addresses, public.user_favorites, public.cart_items to authenticated;
grant select on public.orders, public.order_items to authenticated;

insert into public.categories (id, name, sort_order) values
    ('rolls', 'Роллы', 1),
    ('sushi', 'Суши', 2),
    ('pizza', 'Пицца', 3),
    ('wok', 'Вок', 4),
    ('sets', 'Сеты', 5),
    ('drinks', 'Напитки', 6);

insert into public.products (
    id, category_id, name, description, price_minor, currency,
    weight_label, portion_label, emoji, sort_order
) values
    ('philadelphia', 'rolls', 'Филадельфия', 'Лосось, сливочный сыр, огурец', 49000, 'RUB', '250 г', '8 шт.', '🍣', 1),
    ('dragon', 'rolls', 'Дракон', 'Угорь, сливочный сыр, огурец, унаги', 65000, 'RUB', '280 г', '8 шт.', '🍱', 2),
    ('california', 'rolls', 'Калифорния', 'Краб, авокадо, огурец, икра тобико', 45000, 'RUB', '240 г', '8 шт.', '🍥', 3),
    ('baked', 'rolls', 'Запечённый ролл', 'Лосось, сырный соус, нори', 52000, 'RUB', '270 г', '8 шт.', '🍣', 4),
    ('pepperoni', 'pizza', 'Пепперони', 'Моцарелла, пепперони, томатный соус', 59000, 'RUB', '550 г', '30 см', '🍕', 5),
    ('wok', 'wok', 'Вок с курицей', 'Лапша, овощи, курица, соус', 42000, 'RUB', '350 г', '1 порц.', '🍜', 6),
    ('nigiri', 'sushi', 'Нигири с лососем', 'Рис, свежий лосось', 19000, 'RUB', '70 г', '2 шт.', '🍣', 7),
    ('set', 'sets', 'Сет Фирменный', 'Ассорти популярных роллов', 149000, 'RUB', '900 г', '32 шт.', '🍱', 8);

commit;
