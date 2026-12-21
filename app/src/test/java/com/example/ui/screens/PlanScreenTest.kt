package com.example.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import com.example.domain.MoneyFormat
import com.example.ui.PlanBudgetItem
import com.example.ui.PlanCalculations
import com.example.ui.PlanLoad
import com.example.ui.PlanRecurringBillItem
import com.example.ui.PlanSavingGoalItem
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlanScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val money = MoneyFormat("IDR", 16_000.0)
    private val sampleAccounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 500_000.0),
        Account(id = 2, name = "Tabungan Liburan", type = AccountType.BANK, initialBalance = 1_200_000.0),
    )

    @Test
    fun planCalculationsComputeBudgetsAndBillCyclesAccurately() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val sameDayEarlier = now - 3_600_000L
        val earlierMonth = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 2, 12, 0, 0)
        }.timeInMillis
        val lastMonth = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 20, 12, 0, 0)
        }.timeInMillis

        val budgets = listOf(
            Budget(category = "ALL", limitAmount = 500_000.0),
            Budget(category = "DAILY", limitAmount = 100_000.0),
            Budget(category = "Makanan", limitAmount = 200_000.0),
        )
        val txs = listOf(
            Transaction(id = 1, title = "Makan", amount = 150_000.0, type = "EXPENSE", category = "Makanan", timestamp = sameDayEarlier),
            Transaction(id = 2, title = "Transport", amount = 100_000.0, type = "EXPENSE", category = "Transportasi", timestamp = earlierMonth),
            Transaction(id = 3, title = "Bulan lalu", amount = 900_000.0, type = "EXPENSE", category = "Makanan", timestamp = lastMonth),
            Transaction(id = 4, title = "Gaji", amount = 4_000_000.0, type = "INCOME", category = "Gaji", timestamp = sameDayEarlier),
        )

        val items = PlanCalculations.buildBudgetItems(budgets, txs, now)
        val all = items.first { it.budget.category == "ALL" }
        val daily = items.first { it.budget.category == "DAILY" }
        val food = items.first { it.budget.category == "Makanan" }

        assertEquals(250_000.0, all.spent, 0.01)
        assertFalse(all.exceeded)
        assertEquals(150_000.0, daily.spent, 0.01)
        assertTrue(daily.exceeded)
        assertEquals(150_000.0, food.spent, 0.01)
        assertFalse(food.exceeded)

        val monthlyBill = RecurringBill(1, "Internet", 300_000.0, "Sewa", "Bulanan", "Tanggal 10", earlierMonth)
        val unpaidMonthly = monthlyBill.copy(lastClaimedTimestamp = lastMonth)
        assertTrue(PlanCalculations.isBillPaidInCycle(monthlyBill, now))
        assertFalse(PlanCalculations.isBillPaidInCycle(unpaidMonthly, now))
    }

    @Test
    fun loadingAndFailedStatesShowHonestMessagesAndRetry() {
        var retried = false
        var currentState by mutableStateOf<PlanLoad>(PlanLoad.Loading)
        rule.setContent {
            PlanHost(state = currentState, onRetry = { retried = true })
        }
        rule.onNodeWithText("Memuat rencana").assertIsDisplayed()

        rule.runOnIdle {
            currentState = PlanLoad.Failed("Disk penuh")
        }
        rule.onNodeWithText("Rencana belum bisa dibaca").assertIsDisplayed()
        rule.onNodeWithText("Coba lagi").performClick()
        assertTrue(retried)
    }

    @Test
    fun emptySectionsDisplayInvitationPerSectionAndActionCallbacks() {
        var addBudgetClicks = 0
        var addGoalClicks = 0
        var addBillClicks = 0

        rule.setContent {
            PlanHost(
                state = PlanLoad.Ready(
                    budgets = emptyList(),
                    savingGoals = emptyList(),
                    recurringBills = emptyList(),
                    activeAccounts = sampleAccounts,
                    accountBalances = mapOf(1 to 500_000.0),
                ),
                onAddBudget = { addBudgetClicks++ },
                onAddGoal = { addGoalClicks++ },
                onAddBill = { addBillClicks++ },
            )
        }

        scrollToTag("plan_empty_budgets")
        rule.onNodeWithTag("plan_empty_budgets").assertIsDisplayed()
        scrollToTag("plan_empty_goals")
        rule.onNodeWithTag("plan_empty_goals").assertIsDisplayed()
        scrollToTag("plan_empty_bills")
        rule.onNodeWithTag("plan_empty_bills").assertIsDisplayed()

        scrollToTag("plan_add_budget_button")
        rule.onNodeWithTag("plan_add_budget_button").performClick()
        scrollToTag("plan_add_goal_button")
        rule.onNodeWithTag("plan_add_goal_button").performClick()
        scrollToTag("plan_add_bill_button")
        rule.onNodeWithTag("plan_add_bill_button").performClick()

        assertEquals(1, addBudgetClicks)
        assertEquals(1, addGoalClicks)
        assertEquals(1, addBillClicks)
    }

    @Test
    fun budgetsGoalsAndBillsRenderNumbersLegacyAccountActionAndPayAction() {
        var createdAccountForLegacy = false
        var depositedGoal = false
        var paidBill = false

        val ready = PlanLoad.Ready(
            budgets = listOf(
                PlanBudgetItem(Budget("Makanan", 500_000.0), spent = 380_000.0, remaining = 120_000.0, percent = 76, exceeded = false),
                PlanBudgetItem(Budget("DAILY", 100_000.0), spent = 130_000.0, remaining = -30_000.0, percent = 130, exceeded = true),
            ),
            savingGoals = listOf(
                PlanSavingGoalItem(
                    goal = SavingGoal(1, "Liburan", 2_000_000.0, 1_200_000.0, "Des 2026", "Liburan"),
                    linkedAccount = sampleAccounts[1],
                    collectedAmount = 1_200_000.0,
                    percent = 60,
                ),
                PlanSavingGoalItem(
                    goal = SavingGoal(2, "Target Lama", 1_000_000.0, 250_000.0, "Jan 2027", "Lainnya"),
                    linkedAccount = null,
                    collectedAmount = 250_000.0,
                    percent = 25,
                ),
            ),
            recurringBills = listOf(
                PlanRecurringBillItem(
                    bill = RecurringBill(10, "Internet rumah", 350_000.0, "Sewa", "Bulanan", "Tanggal 10", 0L),
                    isPaidThisCycle = false,
                    dueDay = 10,
                ),
            ),
            activeAccounts = sampleAccounts,
            accountBalances = mapOf(1 to 500_000.0, 2 to 1_200_000.0),
        )

        rule.setContent {
            PlanHost(
                state = ready,
                onCreateGoalAccount = { createdAccountForLegacy = true },
                onDepositGoal = { depositedGoal = true },
                onPayBill = { paidBill = true },
            )
        }

        scrollToMatcher(hasText("Sisa Rp120.000 dari Rp500.000 (76%)"))
        rule.onNodeWithText("Sisa Rp120.000 dari Rp500.000 (76%)").assertIsDisplayed()
        scrollToMatcher(hasText("Lewat Rp30.000 dari Rp100.000 (130%)"))
        rule.onNodeWithText("Lewat Rp30.000 dari Rp100.000 (130%)").assertIsDisplayed()

        scrollToTag("plan_goal_deposit_1")
        rule.onNodeWithTag("plan_goal_deposit_1").performClick()
        assertTrue(depositedGoal)

        scrollToTag("plan_goal_create_account_2")
        rule.onNodeWithTag("plan_goal_create_account_2").performClick()
        assertTrue(createdAccountForLegacy)

        scrollToTag("plan_bill_pay_10")
        rule.onNodeWithTag("plan_bill_pay_10").performClick()
        assertTrue(paidBill)
    }

    private fun scrollToTag(tag: String) {
        scrollToMatcher(hasTestTag(tag))
    }

    private fun scrollToMatcher(matcher: SemanticsMatcher) {
        rule.onNodeWithTag("plan_lazy_list")
            .performScrollToNode(matcher or hasAnyDescendant(matcher))
    }

    @Test
    fun filterChipsAndDarkDynamicThemeWorkWithoutClip() {
        rule.setContent {
            PlanHost(
                dark = true,
                dynamic = true,
                state = PlanLoad.Ready(
                    budgets = listOf(PlanBudgetItem(Budget("ALL", 1_000_000.0), 200_000.0, 800_000.0, 20, false)),
                    savingGoals = emptyList(),
                    recurringBills = emptyList(),
                    activeAccounts = sampleAccounts,
                    accountBalances = mapOf(1 to 500_000.0),
                ),
            )
        }

        rule.onNodeWithTag("plan_filter_goals").performClick()
        rule.onNodeWithTag("plan_empty_goals").assertIsDisplayed()
        rule.onNodeWithTag("plan_filter_budgets").performClick()
        rule.onNodeWithTag("plan_budget_card_ALL").assertIsDisplayed()
    }

    @Test
    fun planFont200RendersBudgetsGoalsAndBills() {
        val ready = PlanLoad.Ready(
            budgets = listOf(PlanBudgetItem(Budget("Makanan", 500_000.0), 380_000.0, 120_000.0, 76, false)),
            savingGoals = listOf(
                PlanSavingGoalItem(
                    goal = SavingGoal(1, "Dana darurat", 2_000_000.0, 600_000.0, "Des 2026", "Lainnya"),
                    linkedAccount = sampleAccounts[1],
                    collectedAmount = 600_000.0,
                    percent = 30,
                ),
            ),
            recurringBills = listOf(
                PlanRecurringBillItem(
                    bill = RecurringBill(10, "Internet rumah", 350_000.0, "Sewa", "Bulanan", "Tanggal 10", 0L),
                    isPaidThisCycle = false,
                    dueDay = 10,
                ),
            ),
            activeAccounts = sampleAccounts,
            accountBalances = mapOf(1 to 500_000.0, 2 to 600_000.0),
        )
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                PlanHost(state = ready)
            }
        }
        scrollToTag("plan_budget_card_Makanan")
        rule.onNodeWithTag("plan_budget_card_Makanan").assertExists()
        scrollToTag("plan_goal_deposit_1")
        rule.onNodeWithTag("plan_goal_deposit_1").assertExists()
        scrollToTag("plan_bill_pay_10")
        rule.onNodeWithTag("plan_bill_pay_10").assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w600dp-h900dp-xhdpi")
    fun planMedium600dpRenders() {
        val ready = PlanLoad.Ready(
            budgets = listOf(PlanBudgetItem(Budget("ALL", 1_000_000.0), 200_000.0, 800_000.0, 20, false)),
            savingGoals = emptyList(),
            recurringBills = emptyList(),
            activeAccounts = sampleAccounts,
            accountBalances = mapOf(1 to 500_000.0),
        )
        rule.setContent {
            PlanHost(state = ready)
        }
        rule.onNodeWithTag("plan_budget_card_ALL").assertIsDisplayed()
        rule.onNodeWithTag("plan_empty_goals").assertExists()
    }

    @Composable
    private fun PlanHost(
        state: PlanLoad,
        dark: Boolean = false,
        dynamic: Boolean = false,
        onRetry: () -> Unit = {},
        onAddBudget: () -> Unit = {},
        onAddGoal: () -> Unit = {},
        onCreateGoalAccount: (SavingGoal) -> Unit = {},
        onDepositGoal: (PlanSavingGoalItem) -> Unit = {},
        onAddBill: () -> Unit = {},
        onPayBill: (RecurringBill) -> Unit = {},
    ) {
        MyApplicationTheme(darkTheme = dark, dynamicColor = dynamic) {
            val snackbar = remember { SnackbarHostState() }
            PlanContent(
                language = "id",
                state = state,
                money = money,
                snackbar = snackbar,
                onRetry = onRetry,
                onAddBudget = onAddBudget,
                onEditBudget = {},
                onDeleteBudget = {},
                onAddGoal = onAddGoal,
                onEditGoal = {},
                onDeleteGoal = {},
                onCreateGoalAccount = onCreateGoalAccount,
                onDepositGoal = onDepositGoal,
                onWithdrawGoal = {},
                onAddBill = onAddBill,
                onEditBill = {},
                onDeleteBill = {},
                onPayBill = onPayBill,
            )
        }
    }
}
