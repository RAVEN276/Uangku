package com.example.security

import android.content.SharedPreferences
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Menyimpan PIN aplikasi sebagai hash PBKDF2 + salt acak, bukan teks biasa.
 * Juga memberi jeda kunci bertahap setelah PIN salah berulang kali, karena PIN 4 digit
 * hanya punya 10.000 kemungkinan.
 */
object PinStore {
    private const val KEY_HASH = "pin_hash"
    private const val KEY_SALT = "pin_salt"
    private const val KEY_LEGACY_PLAIN = "user_pin"
    private const val KEY_FAILED_ATTEMPTS = "pin_failed_attempts"
    private const val KEY_LOCKED_UNTIL = "pin_locked_until"

    private const val KEY_PIN_ENABLED = "is_pin_enabled"
    private const val KEY_BIOMETRICS_ENABLED = "biometrics_enabled"

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA1" // satu-satunya varian PBKDF2 di API 24
    private const val ITERATIONS = 50_000
    private const val HASH_BITS = 160
    private const val SALT_BYTES = 16

    private const val FREE_ATTEMPTS = 5
    private const val BASE_LOCKOUT_MS = 30_000L
    private const val MAX_LOCKOUT_MS = 15 * 60_000L

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it in '0'..'9' }

    fun hasPin(prefs: SharedPreferences): Boolean =
        prefs.contains(KEY_HASH) && prefs.contains(KEY_SALT)

    /** Simpan PIN baru dan nol-kan hitungan salah. PIN yang tidak valid diabaikan. */
    fun setPin(prefs: SharedPreferences, pin: String): Boolean {
        if (!isValidPin(pin)) return false
        val editor = prefs.edit()
        writeHash(editor, pin)
        editor.remove(KEY_LEGACY_PLAIN)
        editor.remove(KEY_FAILED_ATTEMPTS)
        editor.remove(KEY_LOCKED_UNTIL)
        editor.apply()
        return true
    }

    fun clear(prefs: SharedPreferences) {
        prefs.edit()
            .remove(KEY_HASH)
            .remove(KEY_SALT)
            .remove(KEY_LEGACY_PLAIN)
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKED_UNTIL)
            .apply()
    }

    /**
     * Cek PIN. Selama masa kunci berjalan, jawaban selalu false tanpa menghitung hash.
     * PIN salah menambah hitungan dan, mulai percobaan ke-5, memicu jeda yang makin panjang.
     */
    fun check(prefs: SharedPreferences, pin: String, now: Long = System.currentTimeMillis()): Boolean {
        if (lockoutRemainingMs(prefs, now) > 0L) return false

        if (matches(prefs, pin)) {
            resetAttempts(prefs)
            return true
        }

        val failures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, failures)
        if (failures >= FREE_ATTEMPTS) {
            val doublings = (failures - FREE_ATTEMPTS).coerceAtMost(5)
            val lockout = (BASE_LOCKOUT_MS shl doublings).coerceAtMost(MAX_LOCKOUT_MS)
            editor.putLong(KEY_LOCKED_UNTIL, now + lockout)
        }
        editor.apply()
        return false
    }

    fun lockoutRemainingMs(prefs: SharedPreferences, now: Long = System.currentTimeMillis()): Long {
        val until = prefs.getLong(KEY_LOCKED_UNTIL, 0L)
        // Batasi ke MAX_LOCKOUT_MS supaya jam perangkat yang diubah tidak mengunci selamanya.
        return (until - now).coerceIn(0L, MAX_LOCKOUT_MS)
    }

    fun resetAttempts(prefs: SharedPreferences) {
        prefs.edit().remove(KEY_FAILED_ATTEMPTS).remove(KEY_LOCKED_UNTIL).apply()
    }

    /**
     * Versi lama menyimpan PIN sebagai teks biasa di `user_pin` (dengan bawaan "1234" bila kosong).
     * - PIN lama 4 digit: di-hash lalu entri teks biasa dihapus.
     * - PIN aktif tapi tidak ada PIN yang bisa dipakai (dulu jatuh ke "1234"): kunci PIN
     *   dimatikan supaya pengguna tidak terkunci, lalu diminta membuat PIN baru.
     * Panggil sekali, sebelum state PIN dibaca.
     */
    fun migrateLegacy(prefs: SharedPreferences) {
        val legacy = prefs.getString(KEY_LEGACY_PLAIN, null)
        val legacyUsable = legacy != null && isValidPin(legacy)
        val hashPresent = hasPin(prefs)
        val pinEnabled = prefs.getBoolean(KEY_PIN_ENABLED, false)

        if (legacy == null && (hashPresent || !pinEnabled)) return

        val editor = prefs.edit()
        if (legacy != null) editor.remove(KEY_LEGACY_PLAIN)
        if (legacyUsable && !hashPresent) writeHash(editor, legacy!!)
        if (pinEnabled && !hashPresent && !legacyUsable) {
            editor.putBoolean(KEY_PIN_ENABLED, false)
            editor.putBoolean(KEY_BIOMETRICS_ENABLED, false)
        }
        editor.apply()
    }

    private fun matches(prefs: SharedPreferences, pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_HASH, null) ?: return false
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(hashB64, Base64.NO_WRAP)
            MessageDigest.isEqual(expected, derive(pin, salt))
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun writeHash(editor: SharedPreferences.Editor, pin: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        editor.putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
        editor.putString(KEY_HASH, Base64.encodeToString(derive(pin, salt), Base64.NO_WRAP))
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, HASH_BITS)
        return SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
    }
}
