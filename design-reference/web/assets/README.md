# Web assets

Здесь хранятся только ресурсы клиентского и административного сайтов.

- `../screens/` — макеты и референсы.
- Фото товаров клиентского сайта загружаются из текущего публичного bucket `sushi-product-images`; копии каталога в репозитории не создаются.
- Брендовый SVG остаётся единым источником из `design-reference/brand/`; при использовании на сайте ссылаться на него, а не создавать отличающуюся версию.
- Шрифты Inter и Manrope остаются общими; лицензии находятся в `design-reference/fonts/`.
- Новые веб-баннеры сохранять в WebP, без вшитых заголовков и цен.
- Каждый новый файл описывать здесь с источником, назначением, форматом и фактом подтверждения владельцем бренда.

## Promo carousel resources

Файлы веб-слайдера находятся в `sites/client/assets/promo/` и разворачиваются вместе с клиентским сайтом:
- `sets-evening.webp` — `design-reference/promo-slider/banners/slide_01_sets_evening.webp`
- `baked-rolls.webp` — `design-reference/food-photos/food_baked_roll.webp`
- `pizza.webp` — `design-reference/food-photos/food_pepperoni.webp`
- `wok.webp` — `design-reference/food-photos/food_chicken_wok.webp`

Это локальные визуальные ресурсы с утверждённого набора прототипа. Они не означают, что изображения являются подтверждёнными фотографиями реальных блюд Sushi_Time.
