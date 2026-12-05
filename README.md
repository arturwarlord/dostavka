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
- Текущая версия разработки: 0.4.7 (versionCode 13); вход и регистрация по одноразовому email-коду через Supabase Auth.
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
- Профиль: вход и регистрация по коду из электронной почты; телефон хранится в профиле как контакт для заказов.
- Inter / Manrope и шесть демонстрационных WebP-референсов включены в приложение.
- Подготовлен Supabase Android client: Auth (PKCE), PostgREST и Storage. URL и Publishable Key передаются в BuildConfig из GitHub Actions Secrets или локального `local.properties`; реальные данные приложения пока не переключены с локальных репозиториев.

## Текущий статус авторизации

- Вход и регистрация выполняются через шестизначный одноразовый код из письма Supabase Auth.
- Почта подтверждается до создания профиля.
- Имя и контактный телефон сохраняются в `public.profiles` и доступны после следующего входа.
- Телефон не используется как фактор входа; SMS-провайдер не требуется.
- Для отправки писем на любые адреса проекту нужен собственный SMTP-сервер. Встроенная отправка Supabase подходит только для тестов на адреса участников организации.
- Корзина и избранное пока остаются локальными; checkout не отправляет реальные заказы и не принимает оплату.

См. [настройку email OTP](design-reference/backend/supabase-email-auth.md).

## Сборка
Откройте проект в Android Studio или выполните:

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает APK на push в `main` и `feature/**`, а также по ручному запуску. Debug APK публикуется как workflow artifact.

## Важно
Каталог и цены демонстрационные. Реальные меню, отправка заказов, платёжный провайдер, тарифы доставки и push-уведомления пока не подключены. Форма заказа выполняет только локальную проверку и не отправляет заказ ресторану. Не использовать приложение для приёма реальных заказов до подключения backend и утверждения правил Sushi_Time.


## Backend status — 0.4.5

The app can load its public menu catalog (categories and available products) from the separate Sushi_Time Supabase project. When remote configuration is absent or the network request fails, the bundled local catalog remains available. Cart, favorites, demo profile, and checkout review remain local until real phone authentication and account-scoped synchronization are implemented. The current checkout review does not submit an order or process payment.


## Email authentication — 0.4.7

- Supabase Auth sends a six-digit OTP to the user's email address.
- The email is verified before a profile is created.
- The profile stores a display name and an unverified contact phone number for order communication.
- SMS authentication is no longer used.
- Configure a custom SMTP provider and an OTP email template before inviting users outside the Supabase organization team.


## Sushi_Time Admin — отдельное приложение

В репозитории есть второй Android-модуль `:admin` с отдельным package/applicationId `com.sushitime.admin`. Он использует тот же Supabase-проект, но отдельную зашифрованную сессию. Первая версия включает email OTP с проверкой серверной роли, очередь заказов, изменение статусов, управление товарами и категориями. Инструкция по созданию владельца и выдаче ролей: [Sushi_Time Admin](design-reference/admin-app.md).

GitHub Actions собирает два APK: клиентский `app-debug.apk` и админский `admin-debug.apk`. Пока клиентский checkout остаётся локальным, админская очередь не получит реальные заказы; серверную отправку заказа необходимо подключить следующим этапом.
