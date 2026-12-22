package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.model.TransferSource
import com.example.data.repository.FinanceRepository
import com.example.domain.NotificationDecision
import com.example.domain.NotificationDecisionEngine
import com.example.domain.NotificationOutcome
import com.example.domain.TransferMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.Locale

class MyNotificationListenerService : NotificationListenerService() {

    data class OfficialFinancialApp(
        val name: String,
        val isWallet: Boolean,
        val packages: List<String>,
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var serviceConnectedTime: Long = System.currentTimeMillis()

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceConnectedTime = System.currentTimeMillis()
        Log.d(TAG, "NotificationListener connected at $serviceConnectedTime")
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName?.trim()?.lowercase(Locale.ROOT) ?: return
        val selfPkg = applicationContext.packageName.trim().lowercase(Locale.ROOT)
        if (packageName == selfPkg) {
            return
        }

        // Strict whitelist gate before reading any notification content
        if (!isOfficialFinancialPackage(packageName)) {
            return
        }

        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(PREF_BANK_NOTIF_ENABLED, false)
        if (!isEnabled || !isPackageEnabled(prefs, packageName)) {
            return
        }

        val notification = sbn.notification ?: return
        val flags = notification.flags
        if (sbn.isOngoing ||
            (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0 ||
            (flags and Notification.FLAG_GROUP_SUMMARY) != 0 ||
            (flags and Notification.FLAG_LOCAL_ONLY) != 0
        ) {
            return
        }

        val now = System.currentTimeMillis()
        val postTime = sbn.postTime
        if (postTime <= 0L || (now - postTime) > MAX_NOTIFICATION_AGE_MS || postTime < (serviceConnectedTime - CONNECT_GRACE_MS)) {
            Log.d(TAG, "Ignoring stale notification from $packageName (postTime=$postTime, connected=$serviceConnectedTime)")
            return
        }

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        val combinedText = listOf(bigText, text, subText)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" ")

        if (title.isBlank() && combinedText.isBlank()) return

        val sbnKey = sbn.key ?: "$packageName:$postTime"
        if (isDuplicateKeyOrRecentUpdate(sbnKey, postTime, now)) {
            Log.d(TAG, "Ignoring duplicate/updated notification key=$sbnKey")
            return
        }

        val decision = NotificationDecisionEngine.classify(packageName, title, combinedText)
        val fingerprintKind = decision.suggestedKind ?: decision.outcome.name
        val semanticFingerprint = buildFingerprint(
            packageName = packageName,
            type = fingerprintKind,
            amount = decision.amount ?: 0.0,
            title = if (decision.outcome == NotificationOutcome.DISMISS) "$title $combinedText" else title,
        )
        if (isDuplicateFingerprint(prefs, semanticFingerprint, now)) {
            Log.d(TAG, "Ignoring duplicate notification fingerprint=$semanticFingerprint")
            return
        }

        serviceScope.launch {
            try {
                handleDecision(
                    packageName = packageName,
                    title = title,
                    body = combinedText,
                    postTime = postTime,
                    decision = decision,
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error handling notification decision", e)
            }
        }
    }

    internal suspend fun handleDecision(
        packageName: String,
        title: String,
        body: String,
        postTime: Long,
        decision: NotificationDecision,
    ) {
        val repo = FinanceRepository(AppDatabase.getDatabase(applicationContext).financeDao())

        if (decision.outcome == NotificationOutcome.DISMISS) {
            if (decision.bankSource.isNotEmpty() && (title.isNotBlank() || body.isNotBlank())) {
                repo.insertPendingEvent(
                    PendingEvent(
                        packageName = packageName,
                        title = title.ifBlank { decision.bankSource }.take(120),
                        body = body.take(400),
                        postTime = postTime,
                        suggestedKind = null,
                        suggestedAmount = null,
                        confidence = 0,
                        status = PendingStatus.DISMISSED,
                    )
                )
                repo.pruneExpiredDismissedEvents(System.currentTimeMillis() - SEVEN_DAYS_MS)
            }
            return
        }

        val amount = decision.amount ?: return
        val accounts = repo.getAccounts()
        val matchedAccount = findAccountForNotification(accounts, decision.providerKey, decision.bankSource)
        val createdNewAccount: Boolean
        val accountId = if (matchedAccount != null) {
            createdNewAccount = false
            matchedAccount.id
        } else {
            createdNewAccount = true
            // Rekening dari notifikasi dibuat otomatis sebagai belum dikonfirmasi (Keputusan pemilik #4)
            repo.insertAccount(
                Account(
                    name = decision.bankSource,
                    type = if (decision.isWallet) AccountType.EWALLET else AccountType.BANK,
                    providerKey = decision.providerKey,
                    initialBalance = 0.0,
                    isArchived = false,
                    isConfirmed = false,
                    createdAt = postTime,
                )
            ).toInt()
        }
        val accountName = matchedAccount?.name ?: decision.bankSource

        val windowMs = NotificationDecisionEngine.TRANSFER_MATCH_WINDOW_MS
        val openPending = repo.getOpenPendingEventsList()
        val recentTx = repo.getTransactionsInTimeRange(postTime - windowMs, postTime + windowMs)
        val direction = decision.suggestedKind ?: "EXPENSE"

        val match = TransferMatcher.findMatch(
            accountId = accountId,
            direction = direction,
            amount = amount,
            postTime = postTime,
            openPendingEvents = openPending,
            recentTransactions = recentTx,
            resolveAccountIdForPackage = { otherPkg ->
                val otherSource = OFFICIAL_FINANCIAL_PACKAGES[otherPkg.trim().lowercase(Locale.ROOT)] ?: return@findMatch null
                val otherKey = NotificationDecisionEngine.providerKeyFor(otherSource)
                findAccountForNotification(accounts, otherKey, otherSource)?.id
            },
        )

        if (match != null) {
            val fromName = accounts.firstOrNull { it.id == match.fromAccountId }?.name ?: decision.bankSource
            val toName = accounts.firstOrNull { it.id == match.toAccountId }?.name ?: decision.bankSource
            val transferId = repo.insertTransferReturningId(
                Transfer(
                    fromAccountId = match.fromAccountId,
                    toAccountId = match.toAccountId,
                    amount = match.amount,
                    fee = match.fee,
                    timestamp = postTime,
                    note = "$fromName ke $toName",
                    source = TransferSource.NOTIFICATION,
                )
            ).toInt()
            match.matchedPendingEvent?.let { prev ->
                repo.updatePendingEvent(prev.copy(status = PendingStatus.CONFIRMED))
            }
            match.matchedTransaction?.let { prevTx ->
                repo.deleteTransaction(prevTx)
            }
            TransactionNotifier.notifyTransferRecorded(
                context = applicationContext,
                transferId = transferId,
                fromName = fromName,
                toName = toName,
                amount = match.amount,
                fee = match.fee,
                cancelledTransactionId = match.matchedTransaction?.id,
            )
            if (createdNewAccount || match.matchedPendingEvent != null) {
                TransactionNotifier.syncReviewNotificationFromDb(
                    context = applicationContext,
                    hasNewItem = createdNewAccount,
                    repository = repo,
                )
            }
            Log.d(TAG, "Matched notification transfer: ${match.fromAccountId} -> ${match.toAccountId} | ${match.amount} fee=${match.fee}")
            return
        }

        if (decision.outcome == NotificationOutcome.RECORD_AUTO && (direction == "INCOME" || direction == "EXPENSE")) {
            val txId = repo.insertTransactionReturningId(
                Transaction(
                    title = decision.title,
                    amount = amount,
                    type = direction,
                    category = decision.category,
                    timestamp = postTime,
                    bankSource = decision.bankSource,
                    accountId = accountId,
                )
            ).toInt()
            TransactionNotifier.notifyTransactionRecorded(
                context = applicationContext,
                txId = txId,
                type = direction,
                amount = amount,
                accountName = accountName,
            )
            if (createdNewAccount) {
                TransactionNotifier.syncReviewNotificationFromDb(
                    context = applicationContext,
                    hasNewItem = true,
                    repository = repo,
                )
            }
            Log.d(TAG, "Recorded bank notification transaction: ${decision.bankSource} | $direction | $amount")
        } else {
            repo.insertPendingEvent(
                PendingEvent(
                    packageName = packageName,
                    title = title.ifBlank { decision.title }.take(120),
                    body = body.take(400),
                    postTime = postTime,
                    suggestedKind = decision.suggestedKind,
                    suggestedAmount = amount,
                    confidence = decision.confidence,
                    status = PendingStatus.OPEN,
                )
            )
            TransactionNotifier.syncReviewNotificationFromDb(
                context = applicationContext,
                hasNewItem = true,
                repository = repo,
            )
            Log.d(TAG, "Queued uncertain notification for review: ${decision.bankSource} | $direction | $amount")
        }
    }

    private fun findAccountForNotification(
        accounts: List<Account>,
        providerKey: String,
        bankSource: String,
    ): Account? {
        return accounts.firstOrNull { acc ->
            !acc.isArchived && (
                acc.providerKey?.equals(providerKey, ignoreCase = true) == true ||
                    acc.name.equals(bankSource, ignoreCase = true)
                )
        }
    }

    companion object {
        private const val TAG = "UangkuNotif"
        private const val PREFS_NAME = "uangku_prefs"
        private const val PREF_BANK_NOTIF_ENABLED = "bank_notification_enabled"
        private const val PREF_MUTED_PACKAGES = "muted_notif_packages"
        private const val PREF_RECENT_FINGERPRINTS = "recent_notif_fingerprints_v2"
        private const val MAX_NOTIFICATION_AGE_MS = 3 * 60 * 1000L
        private const val CONNECT_GRACE_MS = 30 * 1000L
        private const val DUPLICATE_WINDOW_MS = 120 * 1000L
        private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

        private val OFFICIAL_EWALLET_NAMES = NotificationDecisionEngine.OFFICIAL_EWALLET_NAMES

        val OFFICIAL_FINANCIAL_PACKAGES: Map<String, String> =
            NotificationDecisionEngine.OFFICIAL_FINANCIAL_PACKAGES

        private val recentKeyPostTimes = Collections.synchronizedMap(
            object : LinkedHashMap<String, Long>(64, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean = size > 128
            }
        )

        private val recentFingerprintsMemory = Collections.synchronizedMap(
            object : LinkedHashMap<String, Long>(64, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean = size > 128
            }
        )

        fun isOfficialFinancialPackage(packageName: String): Boolean {
            return OFFICIAL_FINANCIAL_PACKAGES.containsKey(packageName.trim().lowercase(Locale.ROOT))
        }

        fun officialFinancialApps(): List<OfficialFinancialApp> {
            return OFFICIAL_FINANCIAL_PACKAGES.entries
                .groupBy({ it.value }, { it.key })
                .map { (name, pkgs) ->
                    OfficialFinancialApp(
                        name = name,
                        isWallet = name in OFFICIAL_EWALLET_NAMES,
                        packages = pkgs,
                    )
                }
        }

        fun mutedPackages(prefs: android.content.SharedPreferences): Set<String> {
            val raw = prefs.getString(PREF_MUTED_PACKAGES, "").orEmpty()
            if (raw.isBlank()) return emptySet()
            return raw.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
        }

        fun isPackageEnabled(prefs: android.content.SharedPreferences, packageName: String): Boolean {
            val norm = packageName.trim().lowercase(Locale.ROOT)
            return isOfficialFinancialPackage(norm) && norm !in mutedPackages(prefs)
        }

        fun setPackagesEnabled(
            prefs: android.content.SharedPreferences,
            packages: Collection<String>,
            enabled: Boolean,
        ) {
            val current = mutedPackages(prefs).toMutableSet()
            val normalized = packages.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
            if (enabled) {
                current.removeAll(normalized.toSet())
            } else {
                current.addAll(normalized)
            }
            prefs.edit().putString(PREF_MUTED_PACKAGES, current.sorted().joinToString(",")).apply()
        }

        fun isNotificationServiceEnabled(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: return false
                val componentName = ComponentName(context, MyNotificationListenerService::class.java)
                val shortName = "${componentName.packageName}/${componentName.shortClassName}"
                val fullName = componentName.flattenToString()
                flat.split(":").any { entry ->
                    entry.equals(fullName, ignoreCase = true) || entry.equals(shortName, ignoreCase = true)
                }
            } catch (_: Exception) {
                false
            }
        }

        private fun isDuplicateKeyOrRecentUpdate(key: String, postTime: Long, now: Long): Boolean {
            synchronized(recentKeyPostTimes) {
                val prev = recentKeyPostTimes[key]
                if (prev != null && (prev == postTime || kotlin.math.abs(now - prev) < DUPLICATE_WINDOW_MS)) {
                    return true
                }
                recentKeyPostTimes[key] = now
                return false
            }
        }

        private fun buildFingerprint(packageName: String, type: String, amount: Double, title: String): String {
            val normTitle = title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "").take(32)
            return "$packageName|$type|${amount.toLong()}|$normTitle"
        }

        private fun isDuplicateFingerprint(
            prefs: android.content.SharedPreferences,
            fingerprint: String,
            now: Long
        ): Boolean {
            synchronized(recentFingerprintsMemory) {
                val prevMem = recentFingerprintsMemory[fingerprint]
                if (prevMem != null && (now - prevMem) < DUPLICATE_WINDOW_MS) {
                    return true
                }

                val savedRaw = prefs.getString(PREF_RECENT_FINGERPRINTS, "").orEmpty()
                val activeEntries = savedRaw.split(";")
                    .mapNotNull { entry ->
                        val parts = entry.split("@")
                        if (parts.size == 2) {
                            val ts = parts[1].toLongOrNull()
                            if (ts != null && (now - ts) < DUPLICATE_WINDOW_MS) parts[0] to ts else null
                        } else null
                    }
                    .toMutableList()

                if (activeEntries.any { it.first == fingerprint }) {
                    recentFingerprintsMemory[fingerprint] = now
                    return true
                }

                recentFingerprintsMemory[fingerprint] = now
                activeEntries.add(fingerprint to now)
                val trimmed = activeEntries.takeLast(25).joinToString(";") { "${it.first}@${it.second}" }
                prefs.edit().putString(PREF_RECENT_FINGERPRINTS, trimmed).apply()
                return false
            }
        }

        fun parseNotification(packageName: String, title: String, text: String): Transaction? {
            val decision = NotificationDecisionEngine.classify(packageName, title, text)
            if (decision.outcome != NotificationOutcome.RECORD_AUTO) return null
            val amount = decision.amount ?: return null
            val type = decision.suggestedKind ?: return null
            if (type != "INCOME" && type != "EXPENSE") return null
            return Transaction(
                title = decision.title,
                amount = amount,
                type = type,
                category = decision.category,
                timestamp = System.currentTimeMillis(),
                bankSource = decision.bankSource,
            )
        }

        internal fun extractAmount(text: String): Double? = NotificationDecisionEngine.extractAmount(text)
    }
}
