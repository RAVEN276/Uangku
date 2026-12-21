package com.example.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.ui.screens.WalletContent
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class LedgerComponentsTest {

    @get:Rule val rule = createComposeRule()

    private val money = MoneyFormat("IDR")

    // Data uji di bawah ini hanya hidup di tes dan tidak pernah masuk aplikasi.
    private val accounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 150_000.0),
        Account(id = 2, name = "BCA", type = AccountType.BANK, initialBalance = 2_400_000.0),
        Account(id = 3, name = "ShopeePay", type = AccountType.EWALLET, initialBalance = 0.0),
    )
    private val balances = mapOf(1 to 150_000.0, 2 to 2_387_500.0, 3 to -50_000.0)

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    @Test
    fun rowIsOneTouchTargetAndReadsAsOneSentence() {
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                LedgerRow(
                    title = "BCA",
                    amount = 1_250_000.0,
                    kind = AmountKind.BALANCE,
                    money = money,
                    subtitle = "Bank",
                    spokenKind = "Saldo",
                    onClick = {},
                    modifier = Modifier.testTag("row"),
                )
            }
        }
        rule.onNodeWithTag("row")
            .assertHasClickAction()
            .assertHeightIsAtLeast(56.dp)
        rule.onNode(hasContentDescription("Saldo, BCA, Rp1.250.000, Bank")).assertExists()
    }

    @Test
    fun longTitleShrinksButAmountStaysWholeAndInside() {
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                Box(Modifier.width(280.dp).testTag("box")) {
                    LedgerRow(
                        title = "Pembayaran tagihan listrik dan air bulan ini untuk rumah orang tua di kampung",
                        amount = 12_500_000.0,
                        kind = AmountKind.EXPENSE,
                        money = money,
                    )
                }
            }
        }
        val box = rule.onNodeWithTag("box").getUnclippedBoundsInRoot()
        val amount = rule.onNodeWithText("−Rp12.500.000", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("nominal harus di dalam kotak", amount.right <= box.right + 0.5.dp)
        assertTrue("nominal harus punya lebar penuh", amount.width > 80.dp)
    }

    @Test
    fun walletLightCompact() = snapshot("wallet-light-360", dark = false)

    @Test
    fun walletDarkCompact() = snapshot("wallet-dark-360", dark = true)

    @Test
    fun walletLightFontScale200() = snapshot("wallet-light-360-font200", dark = false, fontScale = 2f)

    @Test
    fun walletEmptyState() {
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                WalletContent("id", emptyList(), emptyMap(), 0.0, money, onAddAccount = { _, _, _ -> })
            }
        }
        rule.onNodeWithText("Belum ada rekening").assertExists()
        rule.onNodeWithText("Tambah rekening").assertHasClickAction()
        rule.onRoot().captureRoboImage(shot("wallet-empty-light-360"))
    }

    @Test
    fun walletLoadingAndFailedStatesShowCauseAndRetry() {
        var loading by mutableStateOf(true)
        var error by mutableStateOf<String?>(null)
        var retried = 0

        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                WalletContent(
                    language = "id",
                    accounts = emptyList(),
                    balances = emptyMap(),
                    total = 0.0,
                    money = money,
                    onAddAccount = { _, _, _ -> },
                    isLoading = loading,
                    errorCause = error,
                    onRetry = { retried++ },
                )
            }
        }
        rule.onNodeWithTag("wallet_loading_state").assertExists()
        rule.onNodeWithText("Memuat rekening").assertExists()

        rule.runOnIdle {
            loading = false
            error = "disk penuh"
        }
        rule.onNodeWithTag("wallet_error_state").assertExists()
        rule.onNodeWithText("Database di perangkat mengembalikan galat: disk penuh.").assertExists()
        rule.onNodeWithTag("wallet_retry_btn").performClick()
        assertEquals(1, retried)
    }

    @Test
    fun walletMedium600dpRenders() {
        RuntimeEnvironment.setQualifiers("w600dp-h900dp-xxhdpi")
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                WalletContent("id", accounts, balances, balances.values.sum(), money, onAddAccount = { _, _, _ -> })
            }
        }
        rule.onAllNodesWithText("Dompet", useUnmergedTree = true)[0].assertExists()
        rule.onNodeWithText("Tambah rekening").assertHasClickAction()
    }

    @Test fun navCompactLight() = navShot("nav-compact-light", "w360dp-h780dp-xxhdpi", dark = false)

    @Test fun navMedium600dpLight() = navShot("nav-medium-light", "w600dp-h900dp-xxhdpi", dark = false)

    @Test fun navCompactDark() = navShot("nav-compact-dark", "w360dp-h780dp-xxhdpi", dark = true)

    @Test fun navWideLight() = navShot("nav-wide-light", "w840dp-h600dp-xxhdpi", dark = false)

    @Test
    fun everyDestinationIsReachableByTap() {
        var selected by mutableStateOf(LedgerDestination.BOOK)
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                LedgerScaffold(current = selected, onSelect = { selected = it }, language = "id") { d ->
                    Text(d.label("id"))
                }
            }
        }
        LedgerDestination.entries.filter { it.inBar }.forEach { d ->
            rule.onNodeWithTag("nav_tab_${d.route}").performClick()
            rule.waitForIdle()
            assertEquals(d, selected)
        }
    }

    @Test
    fun settingsIsNotATabButHasADestination() {
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                LedgerScaffold(current = LedgerDestination.SETTINGS, onSelect = {}, language = "id") { Text("isi") }
            }
        }
        rule.onNodeWithTag("nav_tab_settings").assertDoesNotExist()
        rule.onNodeWithTag("nav_tab_dashboard").assertExists()
    }

    private fun navShot(name: String, qualifiers: String, dark: Boolean) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        rule.setContent {
            MyApplicationTheme(darkTheme = dark) {
                LedgerScaffold(current = LedgerDestination.BOOK, onSelect = {}, language = "id") { d ->
                    Box(Modifier.fillMaxSize()) { Text(d.label("id")) }
                }
            }
        }
        rule.onNodeWithTag("floating_navigation_bar").assertExists()
        rule.onRoot().captureRoboImage(shot(name))
    }

    private fun snapshot(name: String, dark: Boolean, fontScale: Float = 1f) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MyApplicationTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize()) {
                        WalletContent("id", accounts, balances, balances.values.sum(), money, onAddAccount = { _, _, _ -> })
                    }
                }
            }
        }
        rule.onAllNodesWithText("Dompet", useUnmergedTree = true)[0].assertExists()
        rule.onRoot().captureRoboImage(shot(name))
    }
}
