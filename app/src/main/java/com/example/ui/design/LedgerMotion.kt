package com.example.ui.design

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import kotlin.math.sqrt

/**
 * Preset pegas dari d3motion-pro, diterjemahkan ke pegas Compose.
 * Compose memakai massa 1, jadi rasio redaman = c / (2 * akar(k)).
 */
enum class MotionPreset(val stiffness: Float, val damping: Float) {
    /** Elemen yang mengikuti jari. Hampir tanpa memantul. */
    Follow(900f, 50f),

    /** Menempel ke posisi akhir, satu pantulan halus (transfer terpasang). */
    Settle(280f, 22f),

    /** Lembar dan panel besar. */
    Soft(260f, 24f),

    /** Pasangan indikator tab: kepala cepat, ekor lambat. */
    Lead(620f, 36f),
    Trail(190f, 19f),

    /** Penanda selesai yang kecil. Satu-satunya preset yang memantul jelas. */
    Pop(520f, 16f),

    /** Angka, bilah kemajuan, grafik. Tidak boleh memantul. */
    Data(200f, 2f * sqrt(200f));

    val dampingRatio: Float get() = damping / (2f * sqrt(stiffness))
}

object LedgerMotion {
    fun <T> spec(preset: MotionPreset, reduced: Boolean): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = preset.dampingRatio, stiffness = preset.stiffness)

    /** True bila pengguna mematikan animasi sistem (Remove animations / skala 0). */
    fun isReduced(context: Context): Boolean = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    } catch (_: Exception) {
        false
    }
}

val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun <T> ledgerSpec(preset: MotionPreset): FiniteAnimationSpec<T> =
    LedgerMotion.spec(preset, LocalReduceMotion.current)
