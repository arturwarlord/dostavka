-- Web clients: least-privilege access and live updates.
-- Apply only after reviewing against the current production schema.
begin;

-- A customer must never be able to create or alter order rows through the Data API.
-- The SECURITY DEFINER create_order() routine remains the only client order-creation path.
revoke all on table public.orders from anon, authenticated;
revoke all on table public.order_items from anon, authenticated;
revoke all on table public.admin_users from anon, authenticated;

grant select on table public.orders, public.order_items to authenticated;
grant update (status) on table public.orders to authenticated;
grant select on table public.admin_users to authenticated;

-- SECURITY DEFINER entry points should not be executable by anonymous visitors.
revoke all on function public.create_order(
  uuid, text, text, text, text, text, text, text, text, text, text, text, jsonb
) from public, anon;
grant execute on function public.create_order(
  uuid, text, text, text, text, text, text, text, text, text, text, text, jsonb
) to authenticated;

revoke all on function public.has_admin_role(text[]) from public, anon;
grant execute on function public.has_admin_role(text[]) to authenticated;

-- Enable Postgres Changes for the tables used by the two web sites.
do $$
begin
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'orders'
  ) then
    alter publication supabase_realtime add table public.orders;
  end if;
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'products'
  ) then
    alter publication supabase_realtime add table public.products;
  end if;
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'promotions'
  ) then
    alter publication supabase_realtime add table public.promotions;
  end if;
end;
$$;

commit;
