drop policy if exists "Admins can read all categories" on public.categories;
create policy "Admins can read all categories"
    on public.categories for select to authenticated
    using (public.has_admin_role(array['owner', 'manager', 'operator']));

drop policy if exists "Admins can read all products" on public.products;
create policy "Admins can read all products"
    on public.products for select to authenticated
    using (public.has_admin_role(array['owner', 'manager', 'operator']));

drop policy if exists "Admins can read all promotions" on public.promotions;
create policy "Admins can read all promotions"
    on public.promotions for select to authenticated
    using (public.has_admin_role(array['owner', 'manager', 'operator']));