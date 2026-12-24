# Sushi_Time — asset manifest

## GitHub source assets
| Asset | Path | Purpose |
|---|---|---|
| Brand mark | `brand/logo-mark.svg` | Основной знак бренда |
| Android icon concept | `brand/app-icon.svg` | Векторный концепт иконки |
| Navigation SVG symbols | `icons/navigation.svg` | Домой, меню, корзина, заказы, профиль |
| Design tokens | `design-tokens.json` | Палитра, шрифты, размеры, компоненты |
| Font source list | `font-sources.md` | Официальные источники Inter и Manrope |
| Screen storyboard | `screens/android-screens.svg` | Редактируемый векторный набор экранов |
| Design system spec | `design-system.md` | Правила применения визуального языка |
| Screen specs | `screen-specs.md` | Состав и состояния экранов |
| Promo slider spec | `promo-slider/slider-spec.md` | Геометрия, жесты, автопрокрутка и навигация слайдера |
| Promo slider copy | `promo-slider/banner-copy.md` | Тексты четырёх карточек без неподтверждённых скидок |
| Promo card component | `promo-slider/components/promo-card.svg` | Редактируемый SVG-референс карточки |
| Promo slide image | `promo-slider/banners/slide_01_sets_evening.webp` | Широкий визуал для карточки сетов |

## Generated visual references
В чате созданы подробные растровые дизайн-доски с экранными макетами. Они доступны в архиве `Sushi_Time_design_concepts.zip` и отдельными файлами в переписке.
Для промо-слайдера новый широкий WebP-баннер закоммичен в GitHub и дублируется в Android drawable resources. Остальные слайды повторно используют существующие локальные фотографии блюд; исходники повторно не дублируются.

## Food photo assets
Векторно/растровая демонстрационная подборка WebP находится в `food-photos/` и используется Android-прототипом из `app/src/main/res/drawable-nodpi/`:
- `food_philadelphia.webp` — Philadelphia roll
- `food_dragon.webp` — Dragon roll
- `food_california.webp` — California roll
- `food_baked_roll.webp` — baked roll
- `food_pepperoni.webp` — pepperoni pizza
- `food_chicken_wok.webp` — chicken wok

Эти изображения созданы специально для прототипа и являются демонстрационными визуальными референсами, не фотографиями фактических блюд компании. Для релиза их нужно заменить подтверждёнными фотографиями Sushi_Time в согласованных ракурсах и размерах.

## Fonts
Шрифтовая пара: Manrope (display) + Inter (UI). Официальные источники и лицензии описаны в `font-sources.md`. Файлы шрифтов не копируются в проект до фиксации конкретной версии и сохранения лицензионных файлов OFL.

## Web design assets
| Asset | Path | Purpose |
|---|---|---|
| Web design overview | `web/screens/client-site-overview.webp` | Общий визуальный референс клиентского сайта: главная, меню, карточка товара, корзина, оформление, заказы и профиль |
| Web design tokens | `web/design-tokens.json` | Отдельная палитра, типографика, геометрия и motion для сайтов |
| Client website specification | `web/client-site-spec.md` | Правила и состояния клиентских страниц |
| Web assets README | `web/assets/README.md` | Правила хранения веб-ресурсов |

## Client website — local promo images
| Asset | Path | Purpose |
|---|---|---|
| Sets promo | `sites/client/assets/promo/sets-evening.webp` | Первый слайд «Сеты для хорошего вечера» |
| Baked rolls promo | `sites/client/assets/promo/baked-rolls.webp` | Второй слайд «Запечённые роллы» |
| Pizza promo | `sites/client/assets/promo/pizza.webp` | Третий слайд «Пицца, которой хочется делиться» |
| Wok promo | `sites/client/assets/promo/wok.webp` | Четвёртый слайд «Вок для вкусного перерыва» |

## Website product photography
| Asset | Path | Purpose |
|---|---|---|
| Philadelphia fallback | `sites/client/assets/products/philadelphia.webp` | Фото для позиции «Филадельфия» и категории «Суши» |
| Dragon fallback | `sites/client/assets/products/dragon.webp` | Фото для позиции «Дракон» |
| California fallback | `sites/client/assets/products/california.webp` | Фото для позиции «Калифорния» |
| Category fallbacks | `sites/client/assets/promo/` | Локальные фото для роллов, пиццы, вока и сетов |

## Atmosphere resources
| Asset | Path | Purpose |
|---|---|---|
| Steam wisps | `sites/client/assets/promo/steam-wisps.svg` | Localized narrow steam strands; effects are confined to the SVG only, not the underlying food photo |

## Approved cinematic storefront hero
| Asset | Path | Purpose |
|---|---|---|
| Baked-rolls cinematic hero | `sites/client/assets/promo/hero-baked-rolls.webp` | High-contrast full-width slide 02 background photograph with natural steam and dark text space on the left |

## Carousel category photography
| Slide | Source | Use |
|---|---|---|
| Sushi sets | [Pexels 37417634](https://www.pexels.com/photo/elegant-sushi-platter-with-salmon-nigiri-37417634/) | Dark slate sushi platter |
| Pizza | [Pexels 37417637](https://www.pexels.com/photo/delicious-pepperoni-pizza-with-melted-cheese-37417637/) | Pepperoni pizza on a dark background |
| Wok | [Pexels 17308535](https://www.pexels.com/photo/meal-in-bowl-17308535/) | Sesame chicken and noodles in a black bowl |

| Pizza banner (updated) | [Pexels 29605927](https://www.pexels.com/photo/delicious-pepperoni-pizza-slice-being-served-29605927/) | Wide cheese-pull hero image for slide 03/04 |
