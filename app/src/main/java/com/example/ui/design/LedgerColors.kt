package com.example.ui.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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

/** Akses token dari composable: `Ledger.colors.ink`. */
object Ledger {
    val colors: LedgerColors
        @Composable @ReadOnlyComposable get() = LocalLedgerColors.current
}
