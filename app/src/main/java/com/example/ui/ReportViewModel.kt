package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** Keadaan pemuatan layar Laporan. */
sealed interface ReportDataLoad {
    data object Loading : ReportDataLoad
    data class Ready(
        val transactions: List<Transaction>,
        val accounts: List<Account>,
    ) : ReportDataLoad
    data class Failed(val cause: String) : ReportDataLoad
}

/**
 * ViewModel layar Laporan, terpisah dari FinanceViewModel (aturan proyek: berkas baru).
 * Hanya membaca Transaction (bukan Transfer) agar perhitungan pemasukan, pengeluaran,
 * porsi kategori, dan perkiraan 7 hari tetap bersih dari pemindahan antar-rekening.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val retry = MutableStateFlow(0)

    val state: StateFlow<ReportDataLoad> = retry
        .flatMapLatest {
            combine(repository.allTransactions, repository.allAccounts) { txs, accs ->
                ReportDataLoad.Ready(transactions = txs, accounts = accs) as ReportDataLoad
            }
                .onStart { emit(ReportDataLoad.Loading) }
                .catch { emit(ReportDataLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportDataLoad.Loading)

    fun retryLoad() {
        retry.value += 1
    }
}
