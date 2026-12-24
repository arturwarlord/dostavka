# Sushi_Time — Client Website Specification

Визуальное направление зафиксировано референсом `screens/client-site-overview.webp`. Эта спецификация относится к клиентскому сайту, не к Android-приложению и не к административной панели.

## 1. Общая оболочка

- Брендовый знак и название Sushi_Time слева.
- Desktop-навигация ведёт только на реально существующие страницы приложения: Главная, Меню, Избранное, Мои заказы.
- Справа доступны поиск, профиль и корзина с актуальным счётчиком.
- На мобильном — компактная шапка и фиксированная нижняя навигация.
- Фон графитовый; оранжевый — для главного действия, активного пункта и важных интерактивных состояний.
- Не добавлять несуществующие бизнес-разделы и ссылки только ради совпадения с картинкой.

## 2. Главная

- Широкий hero-блок: брендовый eyebrow, крупный заголовок, короткий текст, кнопка «Открыть меню» и крупное изображение блюда или действующего баннера.
- Под hero — небольшая строка преимуществ. Показывать только нейтральные, подтверждённые описания; не обещать время доставки, которого нет в настройках ресторана.
- Категории — компактная сетка с символом, названием и переходом в выбранную категорию.
- Популярное — карточки реальных доступных товаров.
- Акции — только из активных записей Supabase и в пределах дат показа.

## 3. Каталог

- Заголовок раздела, поле поиска и сортировка.
- Категории доступны в горизонтальном ряду фильтров.
- Счётчик результатов отражает фактически отображаемые позиции.
- Карточка: изображение, название, краткое описание, вес/порция, реальная цена, избранное и добавление в корзину.
- Количество в карточке синхронизировано с корзиной.
- Фото берутся из действующего bucket `sushi-product-images`; если фото отсутствует — показывается существующий emoji fallback.

## 4. Карточка товара

- Крупное фото, название, состав/описание, размер порции и цена.
- Кнопка добавления или счётчик количества.
- Кнопка избранного остаётся отдельной от добавления в корзину.

## 5. Корзина

- Список товаров с миниатюрами, количеством, единичной и суммарной стоимостью.
- Комментарий ресторану.
- Отдельный блок итога и переход к оформлению.
- Стоимость доставки и итог не придумывать: показывать уточнение до получения подтверждённых данных.

## 6. Оформление заказа

- Переключатель доставки и самовывоза.
- Имя и телефон, адрес и детали адреса, комментарий курьеру, комментарий ресторану.
- Предпочтение оплаты и явно обозначенные текущие ограничения онлайн-оплаты.
- Сводка состава заказа, подтверждение.
- Существующие проверки полей и вызов `create_order()` сохранить без изменения.

## 7. Заказы и отслеживание

- Список заказов, дата, состав, сумма и текстовый статус.
- Индикатор шагов только визуально отражает статус из базы.
- Не добавлять фиктивные ETA или неподтверждённые этапы.

## 8. Профиль и вход

- Вход по номеру телефона и SMS-коду через Supabase Auth.
- Личные данные, сохранённые адреса, избранное и история заказов.
- Сохранить текущие действия и правила авторизации.

## 9. Адаптивность

- Desktop: контент до 1360px, четыре карточки товара в строке при достаточной ширине.
- Tablet: 2–3 карточки, уплотнённая шапка и сетки.
- Mobile: две карточки товара в строке, горизонтальная прокрутка фильтров, нижняя навигация, крупные зоны нажатия.
- Не допускать горизонтального переполнения, наложения кнопок или обрезания цены/счётчика.

## 10. Технические ограничения

- Сохранять существующие data-атрибуты, ID элементов, обработчики кликов и Supabase-запросы.
- Визуальные изменения не должны менять схему данных, RLS, расчёт цены, содержимое заказа или статусы.
- Не хранить секретные ключи в браузерном коде.
- Вёрстка должна оставаться простой статической HTML/CSS/ESM-структурой текущего проекта.

## 11. Главный промо-слайдер

- Использовать четыре утверждённых карточки из `design-reference/promo-slider/slider-spec.md` и `banner-copy.md`.
- На сайте изображения хранить локально в `sites/client/assets/promo/`; путь не должен зависеть от внешнего фотохостинга.
- Порядок: Сеты → Запечённые роллы → Пицца → Вок.
- Автопрокрутка — 5 секунд; переход — плавный, около 760 мс.
- Поддерживать стрелки, точки-индикаторы, горизонтальный свайп/drag и паузу после ручного переключения.
- Карточка и CTA ведут в существующую категорию меню. Не менять корзину или избранное.
- Не использовать фото случайного первого товара в качестве hero; у каждого слайда свой закреплённый ресурс.
- На мобильном показывать одну карточку, заголовок не более двух строк, CTA и индикатор должны оставаться видимыми.

## 12. Фотографии и featured products

- Карточки используют загруженное фото товара из Supabase Storage.
- Если фото не загружено, показывается локальный визуальный ресурс по ID товара или категории вместо случайного emoji.
- Главный блок «Популярное» предпочитает базовые позиции: сет, Филадельфия, Пепперони и Вок с курицей. Если таких позиций нет, используется общий список каталога.
- Цены, названия и наличие всегда читаются из Supabase; изображения не меняют коммерческие данные.
- Пользовательские фото товаров сохраняют приоритет над fallback-изображениями. Неверное пользовательское фото нужно заменить через админ-панель, а не подменять в базе автоматически.

## 13. Full-screen premium home hero

- Главный promo-слайдер занимает всю ширину окна браузера от края до края.
- Высота desktop — доступная высота окна за вычетом верхней шапки; мобильная высота учитывает нижнюю навигацию.
- Фото блюда размещается крупно справа с мягкой маской краёв и глубокой тенью, заголовок и CTA — слева.
- Атмосфера: лёгкий пар/дым из полупрозрачных слоёв, тёплые засветки, несколько деликатных искр и фирменная печать.
- Эффекты не должны ухудшать контраст текста, закрывать блюдо или мешать элементам управления.
- Дым и пар реализованы CSS-анимациями; учитывать `prefers-reduced-motion`.
- Категории, популярное и акции остаются ниже hero и доступны обычной прокруткой.

## 14. Steam and photo clarity

- Do not use page-wide or hero-wide Gaussian blur for smoke.
- Use small, local wisps (for example `steam-wisps.svg`) over the food area. Their blur/noise filters must apply only to the SVG paths.
- Do not apply `mix-blend-mode:lighten`, blur, soft masks, or filter stacks to the main food image unless a specific asset requires them.
- Food image should be shown without an active zoom animation; preserve detail during slide transitions.

## 15. Complete cinematic storefront theme — approved screenshot

The client site uses a single coherent black-and-ember visual system across all pages. The supplied visual reference is the authority for styling.

### Global frame
- Header is a 64px near-black strip, logo at left, pill navigation centered, search/profile/cart controls at right.
- Page backdrop is near-black (#050505) with restrained warm orange ambient glows near the outer edges.
- Panels are charcoal with fine warm-grey borders; orange is reserved for primary actions, active navigation, and small highlights.

### Home hero
- Full bleed, edge-to-edge photographic carousel directly under the header. Desktop hero height is clamped around 580–735px; mobile uses available viewport height.
- Current initial state is slide 02/04, "Запечённые роллы".
- Image resource: `sites/client/assets/promo/hero-baked-rolls.webp`. It fills the right 76% of the desktop hero and keeps the natural steam in the photographic scene.
- The image must never have CSS blur, Gaussian blur, soft masks, blend mode, or filter effects applied to it. Do not cover it with broad blurred smoke gradients.
- Left side stays nearly black for the promotional eyebrow, two-line headline, orange italic accent line, subtitle and orange CTA.
- Top-right brand stamp and vertical collection label remain restrained, using translucent black surfaces and thin borders.
- Controls sit near lower left and right edges. Carousel retains arrows, dots, manual controls, touch swipe and automatic switching.
- Benefits panel overlaps the lower hero border, centered at about 72% page width. Three items: fast delivery, promotions/sets, and payment methods.
- Category heading begins after the overlapping benefit panel; desktop category cards use a five-column grid with dark surfaces and food imagery on the right.
- Popular products and the rest of the site use the same surface, border, typography and orange-accent system.

### Other storefront pages
- Menu, product details, favourites, cart, checkout, orders, account and dialogs must inherit the same black/charcoal/orange theme.
- Keep existing data, prices, authentication, cart, order and Supabase logic unchanged while styling.
- Respect reduced-motion preferences.

## Carousel image coverage

All four current carousel categories have a dedicated high-quality photograph. The baked-roll slide uses the local image `sites/client/assets/promo/hero-baked-rolls.webp`; the sets, pizza and wok slides use Pexels CDN photographs linked in `design-reference/web/assets/README.md`. These external photographs are rendered as ordinary image elements in the same full-bleed hero frame. Keep the existing dark shade overlay, right-side crop, headline zone and carousel controls. Avoid adding blur or masks to the food image.

### Header utility controls and updated pizza slide

- Desktop navigation labels remain text-only. Search and profile utility actions use compact text controls (“Поиск”, “Профиль”), without pictograms; the underlying click actions remain connected.
- Mobile retains the compact header treatment with utility text controls hidden at narrow widths.
- Slide 03/04 is titled “Ароматная пицца” and uses a wide Pexels cheese-pull photograph by Jonathan Hidalgo (photo 29605927). Keep the same dark fade, sharp food image, warm ember accents, and CTA behavior.
