package com.example.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageTest {

    @Test
    fun fromLocaleMapsIndonesianAndLegacyInCodeToIdAndOthersToEn() {
        assertEquals("id", AppLanguage.fromLocale(Locale.forLanguageTag("id-ID")))
        @Suppress("DEPRECATION")
        val legacyIndonesian = Locale("in", "ID")
        assertEquals("id", AppLanguage.fromLocale(legacyIndonesian))
        assertEquals("en", AppLanguage.fromLocale(Locale.US))
        assertEquals("en", AppLanguage.fromLocale(Locale.JAPAN))
        assertEquals("en", AppLanguage.fromLocale(null))
    }

    @Test
    fun normalizeModeDefaultsUnknownOrMissingToSystem() {
        assertEquals(AppLanguage.MODE_SYSTEM, AppLanguage.normalizeMode(null))
        assertEquals(AppLanguage.MODE_SYSTEM, AppLanguage.normalizeMode(""))
        assertEquals(AppLanguage.MODE_SYSTEM, AppLanguage.normalizeMode("system"))
        assertEquals(AppLanguage.MODE_SYSTEM, AppLanguage.normalizeMode("fr"))
        assertEquals(AppLanguage.MODE_ID, AppLanguage.normalizeMode("id"))
        assertEquals(AppLanguage.MODE_ID, AppLanguage.normalizeMode("in"))
        assertEquals(AppLanguage.MODE_EN, AppLanguage.normalizeMode("EN"))
    }

    @Test
    fun resolveUsesDeviceLocaleInSystemModeAndRespectsManualOverride() {
        assertEquals("id", AppLanguage.resolve(null, Locale.forLanguageTag("id-ID")))
        assertEquals("en", AppLanguage.resolve(null, Locale.US))
        assertEquals("en", AppLanguage.resolve(AppLanguage.MODE_SYSTEM, Locale.GERMANY))
        assertEquals("id", AppLanguage.resolve(AppLanguage.MODE_SYSTEM, Locale.forLanguageTag("id")))
        assertEquals("id", AppLanguage.resolve(AppLanguage.MODE_ID, Locale.US))
        assertEquals("en", AppLanguage.resolve(AppLanguage.MODE_EN, Locale.forLanguageTag("id-ID")))
    }
}
