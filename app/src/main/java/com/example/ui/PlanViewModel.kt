package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.model.TransferSource
import com.example.data.repository.FinanceRepository
import com.example.domain.AccountBalances
import com.example.service.PlanReminderNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class PlanBudgetItem(
    val budget: Budget,
    val spent: Double,
    val remaining: Double,
    val percent: Int,
    val exceeded: Boolean,
)

data class PlanSavingGoalItem(
    val goal: SavingGoal,
    val linkedAccount: Account?,
    val collectedAmount: Double,
    val percent: Int,
)

data class PlanRecurringBillItem(
    val bill: RecurringBill,
    val isPaidThisCycle: Boolean,
    val dueDay: Int?,
)

sealed interface PlanLoad {
    data object Loading : PlanLoad
    data class Ready(
        val budgets: List<PlanBudgetItem>,
        val savingGoals: List<PlanSavingGoalItem>,
        val recurringBills: List<PlanRecurringBillItem>,
        val activeAccounts: List<Account>,
        val accountBalances: Map<Int, Double>,
    ) : PlanLoad

    data class Failed(val cause: String) : PlanLoad
}

object PlanCalculations {

    fun buildBudgetItems(
        budgets: List<Budget>,
        transactions: List<Transaction>,
        now: Long = System.currentTimeMillis(),
    ): List<PlanBudgetItem> {
        val nowCal = Calendar.getInstance().apply { timeInMillis = now }
        val expenses = transactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }

        var monthlyTotal = 0.0
        var todayTotal = 0.0
        val byCategory = mutableMapOf<String, Double>()

        val txCal = Calendar.getInstance()
        for (tx in expenses) {
            txCal.timeInMillis = tx.timestamp
            val sameYear = txCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
            val sameMonth = sameYear && txCal.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH)
            if (sameMonth) {
                monthlyTotal += tx.amount
                byCategory[tx.category] = (byCategory[tx.category] ?: 0.0) + tx.amount
                if (txCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)) {
                    todayTotal += tx.amount
                }
            }
        }

        return budgets
            .sortedWith(
                compareBy<Budget>(
                    { when (it.category) { "ALL" -> 0; "DAILY" -> 1; else -> 2 } },
                    { it.category },
                )
            )
            .map { budget ->
                val spent = when (budget.category) {
                    "ALL" -> monthlyTotal
                    "DAILY" -> todayTotal
                    else -> byCategory[budget.category] ?: 0.0
                }
                val limit = budget.limitAmount.coerceAtLeast(0.0)
                val remaining = limit - spent
                val percent = if (limit > 0.0) Math.round((spent / limit) * 100.0).toInt() else 0
                PlanBudgetItem(
                    budget = budget,
                    spent = spent,
                    remaining = remaining,
                    percent = percent,
                    exceeded = limit > 0.0 && spent > limit,
                )
            }
    }

    fun isBillPaidInCycle(bill: RecurringBill, now: Long = System.currentTimeMillis()): Boolean {
        if (bill.lastClaimedTimestamp <= 0L) return false
        val paid = Calendar.getInstance().apply { timeInMillis = bill.lastClaimedTimestamp }
        val current = Calendar.getInstance().apply { timeInMillis = now }
        if (paid.get(Calendar.YEAR) != current.get(Calendar.YEAR)) return false
        return when {
            bill.billingCycle.contains("minggu", ignoreCase = true) ||
                bill.billingCycle.contains("week", ignoreCase = true) ->
                paid.get(Calendar.WEEK_OF_YEAR) == current.get(Calendar.WEEK_OF_YEAR)
            bill.billingCycle.contains("tahun", ignoreCase = true) ||
                bill.billingCycle.contains("year", ignoreCase = true) -> true
            else -> paid.get(Calendar.MONTH) == current.get(Calendar.MONTH)
        }
    }

    fun extractDueDay(dueDate: String): Int? =
        Regex("""\b([1-9]|[12][0-9]|3[01])\b""")
            .find(dueDate)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull()
}

/**
 * ViewModel Rencana v3 (anggaran, target menabung berbasis rekening & transfer, tagihan rutin).
 * Dipisahkan dari FinanceViewModel sesuai aturan proyek.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val prefs = application.getSharedPreferences("uangku_prefs", Context.MODE_PRIVATE)
    private val retry = MutableStateFlow(0)
    private val goalLinksTick = MutableStateFlow(0)

    val state: StateFlow<PlanLoad> = retry
        .flatMapLatest {
            combine(
                repository.allBudgets,
                repository.allSavingGoals,
                repository.allRecurringBills,
                combine(repository.allAccounts, repository.allTransactions, repository.allTransfers) { acc, tx, tf ->
                    Triple(acc, tx, tf)
                },
                goalLinksTick,
            ) { budgets, goals, bills, data, _ ->
                val (accounts, transactions, transfers) = data
                val now = System.currentTimeMillis()
                val balances = AccountBalances.compute(accounts, transactions, transfers)
                val activeAccounts = accounts.filter { !it.isArchived }
                val accountsById = accounts.associateBy { it.id }

                val budgetItems = PlanCalculations.buildBudgetItems(budgets, transactions, now)
                val goalItems = goals.map { goal ->
                    val linkedId = linkedAccountIdFor(goal.id)
                    val linkedAccount = linkedId?.let { accountsById[it] }
                    val collected = if (linkedAccount != null) {
                        (balances[linkedAccount.id] ?: linkedAccount.initialBalance).coerceAtLeast(0.0)
                    } else {
                        goal.currentAmount.coerceAtLeast(0.0)
                    }
                    val percent = if (goal.targetAmount > 0.0) {
                        ((collected / goal.targetAmount) * 100.0).toInt().coerceIn(0, 999)
                    } else {
                        0
                    }
                    PlanSavingGoalItem(
                        goal = goal,
                        linkedAccount = linkedAccount,
                        collectedAmount = collected,
                        percent = percent,
                    )
                }
                val billItems = bills
                    .map { bill ->
                        PlanRecurringBillItem(
                            bill = bill,
                            isPaidThisCycle = PlanCalculations.isBillPaidInCycle(bill, now),
                            dueDay = PlanCalculations.extractDueDay(bill.dueDate),
                        )
                    }
                    .sortedBy { it.dueDay ?: 99 }

                PlanLoad.Ready(
                    budgets = budgetItems,
                    savingGoals = goalItems,
                    recurringBills = billItems,
                    activeAccounts = activeAccounts,
                    accountBalances = balances,
                ) as PlanLoad
            }
                .flowOn(Dispatchers.Default)
                .onStart { emit(PlanLoad.Loading) }
                .catch { emit(PlanLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanLoad.Loading)

    fun retryLoad() {
        retry.value += 1
    }

    fun linkedAccountIdFor(goalId: Int): Int? {
        val raw = prefs.getInt(goalAccountKey(goalId), -1)
        return raw.takeIf { it > 0 }
    }

    private fun setLinkedAccountId(goalId: Int, accountId: Int?) {
        val editor = prefs.edit()
        if (accountId != null && accountId > 0) {
            editor.putInt(goalAccountKey(goalId), accountId)
        } else {
            editor.remove(goalAccountKey(goalId))
        }
        editor.apply()
        goalLinksTick.value += 1
    }

    // --- Anggaran ---
    fun saveBudget(category: String, limitAmount: Double, alertThresholdPercent: Int = 80) {
        if (limitAmount <= 0.0 || !limitAmount.isFinite()) return
        viewModelScope.launch {
            repository.insertBudget(
                Budget(
                    category = category,
                    limitAmount = limitAmount,
                    alertThresholdPercent = alertThresholdPercent.coerceIn(10, 100),
                )
            )
        }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch { repository.deleteBudget(budget) }
    }

    fun restoreBudget(budget: Budget) {
        viewModelScope.launch { repository.insertBudget(budget) }
    }

    fun goalTargetMillisFor(goalId: Int): Long? =
        prefs.getLong(PlanReminderNotifier.goalTargetMillisKey(goalId), -1L).takeIf { it > 0L }

    fun isGoalReminderEnabled(goalId: Int): Boolean =
        prefs.getBoolean(PlanReminderNotifier.goalReminderEnabledKey(goalId), false)

    fun isBillReminderEnabled(billId: Int): Boolean =
        prefs.getBoolean(PlanReminderNotifier.billReminderEnabledKey(billId), true)

    private fun saveGoalReminderPrefs(goalId: Int, targetDateMillis: Long?, reminderEnabled: Boolean) {
        prefs.edit().apply {
            if (targetDateMillis != null && targetDateMillis > 0L) {
                putLong(PlanReminderNotifier.goalTargetMillisKey(goalId), targetDateMillis)
                putBoolean(PlanReminderNotifier.goalReminderEnabledKey(goalId), reminderEnabled)
            } else {
                remove(PlanReminderNotifier.goalTargetMillisKey(goalId))
                putBoolean(PlanReminderNotifier.goalReminderEnabledKey(goalId), false)
            }
        }.apply()
    }

    private fun saveBillReminderPref(billId: Int, reminderEnabled: Boolean) {
        prefs.edit().putBoolean(PlanReminderNotifier.billReminderEnabledKey(billId), reminderEnabled).apply()
    }

    // --- Target menabung ---
    fun createSavingGoal(
        title: String,
        targetAmount: Double,
        targetDate: String,
        category: String,
        existingAccountId: Int? = null,
        targetDateMillis: Long? = null,
        reminderEnabled: Boolean = false,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty() || targetAmount <= 0.0 || !targetAmount.isFinite()) return
        viewModelScope.launch {
            val goalId = repository.insertSavingGoalReturningId(
                SavingGoal(
                    title = trimmedTitle,
                    targetAmount = targetAmount,
                    currentAmount = 0.0,
                    targetDate = targetDate.trim(),
                    category = category,
                )
            ).toInt()
            val accountId = existingAccountId ?: repository.insertAccount(
                Account(
                    name = trimmedTitle,
                    type = AccountType.BANK,
                    initialBalance = 0.0,
                )
            ).toInt()
            setLinkedAccountId(goalId, accountId)
            saveGoalReminderPrefs(goalId, targetDateMillis, reminderEnabled)
            if (reminderEnabled && targetDateMillis != null) {
                PlanReminderNotifier.checkAndNotifyAll(getApplication())
            }
        }
    }

    fun createSavingsAccountForLegacyGoal(goal: SavingGoal) {
        viewModelScope.launch {
            val existingLink = linkedAccountIdFor(goal.id)
            if (existingLink != null) return@launch
            val accountId = repository.insertAccount(
                Account(
                    name = goal.title.trim().ifEmpty { "Tabungan #${goal.id}" },
                    type = AccountType.BANK,
                    initialBalance = goal.currentAmount.coerceAtLeast(0.0),
                )
            ).toInt()
            setLinkedAccountId(goal.id, accountId)
        }
    }

    fun updateSavingGoal(
        goal: SavingGoal,
        targetDateMillis: Long? = null,
        reminderEnabled: Boolean = isGoalReminderEnabled(goal.id),
    ) {
        if (goal.title.trim().isEmpty() || goal.targetAmount <= 0.0 || !goal.targetAmount.isFinite()) return
        viewModelScope.launch {
            repository.updateSavingGoal(goal.copy(title = goal.title.trim()))
            saveGoalReminderPrefs(goal.id, targetDateMillis, reminderEnabled)
            if (reminderEnabled && targetDateMillis != null) {
                PlanReminderNotifier.checkAndNotifyAll(getApplication())
            }
        }
    }

    fun deleteSavingGoal(goal: SavingGoal) {
        viewModelScope.launch { repository.deleteSavingGoal(goal) }
    }

    fun restoreSavingGoal(goal: SavingGoal, linkedAccountId: Int?) {
        viewModelScope.launch {
            repository.insertSavingGoal(goal)
            if (linkedAccountId != null) {
                setLinkedAccountId(goal.id, linkedAccountId)
            }
        }
    }

    fun transferForSavingGoal(
        goal: SavingGoal,
        goalAccountId: Int,
        counterpartAccountId: Int,
        amount: Double,
        isDeposit: Boolean,
        onRecorded: (Transfer) -> Unit,
    ) {
        if (amount <= 0.0 || !amount.isFinite()) return
        if (goalAccountId == counterpartAccountId) return
        viewModelScope.launch {
            val fromId = if (isDeposit) counterpartAccountId else goalAccountId
            val toId = if (isDeposit) goalAccountId else counterpartAccountId
            val draft = Transfer(
                fromAccountId = fromId,
                toAccountId = toId,
                amount = amount,
                fee = 0.0,
                timestamp = System.currentTimeMillis(),
                note = if (isDeposit) "Setor: ${goal.title}" else "Tarik: ${goal.title}",
                source = TransferSource.MANUAL,
            )
            val newId = repository.insertTransferReturningId(draft).toInt()
            val nextAmount = if (isDeposit) {
                goal.currentAmount + amount
            } else {
                (goal.currentAmount - amount).coerceAtLeast(0.0)
            }
            repository.updateSavingGoal(goal.copy(currentAmount = nextAmount))
            onRecorded(draft.copy(id = newId))
        }
    }

    fun undoGoalTransfer(transfer: Transfer, previousGoal: SavingGoal) {
        viewModelScope.launch {
            repository.deleteTransfer(transfer)
            repository.updateSavingGoal(previousGoal)
        }
    }

    // --- Tagihan rutin ---
    fun addRecurringBill(
        title: String,
        amount: Double,
        category: String,
        billingCycle: String,
        dueDate: String,
        reminderEnabled: Boolean = true,
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || amount <= 0.0 || !amount.isFinite()) return
        viewModelScope.launch {
            val id = repository.insertRecurringBillReturningId(
                RecurringBill(
                    title = trimmed,
                    amount = amount,
                    category = category,
                    billingCycle = billingCycle,
                    dueDate = dueDate.trim(),
                    lastClaimedTimestamp = 0L,
                )
            ).toInt()
            saveBillReminderPref(id, reminderEnabled)
            if (reminderEnabled) {
                PlanReminderNotifier.checkAndNotifyAll(getApplication())
            }
        }
    }

    fun updateRecurringBill(
        bill: RecurringBill,
        reminderEnabled: Boolean = isBillReminderEnabled(bill.id),
    ) {
        if (bill.title.trim().isEmpty() || bill.amount <= 0.0 || !bill.amount.isFinite()) return
        viewModelScope.launch {
            repository.updateRecurringBill(bill.copy(title = bill.title.trim()))
            saveBillReminderPref(bill.id, reminderEnabled)
            if (reminderEnabled) {
                PlanReminderNotifier.checkAndNotifyAll(getApplication())
            }
        }
    }

    fun deleteRecurringBill(bill: RecurringBill) {
        viewModelScope.launch { repository.deleteRecurringBill(bill) }
    }

    fun restoreRecurringBill(bill: RecurringBill) {
        viewModelScope.launch { repository.insertRecurringBill(bill) }
    }

    fun markBillPaid(
        bill: RecurringBill,
        accountId: Int,
        onPaid: (Transaction, Long) -> Unit,
    ) {
        viewModelScope.launch {
            val previousClaimed = bill.lastClaimedTimestamp
            val now = System.currentTimeMillis()
            val txDraft = Transaction(
                title = bill.title,
                amount = bill.amount,
                type = "EXPENSE",
                category = bill.category,
                timestamp = now,
                accountId = accountId,
            )
            val txId = repository.insertTransactionReturningId(txDraft).toInt()
            repository.updateRecurringBill(bill.copy(lastClaimedTimestamp = now))
            onPaid(txDraft.copy(id = txId), previousClaimed)
        }
    }

    fun undoBillPayment(bill: RecurringBill, previousClaimedTimestamp: Long, transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            repository.updateRecurringBill(bill.copy(lastClaimedTimestamp = previousClaimedTimestamp))
        }
    }

    companion object {
        private fun goalAccountKey(goalId: Int) = "saving_goal_account_$goalId"
    }
}
