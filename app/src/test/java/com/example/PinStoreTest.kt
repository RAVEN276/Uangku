package com.example

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.example.security.PinStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PinStoreTest {

    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("pin_store_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @Test
    fun `pin is stored hashed and verifies`() {
        assertTrue(PinStore.setPin(prefs, "4821"))
        assertTrue(PinStore.hasPin(prefs))
        assertFalse(prefs.all.values.any { it == "4821" })
        assertTrue(PinStore.check(prefs, "4821"))
        assertFalse(PinStore.check(prefs, "4822"))
    }

    @Test
    fun `invalid pins are rejected`() {
        assertFalse(PinStore.setPin(prefs, "123"))
        assertFalse(PinStore.setPin(prefs, "12a4"))
        assertFalse(PinStore.hasPin(prefs))
    }

    @Test
    fun `five wrong attempts lock out and block even the right pin`() {
        PinStore.setPin(prefs, "1111")
        val now = 1_000_000L
        repeat(5) { assertFalse(PinStore.check(prefs, "0000", now)) }
        assertEquals(30_000L, PinStore.lockoutRemainingMs(prefs, now))
        assertFalse(PinStore.check(prefs, "1111", now + 1_000))
        assertTrue(PinStore.check(prefs, "1111", now + 31_000))
        assertEquals(0L, PinStore.lockoutRemainingMs(prefs, now + 31_000))
    }

    @Test
    fun `lockout grows with more failures and is capped`() {
        PinStore.setPin(prefs, "1111")
        var now = 0L
        repeat(5) { PinStore.check(prefs, "0000", now) }
        now += 31_000
        PinStore.check(prefs, "0000", now)
        assertEquals(60_000L, PinStore.lockoutRemainingMs(prefs, now))
        repeat(20) {
            now += 16 * 60_000L
            PinStore.check(prefs, "0000", now)
        }
        assertEquals(15 * 60_000L, PinStore.lockoutRemainingMs(prefs, now))
    }

    @Test
    fun `legacy plain pin migrates to hash`() {
        prefs.edit().putBoolean("is_pin_enabled", true).putString("user_pin", "2468").commit()
        PinStore.migrateLegacy(prefs)
        assertFalse(prefs.contains("user_pin"))
        assertTrue(prefs.getBoolean("is_pin_enabled", false))
        assertTrue(PinStore.check(prefs, "2468"))
    }

    @Test
    fun `pin enabled with no usable pin is switched off instead of falling back to 1234`() {
        prefs.edit().putBoolean("is_pin_enabled", true).putBoolean("biometrics_enabled", true).commit()
        PinStore.migrateLegacy(prefs)
        assertFalse(prefs.getBoolean("is_pin_enabled", true))
        assertFalse(prefs.getBoolean("biometrics_enabled", true))
        assertFalse(PinStore.check(prefs, "1234"))
    }

    @Test
    fun `migration leaves a healthy setup alone`() {
        PinStore.setPin(prefs, "9999")
        prefs.edit().putBoolean("is_pin_enabled", true).commit()
        PinStore.migrateLegacy(prefs)
        assertTrue(prefs.getBoolean("is_pin_enabled", false))
        assertTrue(PinStore.check(prefs, "9999"))
    }
}
