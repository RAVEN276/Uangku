package com.example.domain

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.data.model.TransferSource
import com.example.ui.util.AppLanguage
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Pengaturan aplikasi yang ikut disimpan di cadangan JSON v3.
 * Kredensial kunci layar (PIN hash/salt, jumlah salah, status biometrik) sengaja tidak disertakan
 * agar berkas cadangan di folder Download tidak pernah memuat hash PIN 4 digit.
 */
data class BackupSettings(
    val userName: String? = null,
    val isOnboarded: Boolean? = null,
    val themeDark: Boolean? = null,
    val dynamicColorEnabled: Boolean? = null,
    val languageMode: String? = null,
    val selectedCurrency: String? = null,
    val usdToIdrRate: Double? = null,
    val bankNotificationEnabled: Boolean? = null,
    val autoRecordNotificationEnabled: Boolean? = null,
    val reviewNotificationEnabled: Boolean? = null,
    val mutedPackages: Set<String> = emptySet(),
    val goalAccountLinks: Map<Int, Int> = emptyMap(),
    val goalTargetMillis: Map<Int, Long> = emptyMap(),
    val goalReminderEnabled: Map<Int, Boolean> = emptyMap(),
    val billReminderEnabled: Map<Int, Boolean> = emptyMap(),
)

data class FullBackupData(
    val accounts: List<Account>,
    val transfers: List<Transfer>,
    val transactions: List<Transaction>,
    val budgets: List<Budget>,
    val goals: List<SavingGoal>,
    val bills: List<RecurringBill>,
    val pendingEvents: List<PendingEvent> = emptyList(),
    val settings: BackupSettings? = null,
    val exportedAt: Long = System.currentTimeMillis(),
)

data class FullBackupRestoreSummary(
    val transactions: Int,
    val accounts: Int,
    val transfers: Int,
    val pendingEvents: Int,
    val settings: BackupSettings?,
)

/**
 * Codec cadangan JSON v3 (kompatibel mundur dengan v1 dan v2).
 * Memeriksa seluruh isi berkas sebelum database atau pengaturan disentuh.
 */
object FullBackupCodec {
    const val APP_ID = "uangku"
    const val VERSION = 3
    const val MAX_BYTES = 20 * 1024 * 1024

    private val ALLOWED_ACCOUNT_TYPES = setOf(AccountType.CASH, AccountType.BANK, AccountType.EWALLET)
    private val ALLOWED_CURRENCIES = setOf("IDR", "USD")
    private val ALLOWED_PENDING_STATUSES = setOf(
        PendingStatus.OPEN,
        PendingStatus.DISMISSED,
        PendingStatus.CONFIRMED,
    )
    private val ALLOWED_SUGGESTED_KINDS = setOf("INCOME", "EXPENSE", "TRANSFER")
    private val ALLOWED_TRANSFER_SOURCES = setOf(TransferSource.MANUAL, TransferSource.NOTIFICATION)
    private val SAFE_PACKAGE_REGEX = Regex("^[a-z0-9._]{2,128}$")

    fun encode(data: FullBackupData): String {
        val root = JSONObject()
        root.put("app", APP_ID)
        root.put("backupVersion", VERSION)
        root.put("exportedAt", data.exportedAt)

        root.put("transactions", JSONArray().also { arr ->
            data.transactions.forEach { tx ->
                arr.put(JSONObject().apply {
                    put("id", tx.id)
                    put("title", tx.title)
                    put("amount", tx.amount)
                    put("type", tx.type)
                    put("category", tx.category)
                    put("timestamp", tx.timestamp)
                    put("bankSource", tx.bankSource ?: JSONObject.NULL)
                    put("accountId", tx.accountId)
                })
            }
        })

        root.put("accounts", JSONArray().also { arr ->
            data.accounts.forEach { a ->
                arr.put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("type", a.type)
                    put("providerKey", a.providerKey ?: JSONObject.NULL)
                    put("initialBalance", a.initialBalance)
                    put("isArchived", a.isArchived)
                    put("isConfirmed", a.isConfirmed)
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("transfers", JSONArray().also { arr ->
            data.transfers.forEach { t ->
                arr.put(JSONObject().apply {
                    put("id", t.id)
                    put("fromAccountId", t.fromAccountId)
                    put("toAccountId", t.toAccountId)
                    put("amount", t.amount)
                    put("fee", t.fee)
                    put("timestamp", t.timestamp)
                    put("note", t.note)
                    put("source", t.source)
                })
            }
        })

        root.put("budgets", JSONArray().also { arr ->
            data.budgets.forEach { b ->
                arr.put(JSONObject().apply {
                    put("category", b.category)
                    put("limitAmount", b.limitAmount)
                    put("alertThresholdPercent", b.alertThresholdPercent)
                })
            }
        })

        root.put("savingGoals", JSONArray().also { arr ->
            data.goals.forEach { g ->
                arr.put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("targetAmount", g.targetAmount)
                    put("currentAmount", g.currentAmount)
                    put("targetDate", g.targetDate)
                    put("category", g.category)
                })
            }
        })

        root.put("recurringBills", JSONArray().also { arr ->
            data.bills.forEach { r ->
                arr.put(JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("amount", r.amount)
                    put("category", r.category)
                    put("billingCycle", r.billingCycle)
                    put("dueDate", r.dueDate)
                    put("lastClaimedTimestamp", r.lastClaimedTimestamp)
                })
            }
        })

        root.put("pendingEvents", JSONArray().also { arr ->
            data.pendingEvents.forEach { e ->
                arr.put(JSONObject().apply {
                    put("id", e.id)
                    put("packageName", e.packageName)
                    put("title", e.title)
                    put("body", e.body)
                    put("postTime", e.postTime)
                    put("suggestedKind", e.suggestedKind ?: JSONObject.NULL)
                    put("suggestedAmount", e.suggestedAmount ?: JSONObject.NULL)
                    put("confidence", e.confidence)
                    put("status", e.status)
                })
            }
        })

        data.settings?.let { s ->
            root.put("settings", encodeSettings(s))
        }

        return root.toString(2)
    }

    private fun encodeSettings(s: BackupSettings): JSONObject = JSONObject().apply {
        if (s.userName != null) put("userName", s.userName)
        if (s.isOnboarded != null) put("isOnboarded", s.isOnboarded)
        if (s.themeDark != null) put("themeDark", s.themeDark)
        if (s.dynamicColorEnabled != null) put("dynamicColorEnabled", s.dynamicColorEnabled)
        if (s.languageMode != null) put("languageMode", s.languageMode)
        if (s.selectedCurrency != null) put("selectedCurrency", s.selectedCurrency)
        if (s.usdToIdrRate != null) put("usdToIdrRate", s.usdToIdrRate)
        if (s.bankNotificationEnabled != null) put("bankNotificationEnabled", s.bankNotificationEnabled)
        if (s.autoRecordNotificationEnabled != null) put("autoRecordNotificationEnabled", s.autoRecordNotificationEnabled)
        if (s.reviewNotificationEnabled != null) put("reviewNotificationEnabled", s.reviewNotificationEnabled)
        put("mutedPackages", JSONArray().also { arr ->
            s.mutedPackages.sorted().forEach { arr.put(it) }
        })
        put("goalAccountLinks", JSONObject().also { obj ->
            s.goalAccountLinks.toSortedMap().forEach { (k, v) -> obj.put(k.toString(), v) }
        })
        put("goalTargetMillis", JSONObject().also { obj ->
            s.goalTargetMillis.toSortedMap().forEach { (k, v) -> obj.put(k.toString(), v) }
        })
        put("goalReminderEnabled", JSONObject().also { obj ->
            s.goalReminderEnabled.toSortedMap().forEach { (k, v) -> obj.put(k.toString(), v) }
        })
        put("billReminderEnabled", JSONObject().also { obj ->
            s.billReminderEnabled.toSortedMap().forEach { (k, v) -> obj.put(k.toString(), v) }
        })
    }

    fun decode(text: String): FullBackupData {
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP_ID) {
                throw IllegalArgumentException("Berkas ini bukan cadangan Uangku.")
            }
            val version = root.optInt("backupVersion", 0)
            if (version !in 1..VERSION) {
                throw IllegalArgumentException("Versi cadangan ini tidak dikenali oleh aplikasi.")
            }

            val txs = root.getJSONArray("transactions").mapObjects { o ->
                val type = o.getString("type")
                val amount = o.getDouble("amount")
                if (type != "INCOME" && type != "EXPENSE") {
                    throw IllegalArgumentException("Ada transaksi dengan tipe tidak valid.")
                }
                if (!amount.isFinite() || amount < 0.0) {
                    throw IllegalArgumentException("Ada transaksi dengan nominal tidak valid.")
                }
                Transaction(
                    id = o.getInt("id"),
                    title = o.getString("title"),
                    amount = amount,
                    type = type,
                    category = o.getString("category"),
                    timestamp = o.getLong("timestamp"),
                    bankSource = if (o.isNull("bankSource")) null else o.getString("bankSource"),
                    accountId = o.optInt("accountId", DEFAULT_ACCOUNT_ID),
                )
            }

            val accounts = (root.optJSONArray("accounts") ?: JSONArray()).mapObjects { o ->
                val initial = o.getDouble("initialBalance")
                if (!initial.isFinite()) {
                    throw IllegalArgumentException("Ada rekening dengan saldo awal tidak valid.")
                }
                val rawType = o.getString("type")
                val safeType = if (rawType in ALLOWED_ACCOUNT_TYPES) rawType else AccountType.CASH
                val safeName = o.getString("name").trim().ifBlank { "Rekening" }
                Account(
                    id = o.getInt("id"),
                    name = safeName,
                    type = safeType,
                    providerKey = if (o.isNull("providerKey")) null else o.getString("providerKey"),
                    initialBalance = initial,
                    isArchived = o.optBoolean("isArchived", false),
                    isConfirmed = o.optBoolean("isConfirmed", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                )
            }

            val transfers = (root.optJSONArray("transfers") ?: JSONArray()).mapObjects { o ->
                val amount = o.getDouble("amount")
                val fee = o.getDouble("fee")
                if (!amount.isFinite() || amount < 0.0 || !fee.isFinite() || fee < 0.0) {
                    throw IllegalArgumentException("Ada transfer dengan nominal tidak valid.")
                }
                val rawSource = o.optString("source", TransferSource.MANUAL)
                val safeSource = if (rawSource in ALLOWED_TRANSFER_SOURCES) rawSource else TransferSource.MANUAL
                Transfer(
                    id = o.getInt("id"),
                    fromAccountId = o.getInt("fromAccountId"),
                    toAccountId = o.getInt("toAccountId"),
                    amount = amount,
                    fee = fee,
                    timestamp = o.getLong("timestamp"),
                    note = o.optString("note", ""),
                    source = safeSource,
                )
            }

            val budgets = root.getJSONArray("budgets").mapObjects { o ->
                val limit = o.getDouble("limitAmount")
                if (!limit.isFinite() || limit < 0.0) {
                    throw IllegalArgumentException("Ada anggaran dengan batas tidak valid.")
                }
                Budget(
                    category = o.getString("category"),
                    limitAmount = limit,
                    alertThresholdPercent = o.getInt("alertThresholdPercent").coerceIn(10, 100),
                )
            }

            val goals = root.getJSONArray("savingGoals").mapObjects { o ->
                val target = o.getDouble("targetAmount")
                val current = o.getDouble("currentAmount")
                if (!target.isFinite() || !current.isFinite() || target < 0.0 || current < 0.0) {
                    throw IllegalArgumentException("Ada target menabung dengan nominal tidak valid.")
                }
                SavingGoal(
                    id = o.getInt("id"),
                    title = o.getString("title"),
                    targetAmount = target,
                    currentAmount = current,
                    targetDate = o.getString("targetDate"),
                    category = o.getString("category"),
                )
            }

            val bills = root.getJSONArray("recurringBills").mapObjects { o ->
                val amount = o.getDouble("amount")
                if (!amount.isFinite() || amount < 0.0) {
                    throw IllegalArgumentException("Ada tagihan rutin dengan nominal tidak valid.")
                }
                RecurringBill(
                    id = o.getInt("id"),
                    title = o.getString("title"),
                    amount = amount,
                    category = o.getString("category"),
                    billingCycle = o.getString("billingCycle"),
                    dueDate = o.getString("dueDate"),
                    lastClaimedTimestamp = o.getLong("lastClaimedTimestamp"),
                )
            }

            val pendingEvents = (root.optJSONArray("pendingEvents") ?: JSONArray()).mapObjects { o ->
                val rawKind = if (o.isNull("suggestedKind")) null else o.optString("suggestedKind", "").ifBlank { null }
                val safeKind = rawKind?.takeIf { it in ALLOWED_SUGGESTED_KINDS }
                val rawAmount = if (o.isNull("suggestedAmount")) null else o.optDouble("suggestedAmount")
                val safeAmount = rawAmount?.takeIf { it.isFinite() && it >= 0.0 }
                val rawStatus = o.optString("status", PendingStatus.OPEN)
                val safeStatus = if (rawStatus in ALLOWED_PENDING_STATUSES) rawStatus else PendingStatus.OPEN
                PendingEvent(
                    id = o.getInt("id"),
                    packageName = o.getString("packageName"),
                    title = o.optString("title", ""),
                    body = o.optString("body", ""),
                    postTime = o.getLong("postTime"),
                    suggestedKind = safeKind,
                    suggestedAmount = safeAmount,
                    confidence = o.optInt("confidence", 0).coerceIn(0, 100),
                    status = safeStatus,
                )
            }

            val settings = root.optJSONObject("settings")?.let { decodeSettings(it) }

            return FullBackupData(
                accounts = accounts,
                transfers = transfers,
                transactions = txs,
                budgets = budgets,
                goals = goals,
                bills = bills,
                pendingEvents = pendingEvents,
                settings = settings,
                exportedAt = root.optLong("exportedAt", 0L),
            )
        } catch (_: JSONException) {
            throw IllegalArgumentException("Berkas cadangan rusak atau tidak lengkap.")
        }
    }

    private fun decodeSettings(o: JSONObject): BackupSettings {
        val userName = if (o.has("userName") && !o.isNull("userName")) {
            o.getString("userName")
                .filterNot { it.isISOControl() }
                .trim()
                .take(60)
                .ifBlank { null }
        } else null

        val isOnboarded = if (o.has("isOnboarded") && !o.isNull("isOnboarded")) o.getBoolean("isOnboarded") else null
        val themeDark = if (o.has("themeDark") && !o.isNull("themeDark")) o.getBoolean("themeDark") else null
        val dynamicColor = if (o.has("dynamicColorEnabled") && !o.isNull("dynamicColorEnabled")) {
            o.getBoolean("dynamicColorEnabled")
        } else null

        val languageMode = if (o.has("languageMode") && !o.isNull("languageMode")) {
            AppLanguage.normalizeMode(o.getString("languageMode"))
        } else null

        val currency = if (o.has("selectedCurrency") && !o.isNull("selectedCurrency")) {
            o.getString("selectedCurrency").trim().uppercase().takeIf { it in ALLOWED_CURRENCIES }
        } else null

        val usdRate = if (o.has("usdToIdrRate") && !o.isNull("usdToIdrRate")) {
            val r = o.getDouble("usdToIdrRate")
            if (r.isFinite() && r > 0.0 && r <= 10_000_000.0) r else null
        } else null

        val bankNotif = if (o.has("bankNotificationEnabled") && !o.isNull("bankNotificationEnabled")) {
            o.getBoolean("bankNotificationEnabled")
        } else null
        val autoRecordNotif = if (o.has("autoRecordNotificationEnabled") && !o.isNull("autoRecordNotificationEnabled")) {
            o.getBoolean("autoRecordNotificationEnabled")
        } else null
        val reviewNotif = if (o.has("reviewNotificationEnabled") && !o.isNull("reviewNotificationEnabled")) {
            o.getBoolean("reviewNotificationEnabled")
        } else null

        val muted = mutableSetOf<String>()
        o.optJSONArray("mutedPackages")?.let { arr ->
            for (i in 0 until arr.length()) {
                val pkg = arr.optString(i, "").trim().lowercase()
                if (SAFE_PACKAGE_REGEX.matches(pkg)) muted.add(pkg)
            }
        }

        val goalLinks = o.optJSONObject("goalAccountLinks").toPositiveIntMap()
        val goalMillis = o.optJSONObject("goalTargetMillis").toPositiveLongMap()
        val goalReminders = o.optJSONObject("goalReminderEnabled").toIntBooleanMap()
        val billReminders = o.optJSONObject("billReminderEnabled").toIntBooleanMap()

        return BackupSettings(
            userName = userName,
            isOnboarded = isOnboarded,
            themeDark = themeDark,
            dynamicColorEnabled = dynamicColor,
            languageMode = languageMode,
            selectedCurrency = currency,
            usdToIdrRate = usdRate,
            bankNotificationEnabled = bankNotif,
            autoRecordNotificationEnabled = autoRecordNotif,
            reviewNotificationEnabled = reviewNotif,
            mutedPackages = muted,
            goalAccountLinks = goalLinks,
            goalTargetMillis = goalMillis,
            goalReminderEnabled = goalReminders,
            billReminderEnabled = billReminders,
        )
    }

    private fun JSONObject?.toPositiveIntMap(): Map<Int, Int> {
        if (this == null) return emptyMap()
        val out = mutableMapOf<Int, Int>()
        val iter = keys()
        while (iter.hasNext()) {
            val key = iter.next()
            val id = key.toIntOrNull()?.takeIf { it > 0 } ?: continue
            val value = optInt(key, -1).takeIf { it > 0 } ?: continue
            out[id] = value
        }
        return out
    }

    private fun JSONObject?.toPositiveLongMap(): Map<Int, Long> {
        if (this == null) return emptyMap()
        val out = mutableMapOf<Int, Long>()
        val iter = keys()
        while (iter.hasNext()) {
            val key = iter.next()
            val id = key.toIntOrNull()?.takeIf { it > 0 } ?: continue
            val value = optLong(key, -1L).takeIf { it > 0L } ?: continue
            out[id] = value
        }
        return out
    }

    private fun JSONObject?.toIntBooleanMap(): Map<Int, Boolean> {
        if (this == null) return emptyMap()
        val out = mutableMapOf<Int, Boolean>()
        val iter = keys()
        while (iter.hasNext()) {
            val key = iter.next()
            val id = key.toIntOrNull()?.takeIf { it > 0 } ?: continue
            val raw = opt(key)
            if (raw is Boolean) out[id] = raw
        }
        return out
    }

    private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
        List(length()) { index -> transform(getJSONObject(index)) }
}
