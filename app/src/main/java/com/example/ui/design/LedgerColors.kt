package com.example.ui.design

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow

/**
 * Token warna Uangku 3.0 (arah "buku kas", lihat DESIGN.md).
 *
 * Dua inti (kertas dan tinta) ditambah satu hijau rupiah, dan satu aksen merah cap
 * yang hanya muncul untuk peringatan. Pasangan teks dan latar diperiksa di LedgerColorsTest.
 */
@Immutable
data class LedgerColors(
    val isDark: Boolean,
    /** Latar layar. */
    val paper: Color,
    /** Kartu dan lembar, satu tingkat di atas kertas. */
    val card: Color,
    /** Permukaan yang ditekan atau terpilih, satu tingkat di atas kartu. */
    val cardPressed: Color,
    /** Teks utama dan nominal pengeluaran. */
    val ink: Color,
    /** Keterangan, jam, nama rekening. */
    val inkMuted: Color,
    /** Hijau rupiah: pemasukan dan tindakan utama. */
    val green: Color,
    val onGreen: Color,
    /** Latar penanda terpilih (indikator navigasi). */
    val greenContainer: Color,
    val onGreenContainer: Color,
    /** Merah cap: hanya untuk peringatan, lewat batas, hapus, gagal. */
    val stamp: Color,
    val onStamp: Color,
    val stampContainer: Color,
    val onStampContainer: Color,
    /** Titik pemisah antara uraian dan nominal. Non-teks, minimal 3:1 terhadap kertas. */
    val leader: Color,
    /** Garis tipis antarbaris. Dekoratif. */
    val rule: Color,
)

val LightLedgerColors = LedgerColors(
    isDark = false,
    paper = Color(0xFFF4F0E6),
    card = Color(0xFFFBF8F1),
    cardPressed = Color(0xFFEFEADD),
    ink = Color(0xFF1B2420),
    inkMuted = Color(0xFF505B54),
    green = Color(0xFF156A46),
    onGreen = Color(0xFFFFFFFF),
    greenContainer = Color(0xFFD8EFE3),
    onGreenContainer = Color(0xFF0B3824),
    stamp = Color(0xFFA83226),
    onStamp = Color(0xFFFFFFFF),
    stampContainer = Color(0xFFF6DDD8),
    onStampContainer = Color(0xFF4A120B),
    leader = Color(0xFF7A857E),
    rule = Color(0xFFD8D2C2),
)

val DarkLedgerColors = LedgerColors(
    isDark = true,
    paper = Color(0xFF101613),
    card = Color(0xFF18201C),
    cardPressed = Color(0xFF1D2621),
    ink = Color(0xFFECE8DC),
    inkMuted = Color(0xFFA5AEA7),
    green = Color(0xFF56C292),
    onGreen = Color(0xFF0B1F16),
    greenContainer = Color(0xFF1A3A2B),
    onGreenContainer = Color(0xFFBCEAD3),
    stamp = Color(0xFFF0907E),
    onStamp = Color(0xFF0B1F16),
    stampContainer = Color(0xFF3A1D18),
    onStampContainer = Color(0xFFF8D4CC),
    leader = Color(0xFF6F7A73),
    rule = Color(0xFF2A332E),
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

/**
 * Membangun palet buku kas dari skema warna dinamis sistem (Android 12+) sambil menjaga
 * keterbacaan WCAG AA dan mempertahankan merah cap untuk peringatan.
 */
fun dynamicLedgerColors(darkTheme: Boolean, scheme: ColorScheme): LedgerColors {
    val base = if (darkTheme) DarkLedgerColors else LightLedgerColors
    val paper = if (darkTheme) {
        scheme.background.takeIfSpecified(base.paper)
    } else {
        scheme.surfaceContainerLow.takeIfSpecified(scheme.background.takeIfSpecified(base.paper))
    }
    val card = if (darkTheme) {
        scheme.surfaceContainerLow.takeIfSpecified(base.card)
    } else {
        scheme.surfaceContainerLowest.takeIfSpecified(scheme.surface.takeIfSpecified(base.card))
    }
    val cardPressed = if (darkTheme) {
        scheme.surfaceContainerHigh.takeIfSpecified(base.cardPressed)
    } else {
        scheme.surfaceContainer.takeIfSpecified(base.cardPressed)
    }
    val surfaces = listOf(paper, card, cardPressed)

    val ink = ensureContrast(
        candidate = scheme.onSurface.takeIfSpecified(base.ink),
        surfaces = surfaces,
        minRatio = 4.5,
        pullToward = if (darkTheme) Color.White else Color.Black,
    )
    val inkMuted = ensureContrast(
        candidate = scheme.onSurfaceVariant.takeIfSpecified(base.inkMuted),
        surfaces = surfaces,
        minRatio = 4.5,
        pullToward = ink,
    )
    val green = ensureContrast(
        candidate = scheme.primary.takeIfSpecified(base.green),
        surfaces = surfaces,
        minRatio = 4.5,
        pullToward = if (darkTheme) Color.White else Color.Black,
    )
    val onGreen = pickHighContrastOn(
        preferred = scheme.onPrimary.takeIfSpecified(base.onGreen),
        bg = green,
        darkOption = Color(0xFF0B1F16),
        lightOption = Color.White,
    )
    val rawContainer = scheme.primaryContainer.takeIfSpecified(base.greenContainer)
    val greenContainer = tuneContainer(
        candidate = rawContainer,
        ink = ink,
        accent = green,
        anchor = card,
    )
    val onGreenContainer = ensureContrast(
        candidate = scheme.onPrimaryContainer.takeIfSpecified(base.onGreenContainer),
        surfaces = listOf(greenContainer),
        minRatio = 4.5,
        pullToward = ink,
    )
    val stamp = ensureContrast(
        candidate = base.stamp,
        surfaces = surfaces,
        minRatio = 4.5,
        pullToward = if (darkTheme) Color.White else Color.Black,
    )
    val leader = ensureContrast(
        candidate = scheme.outline.takeIfSpecified(base.leader),
        surfaces = surfaces,
        minRatio = 3.0,
        pullToward = inkMuted,
    )
    val rule = scheme.outlineVariant.takeIfSpecified(base.rule)

    return LedgerColors(
        isDark = darkTheme,
        paper = paper,
        card = card,
        cardPressed = cardPressed,
        ink = ink,
        inkMuted = inkMuted,
        green = green,
        onGreen = onGreen,
        greenContainer = greenContainer,
        onGreenContainer = onGreenContainer,
        stamp = stamp,
        onStamp = base.onStamp,
        stampContainer = base.stampContainer,
        onStampContainer = base.onStampContainer,
        leader = leader,
        rule = rule,
    )
}

private fun Color.takeIfSpecified(fallback: Color): Color =
    if (this == Color.Unspecified) fallback else this

private fun channelLum(c: Int): Double {
    val v = c / 255.0
    return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}

private fun relativeLuminance(color: Color): Double {
    val argb = color.toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return 0.2126 * channelLum(r) + 0.7152 * channelLum(g) + 0.0722 * channelLum(b)
}

internal fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

private fun ensureContrast(
    candidate: Color,
    surfaces: List<Color>,
    minRatio: Double,
    pullToward: Color,
): Color {
    if (surfaces.all { contrastRatio(candidate, it) >= minRatio }) return candidate
    for (step in 1..20) {
        val mixed = lerp(candidate, pullToward, step / 20f)
        if (surfaces.all { contrastRatio(mixed, it) >= minRatio }) return mixed
    }
    return pullToward
}

private fun pickHighContrastOn(
    preferred: Color,
    bg: Color,
    darkOption: Color,
    lightOption: Color,
): Color {
    if (contrastRatio(preferred, bg) >= 4.5) return preferred
    return if (contrastRatio(lightOption, bg) >= contrastRatio(darkOption, bg)) lightOption else darkOption
}

private fun tuneContainer(
    candidate: Color,
    ink: Color,
    accent: Color,
    anchor: Color,
): Color {
    if (contrastRatio(ink, candidate) >= 4.5 && contrastRatio(accent, candidate) >= 3.0) {
        return candidate
    }
    for (step in 1..20) {
        val mixed = lerp(candidate, anchor, step / 20f)
        if (contrastRatio(ink, mixed) >= 4.5 && contrastRatio(accent, mixed) >= 3.0) {
            return mixed
        }
    }
    return anchor
}

/** Akses token dari composable: `Ledger.colors.ink`. */
object Ledger {
    val colors: LedgerColors
        @Composable @ReadOnlyComposable get() = LocalLedgerColors.current
}
