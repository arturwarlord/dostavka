# Sushi_Time — настройка входа по email OTP

Вход и регистрация приложения выполняются через шестизначный одноразовый код Supabase Auth, отправляемый на email. Телефон в профиле — только контакт для заказов, SMS больше не используется.

## Настройки Supabase

Проект: `mippqlesmzltfrnwzovp`.

1. Проверь, что **Authentication → Providers → Email** включён.
2. Открой **Authentication → Email Templates → Magic Link**. Шаблон должен выводить именно OTP через `{{ .Token }}`, например:

```html
<h2>Код входа в Sushi_Time</h2>
<p>Введи этот одноразовый код в приложении:</p>
<h1>{{ .Token }}</h1>
<p>Если ты не запрашивал код, просто проигнорируй это письмо.</p>
```

3. Открой **Authentication → SMTP Settings** и подключи собственный SMTP.
4. Укажи SMTP host, port, username, password и From address непосредственно в защищённых настройках Supabase. SMTP-пароль нельзя помещать в Android, APK или GitHub Secrets приложения.
5. Оставь подтверждение email включённым.

## Почему нужен собственный SMTP

Встроенная отправка Supabase предназначена только для тестов: она разрешает отправку на адреса участников организации Supabase и имеет низкие лимиты. Для обычных адресов клиентов нужен custom SMTP.

Поддерживаемые варианты включают Resend, AWS SES, Postmark, SendGrid и Brevo. Выбор зависит от страны, тарифа и верификации домена.

Документация:
- https://supabase.com/docs/guides/auth/auth-email-passwordless
- https://supabase.com/docs/guides/auth/auth-smtp

## Контактный телефон

Поле телефона записывается в `public.profiles.phone`. Оно используется для связи и заказов, но не подтверждается и не является способом входа.
