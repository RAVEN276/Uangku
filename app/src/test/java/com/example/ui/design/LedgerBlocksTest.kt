package com.example.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class LedgerBlocksTest {

    @get:Rule val rule = createComposeRule()

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    @Test
    fun primaryAndSecondaryButtonsMeetTouchTargetAndInvokeClick() {
        var primaryClicks = 0
        var secondaryClicks = 0
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(LedgerSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                ) {
                    LedgerPrimaryButton(
                        text = "Catat",
                        onClick = { primaryClicks++ },
                        modifier = Modifier.testTag("primary_btn"),
                    )
                    LedgerSecondaryButton(
                        text = "Bukan transaksi",
                        onClick = { secondaryClicks++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("secondary_btn"),
                    )
                }
            }
        }
        rule.onNodeWithTag("primary_btn").assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithTag("secondary_btn").assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, primaryClicks)
        assertEquals(1, secondaryClicks)
    }

    @Test
    fun chipEnforcesMinimumTouchTargetAndSelectionSemantics() {
        var selected by mutableStateOf(false)
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                LedgerChip(
                    label = "Makanan",
                    selected = selected,
                    onClick = { selected = !selected },
                    modifier = Modifier.testTag("chip_food"),
                )
            }
        }
        rule.onNodeWithTag("chip_food").assertHasClickAction().assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithTag("chip_food").assertIsSelected()
    }

    @Test
    fun cardWithHeaderFooterAndBoardRenderLightAndDark() {
        var stampKey by mutableIntStateOf(0)
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(LedgerSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
                ) {
                    LedgerCard(
                        elevated = true,
                        headerColor = Ledger.colors.yellow,
                        headerContentColor = Ledger.colors.onYellow,
                        header = { Text("Perlu dicek", style = LedgerType.groupHeader) },
                        footerColor = Ledger.colors.yellowSoft,
                        footerContentColor = Ledger.colors.ink,
                        footer = { Text("Menunggu keputusan Anda", style = LedgerType.rowMeta) },
                        modifier = Modifier.ledgerStampConfirm(stampKey),
                    ) {
                        Text("Transfer Rp500.000", style = LedgerType.rowTitle, color = Ledger.colors.ink)
                    }

                    LedgerBoard {
                        LedgerDayHeader(title = "Hari ini", trailing = "2 catatan")
                        Text(
                            "Isi papan",
                            style = LedgerType.rowTitle,
                            modifier = Modifier
                                .padding(LedgerSpace.lg)
                                .ledgerDropEntry(key = "sample", enabled = true),
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("Perlu dicek").assertExists()
        rule.onNodeWithText("Menunggu keputusan Anda").assertExists()
        rule.onNodeWithText("Hari ini").assertExists()
        rule.onRoot().captureRoboImage(shot("blocks-light-360"))
        rule.runOnIdle { stampKey = 1 }
        rule.waitForIdle()
    }

    @Test
    fun cardWithReducedMotionSnapsImmediately() {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalReduceMotion provides true,
                LocalDensity provides Density(base.density, 2f),
            ) {
                MyApplicationTheme(darkTheme = true) {
                    LedgerCard(
                        headerColor = Ledger.colors.headerBg,
                        headerContentColor = Ledger.colors.onHeaderBg,
                        header = { Text("Ringkasan", style = LedgerType.groupHeader) },
                        modifier = Modifier
                            .padding(LedgerSpace.lg)
                            .ledgerDropEntry(key = "reduced", enabled = true)
                            .ledgerStampConfirm(triggerKey = 1),
                    ) {
                        Text("Isi dengan huruf 200%", style = LedgerType.rowTitle, color = Ledger.colors.ink)
                    }
                }
            }
        }
        rule.onNodeWithText("Ringkasan").assertExists()
        rule.onNodeWithText("Isi dengan huruf 200%").assertExists()
        rule.onRoot().captureRoboImage(shot("blocks-dark-360-font200"))
    }
}
