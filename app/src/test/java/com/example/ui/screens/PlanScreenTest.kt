package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import com.example.domain.MoneyFormat
import com.example.ui.PlanLoad
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class PlanScreenTest {

    @get:Rule val rule = createComposeRule()

    private val money = MoneyFormat("IDR")
    private val now = 1_773_126_300_000L // 10 Mar 2026; hanya untuk tes

    // Data uji hanya hidup di tes.
    private val goal = SavingGoal(1, "Liburan", 3_000_000.0, 0.0, "Desember", "Lainnya", accountId = 2)
    private val legacy = SavingGoal(2, "Motor", 9_000_000.0, 400_000.0, "", "Lainnya")
    private val bill = RecurringBill(1, "Listrik", 350_000.0, "Tagihan", "Bulanan", "Tanggal 5")
    private val ready = PlanLoad.Ready(
        budgets = listOf(Budget("Makanan", 500_000.0), Budget("Belanja", 200_000.0)),
        goals = listOf(goal, legacy),
        bills = listOf(bill),
        transactions = listOf(
            Transaction(title = "a", amount = 420_000.0, type = "EXPENSE", category = "Makanan", timestamp = now),
            Transaction(title = "b", amount = 260_000.0, type = "EXPENSE", category = "Belanja", timestamp = now),
        ),
        accounts = listOf(Account(id = 1, name = "Dompet", type = AccountType.CASH), Account(id = 2, name = "Liburan", type = AccountType.SAVINGS)),
        balances = mapOf(1 to 0.0, 2 to 750_000.0),
    )
    private val empty = PlanLoad.Ready(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyMap())

    private fun content(state: PlanLoad, dark: Boolean = false, fontScale: Float = 1f, onAction: (PlanAction) -> Unit = {}, onRetry: () -> Unit = {}) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MyApplicationTheme(darkTheme = dark) {
                    PlanContent(
                        language = "id", state = state, money = money, now = now,
                        snackbar = SnackbarHostState(), onAction = onAction, onRetry = onRetry,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    @Test fun planLight() { content(ready); rule.onRoot().captureRoboImage(shot("plan-light-360")) }
    @Test fun planDark() { content(ready, dark = true); rule.onRoot().captureRoboImage(shot("plan-dark-360")) }
    @Test fun planFont200() { content(ready, fontScale = 2f); rule.onRoot().captureRoboImage(shot("plan-light-360-font200")) }
    @Test @Config(qualifiers = "w360dp-h1400dp-xxhdpi")
    fun planWholePage() { content(ready); rule.onRoot().captureRoboImage(shot("plan-light-360-tall")) }

    @Test fun budgetsStateNumbersInText() {
        content(ready)
        rule.onNode(hasContentDescription("Makanan, Rp420.000, Sisa Rp80.000 dari Rp500.000")).assertExists()
        rule.onNodeWithText("Sudah terpakai 80% atau lebih.").assertExists()
        rule.onNode(hasContentDescription("Belanja, Rp260.000, Batas Rp200.000")).assertExists()
        rule.onNodeWithText("Lewat Rp60.000.").assertExists()
    }

    @Test @Config(qualifiers = "w360dp-h1400dp-xxhdpi")
    fun rowButtonsSendTheRightAction() {
        val actions = mutableListOf<PlanAction>()
        content(ready, onAction = { actions.add(it) })
        rule.onNode(hasContentDescription("Setor ke Liburan")).performClick()
        rule.onNode(hasContentDescription("Tarik dari Liburan")).performClick()
        rule.onNode(hasContentDescription("Buat rekening tabungan, Motor")).performClick()
        rule.onNode(hasContentDescription("Sudah bayar Listrik")).performClick()
        rule.onNodeWithText("Lewat jatuh tempo.").assertExists()
        assertEquals(
            listOf(
                PlanAction.MoveGoal(goal, true), PlanAction.MoveGoal(goal, false),
                PlanAction.AttachGoal(legacy), PlanAction.PayBill(bill),
            ),
            actions,
        )
    }

    @Test @Config(qualifiers = "w360dp-h1400dp-xxhdpi")
    fun emptyPlanOffersThreeAddActions() {
        val actions = mutableListOf<PlanAction>()
        content(empty, onAction = { actions.add(it) })
        rule.onNodeWithText("Tambah anggaran").performClick()
        rule.onNodeWithText("Tambah target").performClick()
        rule.onNodeWithText("Tambah tagihan").performClick()
        assertEquals(listOf(PlanAction.EditBudget(null), PlanAction.EditGoal(null), PlanAction.EditBill(null)), actions)
        rule.onRoot().captureRoboImage(shot("plan-empty-light-360"))
    }

    @Test fun loadingAndFailureAreDistinct() {
        var retried = 0
        content(PlanLoad.Failed("disk penuh"), onRetry = { retried++ })
        rule.onNodeWithText("Rencana tidak bisa dibaca").assertExists()
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(1, retried)
    }

    @Test fun budgetSheetHidesTakenScopesAndRequiresAmount() {
        var saved: Budget? = null
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                BudgetSheet("id", existing = null, takenCategories = setOf("ALL", "Makanan"), onDismiss = {}, onSave = { saved = it }, onDelete = {})
            }
        }
        rule.onAllNodesWithText("Semua pengeluaran").let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onAllNodesWithText("Makanan").let { assertEquals(0, it.fetchSemanticsNodes().size) }
        rule.onNodeWithText("Simpan").performClick()
        rule.onNodeWithText("Isi nominal lebih dari nol.").assertExists()
        assertNull(saved)
        rule.onNodeWithText("Batas").performTextInput("750000")
        rule.onNodeWithText("Simpan").performClick()
        assertEquals("DAILY", saved?.category)
        assertEquals(750_000.0, saved?.limitAmount ?: 0.0, 0.0)
    }

    @Test fun billSheetRequiresNameAmountAndDueDay() {
        var saved: RecurringBill? = null
        rule.setContent {
            MyApplicationTheme(darkTheme = false) {
                BillSheet("id", existing = null, onDismiss = {}, onSave = { saved = it }, onDelete = {})
            }
        }
        rule.onNodeWithText("Simpan").performClick()
        rule.onNodeWithText("Isi nama.").assertExists()
        rule.onNodeWithText("Nama tagihan").performTextInput("Sewa")
        rule.onNodeWithText("Nominal").performTextInput("1000000")
        rule.onNodeWithText("Simpan").performClick()
        rule.onNodeWithText("Isi tanggal 1 sampai 31.").assertExists()
        assertNull(saved)
        rule.onNodeWithText("Tanggal jatuh tempo (1 sampai 31)").performTextInput("7")
        rule.onNodeWithText("Simpan").performClick()
        assertEquals("Tanggal 7", saved?.dueDate)
    }
}
