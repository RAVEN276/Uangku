package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.repository.FinanceRepository
import com.example.domain.AccountBalances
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

/** Keadaan pemuatan Dompet: pembacaan rekening dan saldo bisa belum selesai atau gagal. */
sealed interface WalletLoad {
    data object Loading : WalletLoad
    data class Ready(
        val accounts: List<Account>,
        val balances: Map<Int, Double>,
        val total: Double,
    ) : WalletLoad

    data class Failed(val cause: String) : WalletLoad
}

/**
 * ViewModel pemuatan Dompet. Terpisah dari FinanceViewModel sesuai aturan proyek.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val retry = MutableStateFlow(0)

    val state: StateFlow<WalletLoad> = retry
        .flatMapLatest {
            combine(
                repository.allAccounts,
                repository.allTransactions,
                repository.allTransfers,
            ) { accounts, transactions, transfers ->
                val balances = AccountBalances.compute(accounts, transactions, transfers)
                val total = AccountBalances.total(accounts, balances)
                WalletLoad.Ready(
                    accounts = accounts,
                    balances = balances,
                    total = total,
                ) as WalletLoad
            }
                .flowOn(Dispatchers.Default)
                .onStart { emit(WalletLoad.Loading) }
                .catch { emit(WalletLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletLoad.Loading)

    fun retryLoad() {
        retry.value += 1
    }
}
