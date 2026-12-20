package com.example.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** Memastikan pasangan warna di DESIGN.md lolos WCAG AA, dihitung dengan rumus, bukan dikira-kira. */
class LedgerColorsTest {

    private fun lin(c: Int): Double {
        val v = c / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val argb = color.toArgb()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun assertText(name: String, fg: Color, bg: Color) {
        val r = ratio(fg, bg)
        assertTrue("$name: kontras teks ${"%.2f".format(r)} < 4.5", r >= 4.5)
    }

    private fun assertNonText(name: String, fg: Color, bg: Color) {
        val r = ratio(fg, bg)
        assertTrue("$name: kontras komponen ${"%.2f".format(r)} < 3.0", r >= 3.0)
    }

    private fun check(label: String, c: LedgerColors) {
        for ((surfaceName, surface) in listOf("paper" to c.paper, "card" to c.card, "cardPressed" to c.cardPressed)) {
            assertText("$label ink/$surfaceName", c.ink, surface)
            assertText("$label inkMuted/$surfaceName", c.inkMuted, surface)
            assertText("$label green/$surfaceName", c.green, surface)
            assertText("$label stamp/$surfaceName", c.stamp, surface)
            assertNonText("$label leader/$surfaceName", c.leader, surface)
        }
        assertText("$label onGreen/green", c.onGreen, c.green)
        assertText("$label onStamp/stamp", c.onStamp, c.stamp)
        assertText("$label onGreenContainer/greenContainer", c.onGreenContainer, c.greenContainer)
        assertText("$label onStampContainer/stampContainer", c.onStampContainer, c.stampContainer)
        assertText("$label ink/greenContainer", c.ink, c.greenContainer)
        assertNonText("$label green icon/greenContainer", c.green, c.greenContainer)
        // Bilah kemajuan di Rencana: isian terhadap jalurnya.
        assertNonText("$label green/rule", c.green, c.rule)
        assertNonText("$label stamp/rule", c.stamp, c.rule)
    }

    @Test fun lightPaletteMeetsAA() = check("light", LightLedgerColors)

    @Test fun darkPaletteMeetsAA() = check("dark", DarkLedgerColors)

    @Test fun lightAndDarkAreFlaggedCorrectly() {
        assertTrue(!LightLedgerColors.isDark)
        assertTrue(DarkLedgerColors.isDark)
    }
}
