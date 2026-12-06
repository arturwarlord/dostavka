begin;

-- Admin identities are explicitly provisioned by the project owner.
-- App clients can read only their own active membership; they cannot grant roles.
create table if not exists public.admin_users (
    user_id uuid primary key references auth.users(id) on delete cascade,
    role text not null check (role in ('owner', 'manager', 'operator')),
    is_active boolean not null default true,
    created_at timestamptz not null default pg_catalog.now()
);

alter table public.admin_users enable row level security;

drop policy if exists "Admins can read their own membership" on public.admin_users;
create policy "Admins can read their own membership"
    on public.admin_users for select to authenticated
    using (user_id = (select auth.uid()));

grant select on public.admin_users to authenticated;

create or replace function public.has_admin_role(allowed_roles text[])
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1
        from public.admin_users au
        where au.user_id = (select auth.uid())
          and au.is_active = true
          and au.role = any (allowed_roles)
    );
$$;

revoke all on function public.has_admin_role(text[]) from public, anon;
grant execute on function public.has_admin_role(text[]) to authenticated;

-- Menu operators can manage catalog content, but only owner/manager can edit it.
drop policy if exists "Managers can manage categories" on public.categories;
create policy "Managers can manage categories"
    on public.categories for all to authenticated
    using (public.has_admin_role(array['owner', 'manager']))
    with check (public.has_admin_role(array['owner', 'manager']));

drop policy if exists "Managers can manage products" on public.products;
create policy "Managers can manage products"
    on public.products for all to authenticated
    using (public.has_admin_role(array['owner', 'manager']))
    with check (public.has_admin_role(array['owner', 'manager']));

drop policy if exists "Managers can manage promotions" on public.promotions;
create policy "Managers can manage promotions"
    on public.promotions for all to authenticated
    using (public.has_admin_role(array['owner', 'manager']))
    with check (public.has_admin_role(array['owner', 'manager']));

grant insert, update on public.categories, public.products to authenticated;
grant insert, update, delete on public.promotions to authenticated;

-- All active admin roles can view the complete order queue and its line items.
drop policy if exists "Admins can read all orders" on public.orders;
create policy "Admins can read all orders"
    on public.orders for select to authenticated
    using (public.has_admin_role(array['owner', 'manager', 'operator']));

drop policy if exists "Admins can update order status" on public.orders;
create policy "Admins can update order status"
    on public.orders for update to authenticated
    using (public.has_admin_role(array['owner', 'manager', 'operator']))
    with check (public.has_admin_role(array['owner', 'manager', 'operator']));

drop policy if exists "Admins can read all order items" on public.order_items;
create policy "Admins can read all order items"
    on public.order_items for select to authenticated
    using (public.has_admin_role(array['owner', 'manager', 'operator']));

grant update (status) on public.orders to authenticated;

-- Public product imagery is readable by the customer app; only managers can change it.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'sushi-product-images',
    'sushi-product-images',
    true,
    5242880,
    array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update
set public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "Anyone can view Sushi_Time product images" on storage.objects;
create policy "Anyone can view Sushi_Time product images"
    on storage.objects for select to anon, authenticated
    using (bucket_id = 'sushi-product-images');

drop policy if exists "Managers can upload Sushi_Time product images" on storage.objects;
create policy "Managers can upload Sushi_Time product images"
    on storage.objects for insert to authenticated
    with check (
        bucket_id = 'sushi-product-images'
        and public.has_admin_role(array['owner', 'manager'])
    );

drop policy if exists "Managers can update Sushi_Time product images" on storage.objects;
create policy "Managers can update Sushi_Time product images"
    on storage.objects for update to authenticated
    using (
        bucket_id = 'sushi-product-images'
        and public.has_admin_role(array['owner', 'manager'])
    )
    with check (
        bucket_id = 'sushi-product-images'
        and public.has_admin_role(array['owner', 'manager'])
    );

drop policy if exists "Managers can delete Sushi_Time product images" on storage.objects;
create policy "Managers can delete Sushi_Time product images"
    on storage.objects for delete to authenticated
    using (
        bucket_id = 'sushi-product-images'
        and public.has_admin_role(array['owner', 'manager'])
    );

commit;