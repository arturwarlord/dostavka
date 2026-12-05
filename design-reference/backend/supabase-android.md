# Supabase Android client foundation

## Current stage

This change adds the Android client foundation only. It does not yet move catalog, cart, profile or orders to the database.

## SDK versions

- Supabase Kotlin SDK: stable `3.9.0` using Maven group `io.github.jan-tennert.supabase`.
- Ktor Android engine: `3.6.1`.
- Supabase modules installed: Auth, PostgREST and Storage.
- Auth client flow: PKCE.

The official Supabase Kotlin SDK v4 has been announced as `4.0.0-alpha-1` with a new Maven group/package namespace. This app stays on stable v3.9.0 until v4 is a stable release.

## Build configuration

GitHub Actions reads repository Actions Secrets:

- `SUPABASE_URL`
- `SUPABASE_PUBLISHABLE_KEY`

They are passed to Gradle as environment variables and generated into `BuildConfig` at build time. The CI validation step checks that both are present and that the key uses the `sb_publishable_` prefix; it never prints either value.

For local Android Studio builds, the same values can be placed in the root `local.properties` file:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
```

The root `local.properties` file is ignored by Git.

## Client initialization

Use `SupabaseClientProvider.client` from repository/data-layer code. It lazily creates one shared client with Auth, PostgREST and Storage installed. The client is not initialized from the UI layer.

`SupabaseClientProvider.isConfigured` can be used to distinguish a build that has no local Supabase config yet.

## Security boundary

- A Supabase publishable key is intended for client applications; it is not a private credential after being packaged in an APK.
- Never put `sb_secret_...`, legacy `service_role`, database passwords or Supabase personal access tokens in Android code, `BuildConfig` or the APK.
- RLS is the real authorization boundary for client-side database access. Every exposed table must have RLS enabled and narrowly scoped policies.
- A publishable key does not make a table private and does not replace RLS.
- Do not use user-editable metadata to grant roles or authorize administrative actions.

## Not yet connected

The following data remains local until database schema, grants, RLS policies and repositories have been added and verified:

- catalog and prices;
- profile and phone OTP;
- saved addresses;
- cart and favorites;
- orders and order statuses.

Real SMS requires enabling Phone Auth and configuring an SMS provider in the correct Supabase project. Do not treat the current local demo OTP as real authentication.

## Next verification

1. Confirm the GitHub Actions secret check passes without exposing secret values.
2. Confirm Android unit tests and APK compilation pass with Supabase dependencies.
3. Reconnect Supabase tooling to the separate account/project for Sushi_Time.
4. Create schema/migrations and RLS policies in that project, then verify table access with a test query.
5. Connect repositories one feature at a time, starting with catalog read-only data.
