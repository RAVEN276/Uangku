package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.repository.FinanceRepository
import com.example.domain.AccountBalances
import com.example.domain.PlanRules
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PlanLoad {
    data object Loading : PlanLoad
    data class Ready(
        val budgets: List<Budget>,
        val goals: List<SavingGoal>,
        val bills: List<RecurringBill>,
        val transactions: List<Transaction>,
        val accounts: List<Account>,
        val balances: Map<Int, Double>,
    ) : PlanLoad
    data class Failed(val cause: String) : PlanLoad
}

/** Cukup data untuk membatalkan satu pembayaran tagihan. */
data class BillPayment(val billBefore: RecurringBill, val transaction: Transaction)

/**
 * ViewModel Rencana. Terpisah dari FinanceViewModel (aturan proyek). Setor dan tarik tabungan
 * adalah transfer, jadi tidak pernah muncul sebagai pemasukan atau pengeluaran.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModel(
    application: Application,
    private val database: AppDatabase,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, AppDatabase.getDatabase(application))

    private val repository = FinanceRepository(database.financeDao())
    private val retry = MutableStateFlow(0)

    val state: StateFlow<PlanLoad> = retry
        .flatMapLatest {
            val plans = combine(repository.allBudgets, repository.allSavingGoals, repository.allRecurringBills, ::Triple)
            val ledger = combine(repository.allTransactions, repository.allTransfers, repository.allAccounts, ::Triple)
            combine(plans, ledger) { (budgets, goals, bills), (tx, transfers, accounts) ->
                PlanLoad.Ready(budgets, goals, bills, tx, accounts, AccountBalances.compute(accounts, tx, transfers)) as PlanLoad
            }
                .onStart { emit(PlanLoad.Loading) }
                .catch { emit(PlanLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanLoad.Loading)

    fun retryLoad() { retry.value += 1 }

    private fun valid(amount: Double) = amount > 0.0 && !amount.isNaN() && !amount.isInfinite()

    // --- Anggaran ---
    fun saveBudget(budget: Budget) {
        if (!valid(budget.limitAmount)) return
        viewModelScope.launch { repository.insertBudget(budget) }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch { repository.deleteBudget(budget) }
    }

    // --- Target menabung ---
    /** Target baru selalu mendapat rekening sendiri; keduanya dibuat dalam satu transaksi database. */
    fun createGoal(title: String, target: Double, targetDate: String, alreadySaved: Double) {
        if (title.isBlank() || !valid(target)) return
        viewModelScope.launch {
            database.withTransaction {
                val accountId = newSavingsAccount(title.trim(), alreadySaved)
                repository.insertSavingGoal(
                    SavingGoal(
                        title = title.trim(), targetAmount = target, currentAmount = 0.0,
                        targetDate = targetDate.trim(), category = "Lainnya", accountId = accountId,
                    )
                )
            }
        }
    }

    /** Membuatkan rekening untuk target dari versi lama. Saldo awal dipilih pengguna. */
    fun attachAccount(goal: SavingGoal, openingBalance: Double) {
        if (goal.accountId != null) return
        viewModelScope.launch {
            database.withTransaction {
                val accountId = newSavingsAccount(goal.title, openingBalance)
                repository.insertSavingGoal(goal.copy(accountId = accountId, currentAmount = 0.0))
            }
        }
    }

    private suspend fun newSavingsAccount(name: String, openingBalance: Double): Int =
        database.financeDao().insertAccount(
            Account(
                name = name,
                type = AccountType.SAVINGS,
                initialBalance = openingBalance.takeIf { valid(it) } ?: 0.0,
            )
        ).toInt()

    fun deposit(goal: SavingGoal, fromAccountId: Int, amount: Double, note: String) =
        move(fromAccountId, goal.accountId, amount, note)

    fun withdraw(goal: SavingGoal, toAccountId: Int, amount: Double, note: String) =
        move(goal.accountId, toAccountId, amount, note)

    private fun move(from: Int?, to: Int?, amount: Double, note: String) {
        if (from == null || to == null || from == to || !valid(amount)) return
        viewModelScope.launch {
            repository.insertTransfer(Transfer(fromAccountId = from, toAccountId = to, amount = amount, note = note))
        }
    }

    /** Mengubah nama, jumlah, atau tenggat; nama rekening target ikut diperbarui. */
    fun updateGoal(goal: SavingGoal) {
        if (goal.title.isBlank() || !valid(goal.targetAmount)) return
        viewModelScope.launch {
            database.withTransaction {
                repository.insertSavingGoal(goal)
                val account = repository.allAccounts.first().firstOrNull { it.id == goal.accountId }
                if (account != null) database.financeDao().insertAccount(account.copy(name = goal.title))
            }
        }
    }

    /** Menghapus target. Rekening kosong diarsipkan; rekening yang masih berisi uang dibiarkan. */
    fun deleteGoal(goal: SavingGoal) {
        viewModelScope.launch {
            database.withTransaction {
                repository.deleteSavingGoal(goal)
                setArchivedIfEmpty(goal.accountId, archived = true)
            }
        }
    }

    fun restoreGoal(goal: SavingGoal) {
        viewModelScope.launch {
            database.withTransaction {
                repository.insertSavingGoal(goal)
                setArchivedIfEmpty(goal.accountId, archived = false)
            }
        }
    }

    private suspend fun setArchivedIfEmpty(accountId: Int?, archived: Boolean) {
        if (accountId == null) return
        val accounts = repository.allAccounts.first()
        val account = accounts.firstOrNull { it.id == accountId } ?: return
        val balance = AccountBalances.compute(
            accounts, repository.allTransactions.first(), repository.allTransfers.first()
        )[accountId] ?: 0.0
        if (balance == 0.0) database.financeDao().insertAccount(account.copy(isArchived = archived))
    }

    // --- Tagihan rutin ---
    fun saveBill(bill: RecurringBill) {
        if (bill.title.isBlank() || !valid(bill.amount)) return
        viewModelScope.launch { repository.insertRecurringBill(bill) }
    }

    fun deleteBill(bill: RecurringBill) {
        viewModelScope.launch { repository.deleteRecurringBill(bill) }
    }

    /** Menandai tagihan dibayar dan mencatat pengeluarannya. [onPaid] menerima data untuk membatalkan. */
    fun payBill(bill: RecurringBill, accountId: Int, title: String, onPaid: (BillPayment) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            // Ketukan kedua sebelum layar sempat berubah tidak boleh mencatat dua pengeluaran.
            val payment = database.withTransaction {
                val stored = repository.allRecurringBills.first().firstOrNull { it.id == bill.id }
                    ?: return@withTransaction null
                if (PlanRules.billStatus(stored, now).paid) return@withTransaction null
                repository.insertRecurringBill(stored.copy(lastClaimedTimestamp = now))
                val tx = Transaction(
                    title = title, amount = stored.amount, type = "EXPENSE",
                    category = stored.category, timestamp = now, accountId = accountId,
                )
                val id = database.financeDao().insertTransactionReturningId(tx)
                BillPayment(stored, tx.copy(id = id.toInt()))
            }
            payment?.let(onPaid)
        }
    }

    fun undoPayment(payment: BillPayment) {
        viewModelScope.launch {
            database.withTransaction {
                repository.insertRecurringBill(payment.billBefore)
                repository.deleteTransaction(payment.transaction)
            }
        }
    }
}
