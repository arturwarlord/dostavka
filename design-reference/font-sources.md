# Шрифты Sushi_Time

## Подключённые семейства

### Inter — основной интерфейс
- Файл приложения: `app/src/main/res/font/inter_variable.ttf`
- Официальный Google Fonts upstream: https://github.com/google/fonts/tree/main/ofl/inter
- Источник файла: `Inter[opsz,wght].ttf`
- Лицензия: SIL Open Font License 1.1; копия сохранена в `design-reference/fonts/OFL-Inter.txt`.

### Manrope — заголовки и бренд
- Файл приложения: `app/src/main/res/font/manrope_variable.ttf`
- Официальный Google Fonts upstream: https://github.com/google/fonts/tree/main/ofl/manrope
- Источник файла: `Manrope[wght].ttf`
- Лицензия: SIL Open Font License 1.1; копия сохранена в `design-reference/fonts/OFL-Manrope.txt`.

## Использование в интерфейсе
- Manrope: бренд, крупные заголовки, названия разделов.
- Inter: тексты, кнопки, описания товаров, цены, формы и навигация.
- Compose FontFamily объявлены в `SushiTypography.kt`.

## Правила
1. Не удалять лицензионные файлы.
2. При обновлении шрифтов фиксировать версию/commit upstream и заменять соответствующую лицензию.
3. Проверять кириллицу и веса на реальных Android-устройствах.
4. Не применять синтетические веса, когда файл содержит нужное начертание.
