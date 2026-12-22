package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.model.TransferSource
import com.example.data.repository.FinanceRepository
import com.example.domain.NotificationDecisionEngine
import com.example.service.MyNotificationListenerService
import com.example.service.TransactionNotifier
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
import kotlinx.coroutines.withContext
import java.util.Locale

/** Keadaan pemuatan antrean Perlu dicek: pembacaan database lokal bisa belum selesai atau gagal. */
sealed interface ReviewLoad {
    data object Loading : ReviewLoad
    data class Ready(
        val accounts: List<Account>,
        val unconfirmedAccounts: List<Account>,
        val openEvents: List<PendingEvent>,
    ) : ReviewLoad

    data class Failed(val cause: String) : ReviewLoad
}

/**
 * ViewModel antrean Perlu dicek (Tahap 5).
 * Dipisahkan dari FinanceViewModel agar berkas lama tidak membengkak.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReviewViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val prefs = application.getSharedPreferences("uangku_prefs", Context.MODE_PRIVATE)
    private val retry = MutableStateFlow(0)

    val state: StateFlow<ReviewLoad> = retry
        .flatMapLatest {
            combine(repository.allAccounts, repository.openPendingEvents) { accounts, events ->
                ReviewLoad.Ready(
                    accounts = accounts,
                    unconfirmedAccounts = accounts.filter { !it.isArchived && !it.isConfirmed },
                    openEvents = events,
                ) as ReviewLoad
            }
                .flowOn(Dispatchers.Default)
                .onStart { emit(ReviewLoad.Loading) }
                .catch { emit(ReviewLoad.Failed(it.message ?: it::class.java.simpleName)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReviewLoad.Loading)

    fun retryLoad() {
        retry.value += 1
    }

    val allAccounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val openEvents: StateFlow<List<PendingEvent>> = repository.openPendingEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unconfirmedAccounts: StateFlow<List<Account>> = allAccounts
        .map { list -> list.filter { !it.isArchived && !it.isConfirmed } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reviewCount: StateFlow<Int> = combine(openEvents, unconfirmedAccounts) { events, accs ->
        events.size + accs.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun resolveSourceName(packageName: String): String {
        return MyNotificationListenerService.OFFICIAL_FINANCIAL_PACKAGES[
            packageName.trim().lowercase(Locale.ROOT)
        ] ?: packageName.substringAfterLast('.').ifBlank { "Bank" }
    }

    fun resolveAccountId(event: PendingEvent, accounts: List<Account>): Int {
        val source = resolveSourceName(event.packageName)
        val key = NotificationDecisionEngine.providerKeyFor(source)
        return accounts.firstOrNull { acc ->
            !acc.isArchived && (
                acc.providerKey?.equals(key, ignoreCase = true) == true ||
                    acc.name.equals(source, ignoreCase = true)
                )
        }?.id ?: accounts.firstOrNull { !it.isArchived }?.id ?: DEFAULT_ACCOUNT_ID
    }

    fun confirmAsTransaction(
        event: PendingEvent,
        accountId: Int,
        type: String,
        amount: Double,
        title: String,
        category: String,
        timestamp: Long = event.postTime,
        onSaved: (Transaction) -> Unit = {},
    ) {
        if (amount <= 0.0 || (type != "INCOME" && type != "EXPENSE")) return
        val sourceName = resolveSourceName(event.packageName)
        viewModelScope.launch(Dispatchers.IO) {
            val tx = Transaction(
                title = title.trim().ifBlank { sourceName },
                amount = amount,
                type = type,
                category = category.ifBlank { "Lainnya" },
                timestamp = timestamp,
                bankSource = sourceName,
                accountId = accountId,
            )
            val id = repository.insertTransactionReturningId(tx).toInt()
            repository.updatePendingEvent(event.copy(status = PendingStatus.CONFIRMED))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
            withContext(Dispatchers.Main) { onSaved(tx.copy(id = id)) }
        }
    }

    fun undoConfirmTransaction(event: PendingEvent, insertedTx: Transaction) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransaction(insertedTx)
            repository.updatePendingEvent(event.copy(status = PendingStatus.OPEN))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
        }
    }

    fun confirmAsTransfer(
        event: PendingEvent,
        fromAccountId: Int,
        toAccountId: Int,
        amount: Double,
        fee: Double,
        note: String,
        onSaved: (Transfer) -> Unit = {},
    ) {
        if (amount <= 0.0 || fromAccountId == toAccountId) return
        viewModelScope.launch(Dispatchers.IO) {
            val transfer = Transfer(
                fromAccountId = fromAccountId,
                toAccountId = toAccountId,
                amount = amount,
                fee = fee.coerceAtLeast(0.0),
                timestamp = event.postTime,
                note = note.trim(),
                source = TransferSource.NOTIFICATION,
            )
            val id = repository.insertTransferReturningId(transfer).toInt()
            repository.updatePendingEvent(event.copy(status = PendingStatus.CONFIRMED))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
            withContext(Dispatchers.Main) { onSaved(transfer.copy(id = id)) }
        }
    }

    fun undoConfirmTransfer(event: PendingEvent, insertedTransfer: Transfer) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransfer(insertedTransfer)
            repository.updatePendingEvent(event.copy(status = PendingStatus.OPEN))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
        }
    }

    fun dismissEvent(event: PendingEvent, onDone: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePendingEvent(event.copy(status = PendingStatus.DISMISSED))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun restoreEvent(event: PendingEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePendingEvent(event.copy(status = PendingStatus.OPEN))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
        }
    }

    fun confirmAccount(account: Account, openingBalance: Double = account.initialBalance) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAccount(account.copy(isConfirmed = true, initialBalance = openingBalance))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
        }
    }

    fun ignoreUnconfirmedAccount(account: Account) {
        val packages = MyNotificationListenerService.OFFICIAL_FINANCIAL_PACKAGES
            .filterValues { name ->
                name.equals(account.name, ignoreCase = true) ||
                    NotificationDecisionEngine.providerKeyFor(name).equals(account.providerKey, ignoreCase = true)
            }
            .keys
        if (packages.isNotEmpty()) {
            MyNotificationListenerService.setPackagesEnabled(prefs, packages, false)
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAccount(account.copy(isArchived = true))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
        }
    }

    fun restoreIgnoredAccount(account: Account) {
        val packages = MyNotificationListenerService.OFFICIAL_FINANCIAL_PACKAGES
            .filterValues { name ->
                name.equals(account.name, ignoreCase = true) ||
                    NotificationDecisionEngine.providerKeyFor(name).equals(account.providerKey, ignoreCase = true)
            }
            .keys
        if (packages.isNotEmpty()) {
            MyNotificationListenerService.setPackagesEnabled(prefs, packages, true)
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAccount(account.copy(isArchived = false))
            TransactionNotifier.syncReviewNotificationFromDb(getApplication(), hasNewItem = false, repository = repository)
        }
    }
}
