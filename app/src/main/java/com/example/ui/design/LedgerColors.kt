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
 * Token warna Uangku 3.0 (tema kobalt-kuning-tinta, lihat DESIGN.md).
 *
 * Makna warna tetap: biru = aksi, kuning = butuh perhatian (selalu teks tinta/gelap),
 * hijau = pemasukan, merah = bahaya/lewat batas. Seluruh pasangan diperiksa di LedgerColorsTest.
 */
@Immutable
data class LedgerColors(
    val isDark: Boolean,
    /** Latar layar. */
    val paper: Color,
    /** Permukaan kartu. */
    val card: Color,
    /** Permukaan saat ditekan. */
    val cardPressed: Color,
    /** Teks utama, garis tepi 2dp, bayangan padat, pita gelap, nominal keluar. */
    val ink: Color,
    /** Keterangan, jam, nama rekening. */
    val inkMuted: Color,
    /** Biru kobalt: aksi utama, tombol utama, tab aktif. */
    val cobalt: Color,
    val onCobalt: Color,
    /** Biru lembut: blok Pindah, kaki catatan normal. */
    val cobaltSoft: Color,
    /** Pita kepala biru kobalt (tetap kobalt di mode terang maupun gelap). */
    val headerBg: Color,
    val onHeaderBg: Color,
    /** Kuning sorotan: "Perlu dicek", hampir lewat anggaran. Selalu teks tinta/gelap. */
    val yellow: Color,
    val onYellow: Color,
    val yellowSoft: Color,
    /** Hijau: pemasukan (dipertahankan pada nama green untuk kompatibilitas layar Tahap 2-4). */
    val green: Color,
    val onGreen: Color,
    val greenContainer: Color,
    val onGreenContainer: Color,
    /** Merah: lewat batas, jatuh tempo, hapus, gagal. */
    val stamp: Color,
    val onStamp: Color,
    val stampContainer: Color,
    val onStampContainer: Color,
    /** Titik pemisah antara uraian dan nominal. Non-teks, minimal 3:1. */
    val leader: Color,
    /** Garis hias tipis dekoratif (bukan batas tombol atau kolom isian). */
    val rule: Color,
) {
    /** Alias semantik baru untuk pemasukan. */
    val income: Color get() = green
    val onIncome: Color get() = onGreen
    val incomeSoft: Color get() = greenContainer

    /** Alias semantik baru untuk bahaya/peringatan merah. */
    val red: Color get() = stamp
    val onRed: Color get() = onStamp
    val redSoft: Color get() = stampContainer
}

val LightLedgerColors = LedgerColors(
    isDark = false,
    paper = Color(0xFFF5F4EF),
    card = Color(0xFFFFFFFF),
    cardPressed = Color(0xFFEAE8DF),
    ink = Color(0xFF12182B),
    inkMuted = Color(0xFF474E63),
    cobalt = Color(0xFF2438A6),
    onCobalt = Color(0xFFFFFFFF),
    cobaltSoft = Color(0xFFE4E8F8),
    headerBg = Color(0xFF2438A6),
    onHeaderBg = Color(0xFFFFFFFF),
    yellow = Color(0xFFF4B81E),
    onYellow = Color(0xFF12182B),
    yellowSoft = Color(0xFFFCEFC4),
    green = Color(0xFF166534),
    onGreen = Color(0xFFFFFFFF),
    greenContainer = Color(0xFFDDF1E5),
    onGreenContainer = Color(0xFF12182B),
    stamp = Color(0xFFB42318),
    onStamp = Color(0xFFFFFFFF),
    stampContainer = Color(0xFFFBDADA),
    onStampContainer = Color(0xFF12182B),
    leader = Color(0xFF747B8F),
    rule = Color(0xFFD6D4CB),
)

val DarkLedgerColors = LedgerColors(
    isDark = true,
    paper = Color(0xFF0F1424),
    card = Color(0xFF181F33),
    cardPressed = Color(0xFF202942),
    ink = Color(0xFFF3F2EC),
    inkMuted = Color(0xFFB4BACB),
    cobalt = Color(0xFF9DADF5),
    onCobalt = Color(0xFF0F1424),
    cobaltSoft = Color(0xFF1E2952),
    headerBg = Color(0xFF2438A6),
    onHeaderBg = Color(0xFFF3F2EC),
    yellow = Color(0xFFF4B81E),
    onYellow = Color(0xFF0F1424),
    yellowSoft = Color(0xFF3B2E0D),
    green = Color(0xFF6FD08C),
    onGreen = Color(0xFF0F1424),
    greenContainer = Color(0xFF153423),
    onGreenContainer = Color(0xFFF3F2EC),
    stamp = Color(0xFFFF9C94),
    onStamp = Color(0xFF0F1424),
    stampContainer = Color(0xFF401C1D),
    onStampContainer = Color(0xFFF3F2EC),
    leader = Color(0xFF767E9C),
    rule = Color(0xFF2B3450),
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

/**
 * Membangun palet dari skema warna dinamis sistem (Android 12+, bawaan mati)
 * sambil menjaga keterbacaan WCAG AA dan mempertahankan arti warna kuning/hijau/merah.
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
    val cobalt = ensureContrast(
        candidate = scheme.primary.takeIfSpecified(base.cobalt),
        surfaces = surfaces,
        minRatio = 4.5,
        pullToward = if (darkTheme) Color.White else Color.Black,
    )
    val onCobalt = pickHighContrastOn(
        preferred = scheme.onPrimary.takeIfSpecified(base.onCobalt),
        bg = cobalt,
        darkOption = Color(0xFF0F1424),
        lightOption = Color.White,
    )
    val cobaltSoft = tuneContainer(
        candidate = scheme.primaryContainer.takeIfSpecified(base.cobaltSoft),
        ink = ink,
        accent = cobalt,
        anchor = card,
    )
    val green = ensureContrast(
        candidate = base.green,
        surfaces = surfaces,
        minRatio = 4.5,
        pullToward = if (darkTheme) Color.White else Color.Black,
    )
    val onGreen = pickHighContrastOn(
        preferred = base.onGreen,
        bg = green,
        darkOption = Color(0xFF0F1424),
        lightOption = Color.White,
    )
    val greenContainer = tuneContainer(
        candidate = base.greenContainer,
        ink = ink,
        accent = green,
        anchor = card,
    )
    val onGreenContainer = ensureContrast(
        candidate = base.onGreenContainer,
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
    val onStamp = pickHighContrastOn(
        preferred = base.onStamp,
        bg = stamp,
        darkOption = Color(0xFF0F1424),
        lightOption = Color.White,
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
        cobalt = cobalt,
        onCobalt = onCobalt,
        cobaltSoft = cobaltSoft,
        headerBg = base.headerBg,
        onHeaderBg = base.onHeaderBg,
        yellow = base.yellow,
        onYellow = base.onYellow,
        yellowSoft = base.yellowSoft,
        green = green,
        onGreen = onGreen,
        greenContainer = greenContainer,
        onGreenContainer = onGreenContainer,
        stamp = stamp,
        onStamp = onStamp,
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
