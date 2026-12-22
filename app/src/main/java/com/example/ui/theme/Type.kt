package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Font lokal offline (tanpa font daring).
// - big_shoulders.ttf adalah font variabel Big Shoulders (axis wght 100..900, opsz 10..72)
//   yang diunggah pemilik. Default file adalah bobot 100 (Thin), sehingga FontVariation
//   wajib disetel ke bobot 700/800/900 pada API 26+. Pada API 24-25 (sebelum dukungan font
//   variabel Android), plus_jakarta_sans.ttf dipakai sebagai cadangan agar tidak tampil tipis.
// - atkinson_hyperlegible_next.ttf adalah font variabel resmi Atkinson Hyperlegible Next v2.001
//   (axis wght 200..800, default 400 Regular) dari google/fonts dengan fitur OpenType "tnum"
//   di tabel GSUB untuk isi, label, tombol, dan angka tabular di daftar.
// - Catatan: big_shoulders.ttf belum memiliki fitur "tnum" di tabel GSUB.
@OptIn(ExperimentalTextApi::class)
val DisplayFontFamily: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(
            resId = R.font.big_shoulders,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.Bold.weight),
                FontVariation.Setting("opsz", 32f),
            ),
        ),
        Font(
            resId = R.font.big_shoulders,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.ExtraBold.weight),
                FontVariation.Setting("opsz", 48f),
            ),
        ),
        Font(
            resId = R.font.big_shoulders,
            weight = FontWeight.Black,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.Black.weight),
                FontVariation.Setting("opsz", 60f),
            ),
        ),
    )
} else {
    FontFamily(
        Font(resId = R.font.plus_jakarta_sans, weight = FontWeight.Normal),
    )
}

@OptIn(ExperimentalTextApi::class)
val BodyFontFamily: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(
            resId = R.font.atkinson_hyperlegible_next,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.Normal.weight),
            ),
        ),
        Font(
            resId = R.font.atkinson_hyperlegible_next,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.Medium.weight),
            ),
        ),
        Font(
            resId = R.font.atkinson_hyperlegible_next,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.SemiBold.weight),
            ),
        ),
        Font(
            resId = R.font.atkinson_hyperlegible_next,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.Bold.weight),
            ),
        ),
        Font(
            resId = R.font.atkinson_hyperlegible_next,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(FontWeight.ExtraBold.weight),
            ),
        ),
    )
} else {
    FontFamily(
        Font(resId = R.font.atkinson_hyperlegible_next, weight = FontWeight.Normal),
    )
}

// Atkinson Hyperlegible Next v2.001 (variable) sudah mendukung OpenType "tnum" (GSUB).
val TabularFontFamily = BodyFontFamily

// Backwards-compatible alias for any callers referencing GoogleSansFontFamily
val GoogleSansFontFamily = DisplayFontFamily

/**
 * Applies tabular numeral formatting ("tnum") so financial balances, percentages,
 * and chart axes align vertically and never jitter when values update.
 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

// Skala tipografi M3 dengan jarak baris longgar agar aman pada skala huruf 200%.
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 57.sp,
        lineHeight = 68.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 45.sp,
        lineHeight = 56.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum"
    )
)
