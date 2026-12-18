package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.repository.FinanceRepository
import com.example.domain.LedgerEntries
import com.example.domain.LedgerEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Keadaan pemuatan Buku: pembacaan database bisa belum selesai atau gagal. */
sealed interface BookLoad {
    data object Loading : BookLoad
    data class Ready(val entries: List<LedgerEntry>, val accounts: List<Account>) : BookLoad
    data class Failed(val cause: String) : BookLoad
}

/**
 * ViewModel Buku. Sengaja terpisah dari FinanceViewModel (aturan proyek: kode baru masuk berkas baru).
 * Memakai database yang sama, jadi perubahan di sini ikut terlihat di Beranda dan Dompet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BookViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val retry = MutableStateFlow(0)

    val state: StateFlow<BookLoad> = retry
        .flatMapLatest {
            combine(repository.allTransactions, repository.allTransfers, repository.allAccounts) { tx, tf, acc ->
                BookLoad.Ready(LedgerEntries.build(tx, tf, acc), acc) as BookLoad
            }
                .flowOn(Dispatchers.Default)
                .onStart { emit(BookLoad.Loading) }
                .catch { emit(BookLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookLoad.Loading)

    /** Transaksi dan transfer asli, untuk mengubah dan memulihkan tanpa kehilangan waktunya. */
    val transactions: StateFlow<Map<Int, Transaction>> = repository.allTransactions
        .map { list -> list.associateBy { it.id } }
        .flowOn(Dispatchers.Default)
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val transfers: StateFlow<Map<Int, Transfer>> = repository.allTransfers
        .map { list -> list.associateBy { it.id } }
        .flowOn(Dispatchers.Default)
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun retryLoad() { retry.value += 1 }

    // Insert memakai REPLACE dengan id yang sama, jadi satu fungsi melayani ubah dan pulihkan.
    fun saveTransaction(transaction: Transaction) {
        if (transaction.amount <= 0.0 || transaction.amount.isNaN() || transaction.amount.isInfinite()) return
        viewModelScope.launch { repository.insertTransaction(transaction) }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { repository.deleteTransaction(transaction) }
    }

    fun saveTransfer(transfer: Transfer) {
        if (transfer.fromAccountId == transfer.toAccountId) return
        if (transfer.amount <= 0.0 || transfer.amount.isNaN() || transfer.amount.isInfinite()) return
        if (transfer.fee < 0.0 || transfer.fee.isNaN() || transfer.fee.isInfinite()) return
        viewModelScope.launch { repository.insertTransfer(transfer) }
    }

    fun deleteTransfer(transfer: Transfer) {
        viewModelScope.launch { repository.deleteTransfer(transfer) }
    }
}
