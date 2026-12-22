package com.example.ui.design

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * Gerak sebab-akibat saat baris baru "jatuh" ke Buku.
 * Tanpa loop; langsung menuju posisi akhir bila "Hapus animasi" aktif.
 */
@Composable
fun Modifier.ledgerDropEntry(
    key: Any,
    enabled: Boolean = true,
    dropOffsetPx: Float = 28f,
): Modifier {
    val reduced = LocalReduceMotion.current
    val progress = remember(key) { Animatable(if (!enabled || reduced) 1f else 0f) }
    val spec = ledgerSpec<Float>(MotionPreset.Settle)
    LaunchedEffect(key, enabled, reduced) {
        if (!enabled || reduced) {
            progress.snapTo(1f)
        } else if (progress.value < 1f) {
            progress.animateTo(1f, spec)
        }
    }
    return graphicsLayer {
        translationY = (1f - progress.value) * -dropOffsetPx
        alpha = progress.value.coerceIn(0f, 1f)
    }
}

/**
 * Gerak sebab-akibat "cap" singkat saat sebuah catatan dikonfirmasi.
 * Hanya berjalan satu kali tiap [triggerKey] naik di atas 0; tanpa loop.
 */
@Composable
fun Modifier.ledgerStampConfirm(triggerKey: Int): Modifier {
    val reduced = LocalReduceMotion.current
    val scale = remember { Animatable(1f) }
    val spec = ledgerSpec<Float>(MotionPreset.Pop)
    LaunchedEffect(triggerKey, reduced) {
        if (triggerKey <= 0 || reduced) {
            scale.snapTo(1f)
        } else {
            scale.snapTo(1.12f)
            scale.animateTo(1f, spec)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
