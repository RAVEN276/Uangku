package com.example.ui.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Radius menurut peran (R-11): yang bisa disentuh dan melayang lebih bulat,
 * yang berupa catatan lebih tegas. Baris Buku sengaja tanpa sudut.
 */
object LedgerRadius {
    val chip: Dp = 8.dp
    val field: Dp = 12.dp
    val card: Dp = 16.dp
    val button: Dp = 16.dp
    val sheet: Dp = 28.dp

    /** Radius dalam = max(4, luar - padding), supaya sudut sejajar (aturan konsentris). */
    fun inner(outer: Dp, padding: Dp): Dp = maxOf(4.dp, outer - padding)
}

object LedgerShapes {
    val chip = RoundedCornerShape(LedgerRadius.chip)
    val field = RoundedCornerShape(LedgerRadius.field)
    val card = RoundedCornerShape(LedgerRadius.card)
    val button = RoundedCornerShape(LedgerRadius.button)
    val sheet = RoundedCornerShape(topStart = LedgerRadius.sheet, topEnd = LedgerRadius.sheet)
}

/** Skala jarak. Dipakai berselang-seling, tidak satu nilai untuk semua (R-05). */
object LedgerSpace {
    val hairline = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Tinggi baris minimum. Di atas batas sentuh 48dp. */
    val rowMinHeight = 56.dp
    val touchTarget = 48.dp

    /** Lebar mulai layar lebar, tempat bilah bawah berganti rel samping. */
    val wideBreakpoint = 600.dp
    val contentMaxWidth = 720.dp
}
