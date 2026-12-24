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

## Product-card fallback photography

Карточки сайта используют фактическое фото из текущего Supabase Storage, если для товара сохранён `image_storage_path`. Если фото не назначено, веб-клиент выбирает локальный референс по товару или категории:
- `sites/client/assets/products/philadelphia.webp`
- `sites/client/assets/products/dragon.webp`
- `sites/client/assets/products/california.webp`
- `sites/client/assets/promo/baked-rolls.webp`
- `sites/client/assets/promo/pizza.webp`
- `sites/client/assets/promo/wok.webp`
- `sites/client/assets/promo/sets-evening.webp`

Это локальные визуальные ресурсы прототипа, не подтверждённые фотографии фактической продукции. Пустое поле изображения больше не должно приводить к произвольному пользовательскому эмодзи в карточке.

## Steam / atmosphere overlay

- `sites/client/assets/promo/steam-wisps.svg` — isolated SVG ribbons for subtle steam around the hero dish.
- Smoke is not rendered as a large blurred layer over the whole hero.
- Any SVG filter is scoped to the steam paths only; the product photograph must remain unfiltered and sharp.
- When a high-resolution food photo already contains natural steam, use that photo's steam as the primary atmosphere and reduce the overlay.

## Final cinematic home hero image

- `sites/client/assets/promo/hero-baked-rolls.webp` — dedicated optimized 960×540 photographic hero for the baked-rolls slide. It contains the natural steam and warm food lighting in the photo itself.
- The photo is rendered sharp: no CSS blur, image mask, blend mode or global haze overlay. Keep separate sparks subtle and behind/around the image only.
- Legacy low-resolution slide images remain local fallbacks for the other three carousel categories.

## Carousel photographs

The four carousel slides use one consistent dark food-photography treatment. The baked-roll hero remains a local 960×540 image. The other three slides use Pexels CDN images, resized by the CDN to a maximum width of 1920px:

| Slide | Photographer | Pexels photo |
|---|---|---|
| Sushi sets | Husien Bisky | [Photo 37417634](https://www.pexels.com/photo/elegant-sushi-platter-with-salmon-nigiri-37417634/) |
| Pizza | Husien Bisky | [Photo 37417637](https://www.pexels.com/photo/delicious-pepperoni-pizza-with-melted-cheese-37417637/) |
| Wok | Vitaliy Haiduk | [Photo 17308535](https://www.pexels.com/photo/meal-in-bowl-17308535/) |

All three photo pages identify the images as free to use under the Pexels license. The CDN URL is stored in the carousel data so the photo is loaded directly by the browser; no image files are bundled for these three slides.

## Final pizza hero replacement

The pizza carousel slide (slide 03/04) now uses a wide CDN rendition of the Pexels photograph by Jonathan Hidalgo:
- [Pexels photo 29605927 — Delicious Pepperoni Pizza Slice Being Served](https://www.pexels.com/photo/delicious-pepperoni-pizza-slice-being-served-29605927/)
- CDN rendition: `https://images.pexels.com/photos/29605927/pexels-photo-29605927/free-photo-of-delicious-pepperoni-pizza-slice-being-served.jpeg?auto=compress&dpr=1&h=750&w=1260`
- The Pexels page marks this image as free to use. The slide crop keeps the cheese-pull and pizza serving in frame.
