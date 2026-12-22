package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.domain.BudgetWarning
import com.example.domain.LedgerEntries
import com.example.domain.MoneyFormat
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.ui.design.RecordSheet
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.ui.test.onNodeWithTag
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class HomeScreenTest {

    @get:Rule val rule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone

    @Before
    fun setWibTimeZone() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(previousTimeZone)
    }

    private val money = MoneyFormat("IDR")
    private val now = 1_773_126_300_000L // 10 Mar 2026 14:05 WIB; hanya untuk tes

    // Data uji hanya hidup di tes.
    private val accounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH),
        Account(id = 2, name = "BCA", type = AccountType.BANK),
        Account(id = 3, name = "ShopeePay", type = AccountType.EWALLET),
    )
    private val balances = mapOf(1 to 150_000.0, 2 to 2_387_500.0, 3 to 0.0)
    private val transactions = listOf(
        Transaction(id = 1, title = "Nasi uduk", amount = 25_000.0, type = "EXPENSE", category = "Makanan", timestamp = now - 3_600_000, accountId = 1),
        Transaction(id = 2, title = "Gaji", amount = 4_000_000.0, type = "INCOME", category = "Gaji", timestamp = now - 7_200_000, accountId = 2, bankSource = "BCA"),
    )
    private val transfers = listOf(
        Transfer(id = 1, fromAccountId = 3, toAccountId = 2, amount = 500_000.0, fee = 2_500.0, timestamp = now - 600_000),
    )

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    private fun content(
        dark: Boolean,
        fontScale: Float = 1f,
        empty: Boolean = false,
        budgetWarning: BudgetWarning? = null,
        onRecord: () -> Unit = {},
        onSettings: () -> Unit = {},
        onBook: () -> Unit = {},
        onReports: () -> Unit = {},
        onPlan: () -> Unit = {},
        pendingReviewCount: Int = 0,
        onReview: () -> Unit = {},
    ) {
        val entries = if (empty) emptyList() else LedgerEntries.build(transactions, transfers, accounts)
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MyApplicationTheme(darkTheme = dark) {
                    HomeContent(
                        language = "id", userName = "Budi", accounts = accounts, balances = balances,
                        total = balances.values.sum(), entries = entries, money = money, now = now,
                        onRecord = onRecord, onOpenSettings = onSettings, onOpenBook = onBook,
                        modifier = Modifier.fillMaxSize(),
                        budgetWarning = budgetWarning,
                        onOpenReports = onReports,
                        onOpenPlan = onPlan,
                        pendingReviewCount = pendingReviewCount,
                        onOpenReview = onReview,
                    )
                }
            }
        }
    }

    @Test fun homeLight() { content(dark = false); rule.onRoot().captureRoboImage(shot("home-light-360")) }

    @Test fun homeDark() { content(dark = true); rule.onRoot().captureRoboImage(shot("home-dark-360")) }

    @Test fun homeFont200() { content(dark = false, fontScale = 2f); rule.onRoot().captureRoboImage(shot("home-light-360-font200")) }

    @Test
    fun emptyHomeExplainsAndOffersTwoActions() {
        content(dark = false, empty = true)
        rule.onNodeWithText("Belum ada catatan", substring = true).assertExists()
        rule.onNodeWithText("Buka pengaturan").assertHasClickAction()
        rule.onAllNodesWithText("Catat")[0].assertHasClickAction()
        rule.onRoot().captureRoboImage(shot("home-empty-light-360"))
    }

    @Test
    fun todayTotalsExcludeTransferAndControlsFire() {
        var recorded = 0; var settings = 0; var book = 0
        content(dark = false, onRecord = { recorded++ }, onSettings = { settings++ }, onBook = { book++ })
        // Pemasukan hari ini 4.000.000 dan pengeluaran 25.000; transfer Rp500.000 tidak dihitung.
        rule.onAllNodesWithText("+Rp4.000.000", useUnmergedTree = true)[0].assertExists()
        rule.onAllNodesWithText("−Rp25.000", useUnmergedTree = true)[0].assertExists()
        rule.onAllNodesWithText("−Rp500.000", useUnmergedTree = true).let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onNode(hasContentDescription("Pengaturan")).performClick()
        rule.onAllNodesWithText("Catat")[0].performClick()
        rule.onNodeWithText("Buka semua di Buku").performClick()
        assertEquals(listOf(1, 1, 1), listOf(recorded, settings, book))
    }

    @Test
    fun transferRowReadsAsOneEntryWithFee() {
        content(dark = false)
        rule.onNode(hasContentDescription("Transfer, ShopeePay ke BCA, Rp500.000, 13:55, biaya Rp2.500")).assertExists()
    }

    @Test
    fun recordSheetRejectsEmptyAmountThenSavesValidDraft() {
        var saved: RecordDraft? = null
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                RecordSheet(language = "id", accounts = accounts, onDismiss = {}, onSave = { saved = it })
            }
        }
        // Dua tombol bernama "Catat" (judul lembar dan tombol simpan): tombol simpan adalah yang bisa diklik.
        rule.onAllNodesWithText("Catat").filter(hasClickAction())[0].performClick()
        rule.onNodeWithText("Isi nominal lebih dari nol.").assertExists()
        assertNull(saved)

        rule.onNodeWithText("Nominal").performTextInput("25000")
        rule.onAllNodesWithText("Catat").filter(hasClickAction())[0].performClick()
        val result = saved
        assertNotNull(result)
        assertEquals(RecordKind.EXPENSE, result!!.kind)
        assertEquals(25_000.0, result.amount, 0.0)
        assertEquals("Makanan", result.effectiveTitle())
        assertEquals(1, result.fromAccountId)
    }

    @Test
    fun transferNeedsDestinationInSheet() {
        var saved: RecordDraft? = null
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                RecordSheet(language = "id", accounts = accounts, onDismiss = {}, onSave = { saved = it })
            }
        }
        rule.onNodeWithText("Pindah").performClick()
        rule.onNodeWithText("Nominal").performTextInput("500000")
        rule.onAllNodesWithText("Catat").filter(hasClickAction())[0].performClick()
        rule.onNodeWithText("Pilih dua rekening yang berbeda.").assertExists()
        assertNull(saved)

        // Chip BCA muncul di grup "Dari rekening" dan "Ke rekening"; yang kedua adalah tujuan.
        rule.onAllNodesWithText("BCA")[1].performClick()
        rule.onAllNodesWithText("Catat").filter(hasClickAction())[0].performClick()
        assertEquals(RecordKind.TRANSFER, saved?.kind)
        assertEquals(2, saved?.toAccountId)
    }

    @Test
    fun budgetWarningOneLinerAndReportsButtonWork() {
        var openedReports = 0
        var openedPlan = 0
        val warning = BudgetWarning(
            category = "Makanan",
            spent = 450_000.0,
            limit = 400_000.0,
            percent = 113,
            thresholdPercent = 80,
            exceeded = true,
        )
        content(
            dark = false,
            budgetWarning = warning,
            onReports = { openedReports++ },
            onPlan = { openedPlan++ },
        )
        rule.onNodeWithText("Anggaran Makanan lewat batas (113%): Rp450.000 dari Rp400.000.").assertExists()
        rule.onNodeWithTag("home_budget_warning").performClick()
        rule.onNodeWithTag("home_open_reports_btn").performClick()
        assertEquals(1, openedPlan)
        assertEquals(1, openedReports)
    }

    @Test
    fun recordSheetOffersScanReceiptForNewEntriesAndPassesChosenAccount() {
        var scannedAccountId: Int? = null
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                RecordSheet(
                    language = "id",
                    accounts = accounts,
                    onDismiss = {},
                    onSave = {},
                    onScanReceipt = { scannedAccountId = it },
                )
            }
        }
        rule.onNodeWithText("BCA").performClick()
        rule.onNodeWithTag("record_scan_receipt_btn").performClick()
        assertEquals(2, scannedAccountId)
    }

    @Test
    fun loadingAndFailedStatesShowCauseAndRetry() {
        var loading by mutableStateOf(true)
        var error by mutableStateOf<String?>(null)
        var retried = 0
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                HomeContent(
                    language = "id",
                    userName = "Budi",
                    accounts = emptyList(),
                    balances = emptyMap(),
                    total = 0.0,
                    entries = emptyList(),
                    money = money,
                    now = now,
                    onRecord = {},
                    onOpenSettings = {},
                    onOpenBook = {},
                    isLoading = loading,
                    errorCause = error,
                    onRetry = { retried++ },
                )
            }
        }
        rule.onNodeWithTag("home_loading_state").assertExists()
        rule.onNodeWithText("Memuat saldo dan catatan").assertExists()

        rule.runOnIdle {
            loading = false
            error = "disk penuh"
        }
        rule.onNodeWithTag("home_error_state").assertExists()
        rule.onNodeWithText("Database di perangkat mengembalikan galat: disk penuh.").assertExists()
        rule.onNodeWithTag("home_retry_btn").performClick()
        assertEquals(1, retried)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w600dp-h900dp-xhdpi")
    fun homeMedium600dpRenders() {
        content(dark = false)
        rule.onNodeWithTag("home_open_reports_btn").assertExists()
        rule.onAllNodesWithText("Catat")[0].assertHasClickAction()
    }

    @Test
    fun pendingReviewBlockAndTransferTodayBlockWork() {
        var openedReview = 0
        content(dark = false, pendingReviewCount = 2, onReview = { openedReview++ })
        rule.onNodeWithText("Masuk").assertExists()
        rule.onNodeWithText("Keluar").assertExists()
        rule.onNodeWithText("Pindah").assertExists()
        rule.onAllNodesWithText("Rp500.000", useUnmergedTree = true)[0].assertExists()
        rule.onNodeWithTag("home_review_queue_row").assertHasClickAction().performClick()
        assertEquals(1, openedReview)
    }
}
