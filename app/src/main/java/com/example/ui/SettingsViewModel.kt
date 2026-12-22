package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.repository.FinanceRepository
import com.example.domain.BackupSettings
import com.example.domain.FullBackupCodec
import com.example.domain.FullBackupData
import com.example.domain.FullBackupRestoreSummary
import com.example.domain.LedgerExports
import com.example.domain.MoneyFormat
import com.example.domain.PdfExportResult
import com.example.service.MyNotificationListenerService
import com.example.service.PlanReminderNotifier
import com.example.service.TransactionNotifier
import com.example.ui.util.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel Pengaturan v3 (berkas baru, terpisah dari FinanceViewModel).
 * Mengelola daftar aplikasi notifikasi yang dibaca, pemulihan notifikasi diabaikan (7 hari),
 * serta ekspor CSV dan PDF Buku Kas.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = FinanceRepository(database.financeDao())
    private val prefs = application.getSharedPreferences("uangku_prefs", Context.MODE_PRIVATE)

    val dismissedEvents: StateFlow<List<PendingEvent>> = repository.dismissedPendingEvents
        .map { events ->
            val cutoff = System.currentTimeMillis() - SEVEN_DAYS_MS
            events.filter { it.postTime >= cutoff }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _mutedPackages = MutableStateFlow(MyNotificationListenerService.mutedPackages(prefs))
    val mutedPackages: StateFlow<Set<String>> = _mutedPackages.asStateFlow()

    private val _autoRecordNotificationEnabled = MutableStateFlow(TransactionNotifier.isAutoRecordEnabled(prefs))
    val autoRecordNotificationEnabled: StateFlow<Boolean> = _autoRecordNotificationEnabled.asStateFlow()

    private val _reviewNotificationEnabled = MutableStateFlow(TransactionNotifier.isReviewEnabled(prefs))
    val reviewNotificationEnabled: StateFlow<Boolean> = _reviewNotificationEnabled.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.pruneExpiredDismissedEvents(System.currentTimeMillis() - SEVEN_DAYS_MS)
        }
    }

    fun setAppEnabled(packages: Collection<String>, enabled: Boolean) {
        MyNotificationListenerService.setPackagesEnabled(prefs, packages, enabled)
        _mutedPackages.value = MyNotificationListenerService.mutedPackages(prefs)
    }

    fun setAutoRecordNotificationEnabled(enabled: Boolean) {
        TransactionNotifier.setAutoRecordEnabled(prefs, enabled)
        _autoRecordNotificationEnabled.value = enabled
    }

    fun setReviewNotificationEnabled(enabled: Boolean) {
        TransactionNotifier.setReviewEnabled(prefs, enabled)
        _reviewNotificationEnabled.value = enabled
        viewModelScope.launch(Dispatchers.IO) {
            TransactionNotifier.syncReviewNotificationFromDb(
                context = getApplication(),
                hasNewItem = false,
                repository = repository,
            )
        }
    }

    fun restoreDismissedEvent(event: PendingEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePendingEvent(event.copy(status = PendingStatus.OPEN))
            TransactionNotifier.syncReviewNotificationFromDb(
                context = getApplication(),
                hasNewItem = false,
                repository = repository,
            )
        }
    }

    fun reDismissEvent(event: PendingEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePendingEvent(event.copy(status = PendingStatus.DISMISSED))
            TransactionNotifier.syncReviewNotificationFromDb(
                context = getApplication(),
                hasNewItem = false,
                repository = repository,
            )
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

    /** Ekspor cadangan JSON v3 lengkap (seluruh tabel database dan pengaturan aplikasi, tanpa kredensial PIN). */
    fun exportFullBackupJson(context: Context, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                try {
                    val accounts = repository.getAccounts()
                    val transfers = repository.allTransfers.first()
                    val transactions = repository.allTransactions.first()
                    val budgets = repository.allBudgets.first()
                    val goals = repository.allSavingGoals.first()
                    val bills = repository.allRecurringBills.first()
                    val pendingOpen = repository.openPendingEvents.first()
                    val pendingDismissed = repository.dismissedPendingEvents.first()
                    val pendingAll = (pendingOpen + pendingDismissed).distinctBy { it.id }

                    val settings = readBackupSettings(
                        goalIds = goals.map { it.id },
                        billIds = bills.map { it.id },
                    )
                    val payload = FullBackupCodec.encode(
                        FullBackupData(
                            accounts = accounts,
                            transfers = transfers,
                            transactions = transactions,
                            budgets = budgets,
                            goals = goals,
                            bills = bills,
                            pendingEvents = pendingAll,
                            settings = settings,
                        )
                    )
                    val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
                    LedgerExports.saveBytesToDownloadFolder(
                        context = context,
                        fileName = "Cadangan_Uangku_$stamp.json",
                        bytes = payload.toByteArray(Charsets.UTF_8),
                        mimeType = "application/json",
                    )
                } catch (_: Exception) {
                    null
                }
            }
            onDone(path)
        }
    }

    /**
     * Pulihkan seluruh data dan pengaturan dari berkas JSON v1/v2/v3.
     * Berkas divalidasi penuh sebelum database disentuh; penggantian data berjalan dalam satu transaksi.
     * Kredensial kunci layar (PIN hash/salt dan status biometrik) di perangkat ini tidak ditimpa.
     */
    fun importFullBackupJson(uri: Uri, onDone: (Result<FullBackupRestoreSummary>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { restoreFromJsonText(readBackupText(uri)) }
            }
            onDone(result)
        }
    }

    internal suspend fun restoreFromJsonText(text: String): FullBackupRestoreSummary {
        val parsed = FullBackupCodec.decode(text)
        val oldGoalIds = repository.allSavingGoals.first().map { it.id }
        val oldBillIds = repository.allRecurringBills.first().map { it.id }

        database.withTransaction {
            repository.clearAllTransactions()
            repository.clearAllTransfers()
            repository.clearAllAccounts()
            repository.clearBudgets()
            repository.clearAllSavingGoals()
            repository.clearAllRecurringBills()
            repository.clearAllPendingEvents()

            val restoredAccounts = if (parsed.accounts.any { it.id == DEFAULT_ACCOUNT_ID }) {
                parsed.accounts
            } else {
                listOf(Account(id = DEFAULT_ACCOUNT_ID, name = "Dompet", type = AccountType.CASH)) + parsed.accounts
            }
            restoredAccounts.forEach { repository.insertAccount(it) }
            parsed.transfers.forEach { repository.insertTransfer(it) }
            parsed.transactions.forEach { repository.insertTransaction(it) }
            parsed.budgets.forEach { repository.insertBudget(it) }
            parsed.goals.forEach { repository.insertSavingGoal(it) }
            parsed.bills.forEach { repository.insertRecurringBill(it) }
            parsed.pendingEvents.forEach { repository.insertPendingEvent(it) }
        }

        // Bersihkan kunci tautan & pengingat lama pada setiap pemulihan (v1, v2, maupun v3).
        clearGoalAndBillPrefs(oldGoalIds, oldBillIds)

        parsed.settings?.let { settings ->
            applyBackupSettings(settings)
            _mutedPackages.value = MyNotificationListenerService.mutedPackages(prefs)
            _autoRecordNotificationEnabled.value = TransactionNotifier.isAutoRecordEnabled(prefs)
            _reviewNotificationEnabled.value = TransactionNotifier.isReviewEnabled(prefs)
        }

        TransactionNotifier.syncReviewNotificationFromDb(
            context = getApplication(),
            hasNewItem = false,
            repository = repository,
        )

        return FullBackupRestoreSummary(
            transactions = parsed.transactions.size,
            accounts = parsed.accounts.size,
            transfers = parsed.transfers.size,
            pendingEvents = parsed.pendingEvents.size,
            settings = parsed.settings,
        )
    }

    private fun readBackupSettings(goalIds: List<Int>, billIds: List<Int>): BackupSettings {
        val goalLinks = mutableMapOf<Int, Int>()
        val goalMillis = mutableMapOf<Int, Long>()
        val goalReminders = mutableMapOf<Int, Boolean>()
        for (goalId in goalIds) {
            val accId = prefs.getInt("saving_goal_account_$goalId", -1)
            if (accId > 0) goalLinks[goalId] = accId
            val millis = prefs.getLong(PlanReminderNotifier.goalTargetMillisKey(goalId), -1L)
            if (millis > 0L) goalMillis[goalId] = millis
            val reminderKey = PlanReminderNotifier.goalReminderEnabledKey(goalId)
            if (prefs.contains(reminderKey)) goalReminders[goalId] = prefs.getBoolean(reminderKey, false)
        }

        val billReminders = mutableMapOf<Int, Boolean>()
        for (billId in billIds) {
            val reminderKey = PlanReminderNotifier.billReminderEnabledKey(billId)
            if (prefs.contains(reminderKey)) billReminders[billId] = prefs.getBoolean(reminderKey, true)
        }

        return BackupSettings(
            userName = prefs.getString("user_name", null),
            isOnboarded = if (prefs.contains("is_onboarded")) prefs.getBoolean("is_onboarded", false) else null,
            themeDark = if (prefs.contains("theme_dark")) prefs.getBoolean("theme_dark", false) else null,
            dynamicColorEnabled = if (prefs.contains("dynamic_color_enabled")) {
                prefs.getBoolean("dynamic_color_enabled", false)
            } else null,
            languageMode = AppLanguage.normalizeMode(prefs.getString(AppLanguage.PREF_KEY, AppLanguage.MODE_SYSTEM)),
            selectedCurrency = prefs.getString("selected_currency", "IDR"),
            usdToIdrRate = prefs.getFloat("usd_to_idr_rate", 16250.0f).toDouble(),
            bankNotificationEnabled = prefs.getBoolean("bank_notification_enabled", false),
            autoRecordNotificationEnabled = TransactionNotifier.isAutoRecordEnabled(prefs),
            reviewNotificationEnabled = TransactionNotifier.isReviewEnabled(prefs),
            mutedPackages = MyNotificationListenerService.mutedPackages(prefs),
            goalAccountLinks = goalLinks,
            goalTargetMillis = goalMillis,
            goalReminderEnabled = goalReminders,
            billReminderEnabled = billReminders,
        )
    }

    private fun clearGoalAndBillPrefs(oldGoalIds: List<Int>, oldBillIds: List<Int>) {
        val editor = prefs.edit()
        // Hapus tautan & pengingat target/tagihan lama supaya tidak salah tempel ke ID baru.
        val allGoalIds = buildSet {
            addAll(oldGoalIds)
            prefs.all.keys.forEach { key ->
                when {
                    key.startsWith("saving_goal_account_") -> key.removePrefix("saving_goal_account_").toIntOrNull()?.let(::add)
                    key.startsWith("goal_target_millis_") -> key.removePrefix("goal_target_millis_").toIntOrNull()?.let(::add)
                    key.startsWith("goal_reminder_enabled_") -> key.removePrefix("goal_reminder_enabled_").toIntOrNull()?.let(::add)
                }
            }
        }
        val allBillIds = buildSet {
            addAll(oldBillIds)
            prefs.all.keys.forEach { key ->
                if (key.startsWith("bill_reminder_enabled_")) {
                    key.removePrefix("bill_reminder_enabled_").toIntOrNull()?.let(::add)
                }
            }
        }
        allGoalIds.forEach { goalId ->
            editor.remove("saving_goal_account_$goalId")
            editor.remove(PlanReminderNotifier.goalTargetMillisKey(goalId))
            editor.remove(PlanReminderNotifier.goalReminderEnabledKey(goalId))
        }
        allBillIds.forEach { billId ->
            editor.remove(PlanReminderNotifier.billReminderEnabledKey(billId))
        }
        editor.apply()
    }

    private fun applyBackupSettings(settings: BackupSettings) {
        val editor = prefs.edit()

        settings.userName?.let { editor.putString("user_name", it) }
        settings.isOnboarded?.let { editor.putBoolean("is_onboarded", it) }
        settings.themeDark?.let { editor.putBoolean("theme_dark", it) }
        settings.dynamicColorEnabled?.let { editor.putBoolean("dynamic_color_enabled", it) }
        settings.languageMode?.let { editor.putString(AppLanguage.PREF_KEY, it) }
        settings.selectedCurrency?.let { editor.putString("selected_currency", it) }
        settings.usdToIdrRate?.takeIf { it > 0.0 }?.let { editor.putFloat("usd_to_idr_rate", it.toFloat()) }
        settings.bankNotificationEnabled?.let { editor.putBoolean("bank_notification_enabled", it) }
        settings.autoRecordNotificationEnabled?.let {
            editor.putBoolean(TransactionNotifier.PREF_AUTO_RECORD_ENABLED, it)
        }
        settings.reviewNotificationEnabled?.let {
            editor.putBoolean(TransactionNotifier.PREF_REVIEW_ENABLED, it)
        }
        editor.putString(PREF_MUTED_PACKAGES, settings.mutedPackages.sorted().joinToString(","))

        settings.goalAccountLinks.forEach { (goalId, accountId) ->
            editor.putInt("saving_goal_account_$goalId", accountId)
        }
        settings.goalTargetMillis.forEach { (goalId, millis) ->
            editor.putLong(PlanReminderNotifier.goalTargetMillisKey(goalId), millis)
        }
        settings.goalReminderEnabled.forEach { (goalId, enabled) ->
            editor.putBoolean(PlanReminderNotifier.goalReminderEnabledKey(goalId), enabled)
        }
        settings.billReminderEnabled.forEach { (billId, enabled) ->
            editor.putBoolean(PlanReminderNotifier.billReminderEnabledKey(billId), enabled)
        }

        editor.apply()
    }

    private fun readBackupText(uri: Uri): String {
        val input = getApplication<Application>().contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Berkas cadangan tidak bisa dibuka.")
        input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > FullBackupCodec.MAX_BYTES) {
                    throw IllegalArgumentException("Berkas terlalu besar untuk sebuah cadangan Uangku.")
                }
                out.write(buffer, 0, read)
            }
            return out.toString("UTF-8")
        }
    }

    companion object {
        const val SEVEN_DAYS_MS = 7L * 24 * 60 * 60 * 1000L
        private const val PREF_MUTED_PACKAGES = "muted_notif_packages"
    }
}
