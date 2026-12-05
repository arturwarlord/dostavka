# Sushi_Time

Нативное Android-приложение доставки суши, роллов, пиццы и других блюд.

## Дизайн
Утверждена комбинация **C — Premium Delivery** (структура экранов и пользовательский путь) + **B — Premium Brand** (фирменный знак и палитра).

- [Дизайн-референсы](design-reference/README.md)
- [Финальная дизайн-система](design-reference/design-system.md)
- [Спецификация экранов](design-reference/screen-specs.md)
- [Поток авторизации и регистрации](design-reference/auth-flow.md)
- [Спецификация промо-слайдера](design-reference/promo-slider/slider-spec.md)
- [Спецификация корзины и оформления](design-reference/cart-checkout/cart-checkout-spec.md)
- [Подключение Supabase к Android](design-reference/backend/supabase-android.md)
- [Редактируемый SVG storyboard](design-reference/screens/android-screens.svg)

## Android-приложение
- Kotlin + Jetpack Compose.
- Min SDK 26, compile SDK 37.1, target SDK 36.
- Текущая версия разработки: 0.4.6 (versionCode 12); SMS-вход подключён через Supabase Auth.
- Нижняя навигация: Главная / Меню / Корзина / Заказы / Профиль.
- Каталог: категории, поиск, сортировка по популярности/цене/названию через одну верхнюю кнопку фильтров; дублирующий переключатель сортировки над списком блюд убран.
- В карточках меню после первого добавления блюда появляется общий счётчик `− / количество / +`; он синхронизирован с главной, экраном блюда и корзиной. При уменьшении до нуля возвращается кнопка `+`.
- Избранное: отдельная страница, удаление из списка и добавление в корзину.
- Корзина и избранное сохраняются локально на устройстве.
- Корзина: изменение количества, удаление отдельной позиции, очистка всего заказа с подтверждением, комментарий ресторану до 300 символов и сводка суммы товаров.
- Оформление: доставка/самовывоз, контактное имя и телефон, адрес и детали подъезда, отдельный комментарий курьеру, предпочтение по способу оплаты и проверка заполненности полей.
- Комментарий к заказу сохраняется локально; контактные данные и адрес находятся только в текущем сеансе. Стоимость доставки не выдумывается и остаётся к уточнению по адресу.
- На главной в карточках популярных блюд отображается счётчик количества с кнопками уменьшения и увеличения; количество синхронизировано с меню и корзиной.
- Главный экран содержит слайдер из четырёх промо-карточек: автопрокрутка раз в 5 секунд, ручной свайп, плавное затухание и появление карточек, индикатор страниц и переход в соответствующую категорию меню.
- Профиль: локальный демонстрационный onboarding по номеру телефона, проверка тестового кода, создание/редактирование имени и выход.
- Inter / Manrope и шесть демонстрационных WebP-референсов включены в приложение.
- Подготовлен Supabase Android client: Auth (PKCE), PostgREST и Storage. URL и Publishable Key передаются в BuildConfig из GitHub Actions Secrets или локального `local.properties`; реальные данные приложения пока не переключены с локальных репозиториев.

## Текущий статус авторизации
Экранный поток работает только локально для проверки UX:
- SMS не отправляется.
- Тестовый код: `000000`.
- Имя профиля сохраняется на устройстве.
- Телефон не сохраняется в SharedPreferences.
- Нет настоящей регистрации, серверной сессии, защиты от повторного использования кода или синхронизации между устройствами.

**Не использовать демо-проверку кода для реальной авторизации.** Для production нужно подключить backend и SMS-провайдера, а также серверные ограничения частоты, срока действия и одноразовости OTP.

## Сборка
Откройте проект в Android Studio или выполните:

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает APK на push в `main` и `feature/**`, а также по ручному запуску. Debug APK публикуется как workflow artifact.

## Важно
Каталог и цены демонстрационные. Реальные меню, backend, SMS, авторизация, серверные адреса, отправка заказов, платёжный провайдер, тарифы доставки и push-уведомления пока не подключены. Форма заказа выполняет только локальную проверку и не отправляет заказ ресторану. Не использовать приложение для приёма реальных заказов до подключения backend и утверждения правил Sushi_Time.


## Backend status — 0.4.5

The app can load its public menu catalog (categories and available products) from the separate Sushi_Time Supabase project. When remote configuration is absent or the network request fails, the bundled local catalog remains available. Cart, favorites, demo profile, and checkout review remain local until real phone authentication and account-scoped synchronization are implemented. The current checkout review does not submit an order or process payment.


## Phone authentication — 0.4.6

- Phone sign-in uses Supabase Auth SMS OTP (six-digit code); the fixed demo code has been removed.
- Verified users receive a persisted Supabase session. The app restores it on the next launch.
- Profile display names are stored in public.profiles and protected by the existing auth.uid()-based RLS policies.
- SMS delivery is controlled by the separate Sushi_Time Supabase project's Auth phone-provider settings. A supported SMS provider must be configured in the Supabase Dashboard before real SMS delivery can work.
- Cart and favorites remain device-local in this version. Cloud synchronization and account-scoped cart/favorites are the next step.
- Checkout still reviews a draft only; it does not submit a real order or process payment.

See [Supabase phone auth setup](design-reference/backend/supabase-phone-auth.md).
