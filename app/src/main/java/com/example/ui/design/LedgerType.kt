package com.example.ui.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.TabularFontFamily

/**
 * Gaya teks tema kobalt-kuning-tinta.
 * Nominal daftar memakai Atkinson Hyperlegible Next (mendukung "tnum" di tabel GSUB).
 * Judul dan nominal besar memakai DisplayFontFamily (Big Shoulders bobot 800 di API 26+,
 * cadangan Plus Jakarta Sans di API 24-25) dengan jarak baris longgar untuk skala huruf 200%.
 * Catatan: big_shoulders.ttf belum memiliki fitur OpenType "tnum" di tabel GSUB.
 */
object LedgerType {
    private const val TABULAR = "tnum"

    val amount = TextStyle(
        fontFamily = TabularFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = TABULAR,
    )

    /** Angka utama di Beranda dan Dompet (total saldo). */
    val amountHero = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = TABULAR,
    )

    val rowTitle = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )

    val rowMeta = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = TABULAR,
    )

    /** Label navigasi bawah dan rel. Selalu terlihat. */
    val navLabel = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    val groupHeader = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val screenTitle = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
    )
}
