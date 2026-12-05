-- Cover foreign-key lookups used by joins and parent-row deletes.
create index if not exists cart_items_product_id_idx
    on public.cart_items(product_id);

create index if not exists order_items_product_id_idx
    on public.order_items(product_id);

create index if not exists promotions_target_category_id_idx
    on public.promotions(target_category_id);

create index if not exists user_favorites_product_id_idx
    on public.user_favorites(product_id);
