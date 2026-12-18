package com.example.ui.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.os.ConfigurationCompat
import java.util.Locale

/**
 * Resolves the app's active language ("id" or "en") while honoring the device locale
 * by default. A stored preference of "id"/"en" overrides the device setting;
 * absent or "system" follows the device's primary locale.
 */
object AppLanguage {
    const val PREF_KEY = "app_language"
    const val MODE_SYSTEM = "system"
    const val MODE_ID = "id"
    const val MODE_EN = "en"

    fun fromLocale(locale: Locale?): String {
        val code = locale?.language?.lowercase(Locale.ROOT).orEmpty()
        return if (code == MODE_ID || code == "in") MODE_ID else MODE_EN
    }

    fun normalizeMode(storedPref: String?): String {
        return when (storedPref?.trim()?.lowercase(Locale.ROOT)) {
            MODE_ID, "in" -> MODE_ID
            MODE_EN -> MODE_EN
            else -> MODE_SYSTEM
        }
    }

    fun resolve(storedPref: String?, deviceLocale: Locale = Locale.getDefault()): String {
        return when (normalizeMode(storedPref)) {
            MODE_ID -> MODE_ID
            MODE_EN -> MODE_EN
            else -> fromLocale(deviceLocale)
        }
    }

    fun deviceLocale(context: Context): Locale {
        return ConfigurationCompat.getLocales(context.resources.configuration)[0]
            ?: Locale.getDefault()
    }

    fun deviceLanguage(context: Context): String = fromLocale(deviceLocale(context))

    fun resolve(prefs: SharedPreferences, context: Context): String {
        return resolve(prefs.getString(PREF_KEY, MODE_SYSTEM), deviceLocale(context))
    }
}
