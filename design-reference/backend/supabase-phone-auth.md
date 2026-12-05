# Supabase SMS authentication — Sushi_Time 0.4.6

## What the Android app does

- Accepts an international phone number in E.164-style format, for example `+4915123456789`.
- Calls Supabase Auth to request a six-digit SMS OTP.
- Verifies the code with the SMS OTP flow.
- Uses Supabase Auth's persisted session and restores it when the app launches again.
- On first sign-in, asks for a display name and saves it to `public.profiles`.
- On later sign-ins, reads the saved display name using the current authenticated session.
- Signs out through Supabase Auth.
- Does not contain a fixed demo OTP or an SMS provider credential.

The app uses the Supabase Kotlin SDK 3.9.0 phone OTP API. The mobile app uses only the project's publishable key; the `profiles` table is protected by RLS policies based on `auth.uid()`.

## Required one-time dashboard setup

This is project configuration, not an Android code change.

1. Open the Sushi_Time project in Supabase Dashboard. Confirm the project reference is `mippqlesmzltfrnwzovp`.
2. Open **Authentication → Sign In / Providers** and enable **Phone** sign-in.
3. Configure an SMS provider in the Phone provider settings. Supabase documents providers including Twilio, MessageBird, Vonage and community-supported TextLocal. Provider availability and account requirements are controlled by the provider and Supabase.
4. Enter the provider credentials only in the Supabase Dashboard's protected provider settings. Do not put provider credentials in GitHub, Android `BuildConfig`, the APK, or this repository.
5. Save the settings and use the app to request an SMS code.

Official setup reference: https://supabase.com/docs/guides/auth/phone-login

## Troubleshooting

- If the app says it could not send SMS, first verify Phone sign-in is enabled and an SMS provider is configured for this exact Sushi_Time project.
- Check the provider's sender/number registration, destination-country support, balance and delivery logs in the provider's own console.
- An invalid or expired code can be requested again from the app.
- If an OTP is rejected, do not repeatedly retry guessed codes. Request a fresh SMS and enter the latest code.
- Supabase OTP rate limits and expiry are configured on the Supabase Auth side.

## Current scope

- Supabase Auth phone session: implemented in the app.
- Cloud profile display name: implemented.
- Cart and favorites: still device-local in v0.4.6; account synchronization is the next development step.
- Orders and payments: not submitted or processed by this version. The checkout screen remains a local review flow.
