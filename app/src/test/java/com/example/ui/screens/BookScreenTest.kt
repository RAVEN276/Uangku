package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.domain.BookFilter
import com.example.domain.LedgerEntries
import com.example.domain.LedgerEntry
import com.example.domain.MoneyFormat
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.ui.BookLoad
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class BookScreenTest {

    @get:Rule val rule = createComposeRule()

    private val money = MoneyFormat("IDR")
    private val now = 1_773_126_300_000L // hanya untuk tes

    // Data uji hanya hidup di tes.
    private val accounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH),
        Account(id = 2, name = "BCA", type = AccountType.BANK),
        Account(id = 3, name = "ShopeePay", type = AccountType.EWALLET),
    )
    private val entries = LedgerEntries.build(
        listOf(
            Transaction(id = 1, title = "Nasi uduk", amount = 25_000.0, type = "EXPENSE", category = "Makanan", timestamp = now - 3_600_000, accountId = 1),
            Transaction(id = 2, title = "Gaji", amount = 4_000_000.0, type = "INCOME", category = "Gaji", timestamp = now - 7_200_000, accountId = 2, bankSource = "BCA"),
            Transaction(id = 3, title = "Kopi", amount = 18_000.0, type = "EXPENSE", category = "Makanan", timestamp = now - 86_400_000L - 3_600_000, accountId = 3),
        ),
        listOf(Transfer(id = 1, fromAccountId = 3, toAccountId = 2, amount = 500_000.0, fee = 2_500.0, timestamp = now - 600_000)),
        accounts,
    )

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    private fun content(
        state: BookLoad, dark: Boolean = false, fontScale: Float = 1f, filter: BookFilter = BookFilter(),
        onOpen: (LedgerEntry) -> Unit = {}, onRetry: () -> Unit = {}, onReports: () -> Unit = {},
    ) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MyApplicationTheme(darkTheme = dark) {
                    BookContent(
                        language = "id", state = state, money = money, now = now,
                        snackbar = SnackbarHostState(), onOpen = onOpen, onRetry = onRetry,
                        modifier = Modifier.fillMaxSize(), initialFilter = filter,
                        onOpenReports = onReports,
                    )
                }
            }
        }
    }

    private val ready = BookLoad.Ready(entries, accounts)

    @Test fun listLight() { content(ready); rule.onRoot().captureRoboImage(shot("book-light-360")) }
    @Test fun listDark() { content(ready, dark = true); rule.onRoot().captureRoboImage(shot("book-dark-360")) }
    @Test fun listFont200() { content(ready, fontScale = 2f); rule.onRoot().captureRoboImage(shot("book-light-360-font200")) }

    @Test fun groupsShowRelativeDayLabelsAndNet() {
        content(ready)
        rule.onNodeWithText("Hari ini").assertExists()
        rule.onNodeWithText("Kemarin").assertExists()
        rule.onNode(hasContentDescription("Hari ini, Selisih hari ini +Rp3.975.000")).assertExists()
        rule.onNodeWithText("Selisih +Rp3.975.000").assertExists()
    }

    @Test fun tappingARowOpensIt() {
        var opened: LedgerEntry? = null
        content(ready, onOpen = { opened = it })
        rule.onNode(hasContentDescription("Pengeluaran, Nasi uduk", substring = true)).performClick()
        assertEquals("tx-1", opened?.key)
    }

    @Test fun transferRowOpensAsTransfer() {
        var opened: LedgerEntry? = null
        content(ready, onOpen = { opened = it })
        rule.onNode(hasContentDescription("Transfer, ShopeePay ke BCA", substring = true)).performClick()
        assertEquals("tf-1", opened?.key)
    }

    @Test fun searchNarrowsListAndNoMatchOffersClear() {
        content(ready)
        rule.onNodeWithText("Cari catatan").performTextInput("kopi")
        rule.onNode(hasContentDescription("Pengeluaran, Kopi", substring = true)).assertExists()
        rule.onAllNodesWithText("Nasi uduk").let { assertEquals(0, it.fetchSemanticsNodes().size) }

        rule.onNodeWithText("Cari catatan").performTextInput("zzz")
        rule.onNodeWithText("Tidak ada yang cocok dengan saringan").assertExists()
        rule.onNodeWithText("Hapus saringan").assertHasClickAction()
        rule.onRoot().captureRoboImage(shot("book-nomatch-light-360"))
        rule.onNodeWithText("Hapus saringan").performClick()
        rule.onNode(hasContentDescription("Pengeluaran, Nasi uduk", substring = true)).assertExists()
    }

    @Test fun filterMenuPicksKindAndShowsActiveChip() {
        content(ready)
        rule.onNodeWithText("Jenis").performClick()
        rule.onNodeWithText("Transfer").performClick()
        rule.onNodeWithText("Jenis: Transfer").assertExists()
        rule.onAllNodesWithText("Nasi uduk").let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onNode(hasContentDescription("Transfer, ShopeePay ke BCA", substring = true)).assertExists()
    }

    @Test fun emptyBookAndNoMatchAreDifferentScreens() {
        content(BookLoad.Ready(emptyList(), accounts))
        rule.onNodeWithText("Belum ada catatan").assertExists()
        rule.onAllNodesWithText("Tidak ada yang cocok dengan saringan").let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onRoot().captureRoboImage(shot("book-empty-light-360"))
    }

    @Test fun loadingNamesWhatItLoads() {
        content(BookLoad.Loading)
        rule.onNodeWithText("Memuat catatan").assertExists()
        rule.onRoot().captureRoboImage(shot("book-loading-light-360"))
    }

    @Test fun failureNamesCauseAndRetries() {
        var retried = 0
        content(BookLoad.Failed("disk penuh"), onRetry = { retried++ })
        rule.onNodeWithText("Catatan tidak bisa dibaca").assertExists()
        rule.onNodeWithText("Database di perangkat mengembalikan galat: disk penuh.").assertExists()
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(1, retried)
        rule.onRoot().captureRoboImage(shot("book-error-light-360"))
    }

    @Test
    fun applyDraftKeepsIdAndTimestampSoUndoRestoresTheSameRow() {
        val tx = Transaction(id = 7, title = "Kopi", amount = 18_000.0, type = "EXPENSE", category = "Makanan", timestamp = 1234L, accountId = 3)
        val edited = applyDraft(tx, RecordDraft(RecordKind.INCOME, 20_000.0, 2, category = "Gaji", title = " "))
        assertEquals(7, edited.id)
        assertEquals(1234L, edited.timestamp)
        assertEquals("INCOME", edited.type)
        assertEquals("Gaji", edited.title) // judul kosong memakai kategori
        assertEquals(2, edited.accountId)

        val tf = Transfer(id = 4, fromAccountId = 3, toAccountId = 2, amount = 500.0, fee = 1.0, timestamp = 99L)
        val moved = applyDraft(tf, RecordDraft(RecordKind.TRANSFER, 600.0, 1, toAccountId = 2, title = "Isi dompet", fee = 0.0))
        assertEquals(4, moved.id)
        assertEquals(99L, moved.timestamp)
        assertEquals(1, moved.fromAccountId)
        assertEquals("Isi dompet", moved.note)
        assertNotNull(moved)
    }

    @Test
    fun editSheetForExpenseOffersSaveAndDelete() {
        var saved: RecordDraft? = null
        var deleted = 0
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                com.example.ui.design.RecordSheet(
                    language = "id", accounts = accounts, onDismiss = {}, onSave = { saved = it },
                    editing = RecordDraft(RecordKind.EXPENSE, 25_000.0, 1, category = "Makanan", title = "Nasi uduk"),
                    onDelete = { deleted++ },
                )
            }
        }
        rule.onNodeWithText("Ubah catatan").assertExists()
        rule.onNodeWithText("Nasi uduk").assertExists()
        rule.onNodeWithText("Hapus catatan").performScrollTo().performClick()
        assertEquals(1, deleted)
        rule.onNodeWithText("Simpan").performScrollTo().performClick()
        assertEquals(25_000.0, saved?.amount ?: 0.0, 0.0)
        assertEquals("Nasi uduk", saved?.title)
    }

    @Test
    fun editSheetForTransferHasNoKindSwitch() {
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                com.example.ui.design.RecordSheet(
                    language = "id", accounts = accounts, onDismiss = {}, onSave = {},
                    editing = RecordDraft(RecordKind.TRANSFER, 500_000.0, 3, toAccountId = 2, fee = 2_500.0),
                )
            }
        }
        rule.onAllNodesWithText("Keluar").let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onAllNodesWithText("Masuk").let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onNodeWithText("Simpan").assertExists()
    }

    @Test
    fun savingWithoutRetypingKeepsFractionsOfAmountAndFee() {
        var saved: RecordDraft? = null
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                com.example.ui.design.RecordSheet(
                    language = "id", accounts = accounts, onDismiss = {}, onSave = { saved = it },
                    editing = RecordDraft(RecordKind.TRANSFER, 1_234.56, 3, toAccountId = 2, fee = 2.75),
                )
            }
        }
        rule.onNodeWithText("Simpan").performClick()
        assertEquals(1_234.56, saved!!.amount, 0.0)
        assertEquals(2.75, saved!!.fee, 0.0)
    }

    @Test
    fun reportsButtonInBookHeaderFiresCallback() {
        var opened = 0
        content(ready, onReports = { opened++ })
        rule.onNodeWithTag("book_open_reports_btn").performClick()
        assertEquals(1, opened)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w600dp-h900dp-xhdpi")
    fun listMedium600dpRenders() {
        content(ready)
        rule.onNodeWithText("Hari ini").assertExists()
        rule.onNodeWithTag("book_open_reports_btn").assertExists()
    }
}
