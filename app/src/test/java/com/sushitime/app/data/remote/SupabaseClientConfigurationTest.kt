package com.sushitime.app.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseClientConfigurationTest {
    @Test
    fun acceptsProjectUrlAndPublishableKey() {
        assertTrue(
            isValidSupabaseClientConfiguration(
                projectUrl = "https://sushitime-example.supabase.co",
                publishableKey = "sb_publishable_example"
            )
        )
    }

    @Test
    fun rejectsMissingConfiguration() {
        assertFalse(isValidSupabaseClientConfiguration("", ""))
        assertFalse(
            isValidSupabaseClientConfiguration(
                projectUrl = "https://sushitime-example.supabase.co",
                publishableKey = ""
            )
        )
    }

    @Test
    fun rejectsNonHttpsProjectUrls() {
        assertFalse(
            isValidSupabaseClientConfiguration(
                projectUrl = "http://sushitime-example.supabase.co",
                publishableKey = "sb_publishable_example"
            )
        )
    }

    @Test
    fun rejectsSecretOrLegacyKeysForMobileClient() {
        assertFalse(
            isValidSupabaseClientConfiguration(
                projectUrl = "https://sushitime-example.supabase.co",
                publishableKey = "sb_secret_do_not_use_in_android"
            )
        )
        assertFalse(
            isValidSupabaseClientConfiguration(
                projectUrl = "https://sushitime-example.supabase.co",
                publishableKey = "eyJhbGciOiJIUzI1NiJ9.legacy_anon"
            )
        )
    }
}
