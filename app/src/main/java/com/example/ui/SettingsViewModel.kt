package com.example.ui

import android.app.Application
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.repository.FinanceRepository
import com.example.domain.LedgerExports
import com.example.domain.MoneyFormat
import com.example.domain.PdfExportResult
import com.example.service.MyNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel Pengaturan v3 (berkas baru, terpisah dari FinanceViewModel).
 * Mengelola daftar aplikasi notifikasi yang dibaca, pemulihan notifikasi diabaikan (7 hari),
 * serta ekspor CSV dan PDF Buku Kas.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())
    private val prefs = application.getSharedPreferences("uangku_prefs", Context.MODE_PRIVATE)

    val dismissedEvents: StateFlow<List<PendingEvent>> = repository.dismissedPendingEvents
        .map { events ->
            val cutoff = System.currentTimeMillis() - SEVEN_DAYS_MS
            events.filter { it.postTime >= cutoff }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _mutedPackages = MutableStateFlow(MyNotificationListenerService.mutedPackages(prefs))
    val mutedPackages: StateFlow<Set<String>> = _mutedPackages.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.pruneExpiredDismissedEvents(System.currentTimeMillis() - SEVEN_DAYS_MS)
        }
    }

    fun setAppEnabled(packages: Collection<String>, enabled: Boolean) {
        MyNotificationListenerService.setPackagesEnabled(prefs, packages, enabled)
        _mutedPackages.value = MyNotificationListenerService.mutedPackages(prefs)
    }

    fun restoreDismissedEvent(event: PendingEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePendingEvent(event.copy(status = PendingStatus.OPEN))
        }
    }

    fun reDismissEvent(event: PendingEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePendingEvent(event.copy(status = PendingStatus.DISMISSED))
        }
    }

    fun canUseStrongBiometric(context: Context): Boolean {
        return runCatching {
            BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }

    suspend fun exportCsv(
        context: Context,
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        accounts: List<Account>,
        language: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
            val fileName = "Laporan_Uangku_$stamp.csv"
            val bytes = LedgerExports.buildCsvContent(transactions, transfers, accounts, language).toByteArray(Charsets.UTF_8)
            LedgerExports.saveBytesToDownloadFolder(context, fileName, bytes, "text/csv")
                ?: error(if (language == "en") "Could not write CSV file." else "Berkas CSV tidak bisa ditulis.")
        }
    }

    suspend fun exportPdf(
        context: Context,
        userName: String,
        accounts: List<Account>,
        balances: Map<Int, Double>,
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        budgets: List<Budget>,
        money: MoneyFormat,
        language: String,
    ): Result<PdfExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date(now))
            val fileName = "Laporan_Uangku_$stamp.pdf"
            val bytes = LedgerExports.buildPdfDocumentBytes(
                userName = userName,
                accounts = accounts,
                balances = balances,
                transactions = transactions,
                transfers = transfers,
                budgets = budgets,
                money = money,
                language = language,
                now = now,
            )
            val savedPath = LedgerExports.saveBytesToDownloadFolder(context, fileName, bytes, "application/pdf")
                ?: error(if (language == "en") "Could not write PDF file." else "Berkas PDF tidak bisa ditulis.")
            val shareUri = LedgerExports.writeShareableFile(context, fileName, bytes)
            val preview = LedgerExports.buildPdfSummaryText(
                userName = userName,
                accounts = accounts,
                balances = balances,
                transactions = transactions,
                transfers = transfers,
                budgets = budgets,
                money = money,
                language = language,
                now = now,
            )
            PdfExportResult(savedLocation = savedPath, previewText = preview, shareUri = shareUri)
        }
    }

    companion object {
        const val SEVEN_DAYS_MS = 7L * 24 * 60 * 60 * 1000L
    }
}
