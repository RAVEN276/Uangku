package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.repository.FinanceRepository
import com.example.domain.AccountBalances
import com.example.domain.BudgetWarning
import com.example.domain.LedgerEntries
import com.example.domain.LedgerEntry
import com.example.domain.ReportAnalytics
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

/** Keadaan pemuatan Beranda: pembacaan database lokal bisa belum selesai atau gagal. */
sealed interface HomeLoad {
    data object Loading : HomeLoad
    data class Ready(
        val accounts: List<Account>,
        val balances: Map<Int, Double>,
        val total: Double,
        val entries: List<LedgerEntry>,
        val budgetWarning: BudgetWarning?,
    ) : HomeLoad

    data class Failed(val cause: String) : HomeLoad
}

/**
 * ViewModel pemuatan Beranda. Terpisah dari FinanceViewModel sesuai aturan proyek.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val retry = MutableStateFlow(0)

    val state: StateFlow<HomeLoad> = retry
        .flatMapLatest {
            combine(
                repository.allAccounts,
                repository.allTransactions,
                repository.allTransfers,
                repository.allBudgets,
            ) { accounts, transactions, transfers, budgets ->
                val balances = AccountBalances.compute(accounts, transactions, transfers)
                val total = AccountBalances.total(accounts, balances)
                val entries = LedgerEntries.build(transactions, transfers, accounts)
                val warning = ReportAnalytics.computeBudgetWarning(transactions, budgets, System.currentTimeMillis())
                HomeLoad.Ready(
                    accounts = accounts,
                    balances = balances,
                    total = total,
                    entries = entries,
                    budgetWarning = warning,
                ) as HomeLoad
            }
                .flowOn(Dispatchers.Default)
                .onStart { emit(HomeLoad.Loading) }
                .catch { emit(HomeLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeLoad.Loading)

    fun retryLoad() {
        retry.value += 1
    }
}
