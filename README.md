# Sushi_Time

Нативное Android-приложение доставки суши, роллов, пиццы и других блюд.

## Дизайн
Утверждена комбинация **C — Premium Delivery** (структура экранов и пользовательский путь) + **B — Premium Brand** (фирменный знак и палитра).

- [Дизайн-референсы](design-reference/README.md)
- [Финальная дизайн-система](design-reference/design-system.md)
- [Спецификация экранов](design-reference/screen-specs.md)
- [Редактируемый SVG storyboard](design-reference/screens/android-screens.svg)

## Android-приложение
- Kotlin + Jetpack Compose.
- Min SDK 26, compile SDK 37.1, target SDK 36.
- Версия прототипа: 0.1.0.
- Нижняя навигация: Главная / Меню / Корзина / Заказы / Профиль.
- Работают демонстрационные каталог, поиск/категории, карточка блюда, избранное и локальная корзина с сохранением на устройстве.
- Inter / Manrope, шесть WebP-референсов блюд и лицензии шрифтов включены в репозиторий.
- Backend, авторизация, реальные адреса, заказы и оплата пока не подключены.

## Сборка
Откройте проект в Android Studio или выполните:

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает APK на push в `main` и `feature/**`, а также по ручному запуску. Debug APK публикуется как workflow artifact.

## Важно
Каталог и цены демонстрационные. Не использовать приложение для приёма реальных заказов до подключения backend и утверждения правил Sushi_Time.
