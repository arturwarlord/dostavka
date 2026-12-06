begin;

alter table public.orders
    add column if not exists client_request_id uuid;

create unique index if not exists orders_user_client_request_unique_idx
    on public.orders(user_id, client_request_id);

create or replace function public.create_order(
    p_request_id uuid,
    p_fulfillment_method text,
    p_recipient_name text,
    p_recipient_phone text,
    p_address_line text,
    p_apartment text,
    p_entrance text,
    p_floor text,
    p_intercom text,
    p_courier_comment text,
    p_restaurant_comment text,
    p_payment_preference text,
    p_items jsonb
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user_id uuid;
    v_requested_count integer;
    v_valid_count integer;
    v_distinct_count integer;
    v_subtotal bigint;
    v_order_id uuid;
begin
    v_user_id := auth.uid();

    if v_user_id is null then
        raise exception using errcode = '42501', message = 'Authentication required.';
    end if;

    if p_request_id is null then
        raise exception using errcode = '22023', message = 'Request identifier is required.';
    end if;

    -- Idempotency: a retry of the same submission returns the original order.
    select id into v_order_id
    from public.orders
    where user_id = v_user_id
      and client_request_id = p_request_id;

    if v_order_id is not null then
        return v_order_id;
    end if;

    if p_fulfillment_method not in ('delivery', 'pickup') then
        raise exception using errcode = '22023', message = 'Invalid fulfillment method.';
    end if;

    if pg_catalog.char_length(pg_catalog.btrim(coalesce(p_recipient_name, ''))) not between 2 and 60 then
        raise exception using errcode = '22023', message = 'Recipient name is invalid.';
    end if;

    if p_recipient_phone !~ '^[+][0-9]{10,15}$' then
        raise exception using errcode = '22023', message = 'Recipient phone is invalid.';
    end if;

    if p_fulfillment_method = 'delivery'
       and pg_catalog.char_length(pg_catalog.btrim(coalesce(p_address_line, ''))) < 5 then
        raise exception using errcode = '22023', message = 'Delivery address is required.';
    end if;

    if p_payment_preference not in ('cash_on_receipt', 'card_on_receipt') then
        raise exception using errcode = '22023', message = 'Invalid payment preference.';
    end if;

    if pg_catalog.char_length(coalesce(p_restaurant_comment, '')) > 300 then
        raise exception using errcode = '22023', message = 'Restaurant comment is too long.';
    end if;

    if pg_catalog.jsonb_typeof(p_items) <> 'array'
       or pg_catalog.jsonb_array_length(p_items) < 1
       or pg_catalog.jsonb_array_length(p_items) > 30 then
        raise exception using errcode = '22023', message = 'Order must contain between 1 and 30 products.';
    end if;

    if exists (
        select 1
        from pg_catalog.jsonb_to_recordset(p_items) as item(product_id text, quantity integer)
        where coalesce(item.product_id, '') = ''
           or item.quantity is null
           or item.quantity < 1
           or item.quantity > 99
    ) then
        raise exception using errcode = '22023', message = 'An order item is invalid.';
    end if;

    select
        count(*)::integer,
        count(product.id)::integer,
        count(distinct item.product_id)::integer,
        coalesce(pg_catalog.sum(product.price_minor::numeric * item.quantity)::bigint, 0)
    into v_requested_count, v_valid_count, v_distinct_count, v_subtotal
    from pg_catalog.jsonb_to_recordset(p_items) as item(product_id text, quantity integer)
    left join public.products as product
        on product.id = item.product_id
       and product.is_available = true
       and product.currency = 'RUB';

    if v_requested_count <> v_valid_count then
        raise exception using errcode = '22023', message = 'One or more products are unavailable.';
    end if;

    if v_requested_count <> v_distinct_count then
        raise exception using errcode = '22023', message = 'Duplicate products must be combined into one item.';
    end if;

    insert into public.orders (
        user_id,
        client_request_id,
        status,
        fulfillment_method,
        recipient_name,
        recipient_phone,
        address_line,
        apartment,
        entrance,
        floor,
        intercom,
        courier_comment,
        restaurant_comment,
        payment_preference,
        currency,
        items_subtotal_minor,
        delivery_fee_minor,
        total_minor
    )
    values (
        v_user_id,
        p_request_id,
        'pending',
        p_fulfillment_method,
        pg_catalog.btrim(p_recipient_name),
        p_recipient_phone,
        nullif(pg_catalog.btrim(coalesce(p_address_line, '')), ''),
        coalesce(p_apartment, ''),
        coalesce(p_entrance, ''),
        coalesce(p_floor, ''),
        coalesce(p_intercom, ''),
        coalesce(p_courier_comment, ''),
        coalesce(p_restaurant_comment, ''),
        p_payment_preference,
        'RUB',
        v_subtotal,
        case when p_fulfillment_method = 'pickup' then 0 else null end,
        case when p_fulfillment_method = 'pickup' then v_subtotal else null end
    )
    on conflict (user_id, client_request_id) do nothing
    returning id into v_order_id;

    if v_order_id is null then
        select id into v_order_id
        from public.orders
        where user_id = v_user_id
          and client_request_id = p_request_id;
        return v_order_id;
    end if;

    insert into public.order_items (
        order_id,
        product_id,
        product_name,
        unit_price_minor,
        quantity
    )
    select
        v_order_id,
        product.id,
        product.name,
        product.price_minor,
        item.quantity
    from pg_catalog.jsonb_to_recordset(p_items) as item(product_id text, quantity integer)
    join public.products as product
      on product.id = item.product_id
     and product.is_available = true
     and product.currency = 'RUB';

    return v_order_id;
end;
$$;

revoke all on function public.create_order(
    uuid, text, text, text, text, text, text, text, text, text, text, text, jsonb
) from public, anon;

grant execute on function public.create_order(
    uuid, text, text, text, text, text, text, text, text, text, text, text, jsonb
) to authenticated;

commit;