package com.example.ui.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Skala radius tema kobalt-kuning-tinta (DESIGN.md):
 * kartu 12dp, tombol dan kolom 6dp, chip 4dp, lembar bawah 16dp di atas.
 * Baris Buku tetap datar (0dp).
 */
object LedgerRadius {
    val chip: Dp = 4.dp
    val field: Dp = 6.dp
    val button: Dp = 6.dp
    val card: Dp = 12.dp
    val sheet: Dp = 16.dp

    /** Radius dalam = max(2, luar - padding), supaya sudut tetap sejajar. */
    fun inner(outer: Dp, padding: Dp): Dp = maxOf(2.dp, outer - padding)
}

object LedgerShapes {
    val chip = RoundedCornerShape(LedgerRadius.chip)
    val field = RoundedCornerShape(LedgerRadius.field)
    val card = RoundedCornerShape(LedgerRadius.card)
    val button = RoundedCornerShape(LedgerRadius.button)
    val sheet = RoundedCornerShape(topStart = LedgerRadius.sheet, topEnd = LedgerRadius.sheet)
}

/** Ketebalan garis tepi dan geseran bayangan padat tanpa blur. */
object LedgerStroke {
    val rule: Dp = 1.dp
    val border: Dp = 2.dp
    val shadowOffset: Dp = 4.dp
    val shadowPressedOffset: Dp = 2.dp
}

/** Skala jarak. */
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
