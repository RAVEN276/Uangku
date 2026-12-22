package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.db.AppDatabase
import com.example.data.repository.FinanceRepository
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.ui.util.AppLanguage
import com.example.ui.util.V3Strings

/**
 * Notifikasi lokal untuk hasil pencatatan otomatis (pemasukan, pengeluaran, pemindahan dana)
 * dan antrean "Perlu dicek".
 * Memakai channel terpisah dari pengingat tagihan (PlanReminderNotifier).
 * Sepenuhnya lokal di perangkat, tanpa layanan jaringan.
 */
object TransactionNotifier {

    const val CHANNEL_ID = "uangku_auto_records"
    const val PREFS_NAME = "uangku_prefs"
    const val PREF_AUTO_RECORD_ENABLED = "auto_record_notification_enabled"
    const val PREF_REVIEW_ENABLED = "review_notification_enabled"
    private const val PREF_LAST_REVIEW_COUNT = "last_notified_review_count"

    const val TX_NOTIFICATION_BASE_ID = 30_000
    const val TRANSFER_NOTIFICATION_BASE_ID = 40_000
    const val REVIEW_NOTIFICATION_ID = 50_000

    const val EXTRA_NAVIGATE_TO = "NAVIGATE_TO"
    const val ROUTE_BOOK = "book"
    const val ROUTE_REVIEW = "review"

    fun txNotificationId(txId: Int): Int = TX_NOTIFICATION_BASE_ID + txId

    fun transferNotificationId(transferId: Int): Int = TRANSFER_NOTIFICATION_BASE_ID + transferId

    fun isAutoRecordEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(PREF_AUTO_RECORD_ENABLED, true)

    fun setAutoRecordEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(PREF_AUTO_RECORD_ENABLED, enabled).apply()
    }

    fun isReviewEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(PREF_REVIEW_ENABLED, true)

    fun setReviewEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(PREF_REVIEW_ENABLED, enabled).apply()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyTransactionRecorded(
        context: Context,
        txId: Int,
        type: String,
        amount: Double,
        accountName: String,
    ) {
        if (txId <= 0 || (type != "INCOME" && type != "EXPENSE")) return
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!isAutoRecordEnabled(prefs) || !hasNotificationPermission(appContext)) return

        val language = AppLanguage.resolve(prefs, appContext)
        val money = moneyFormatFrom(prefs)
        val manager = notificationManager(appContext) ?: return
        ensureChannel(manager, language)

        val en = language.equals("en", ignoreCase = true)
        val title: String
        val body: String
        if (type == "INCOME") {
            title = if (en) "Income recorded" else "Pemasukan tercatat"
            val formatted = money.signed(amount, AmountKind.INCOME)
            body = if (en) "$formatted to $accountName" else "$formatted ke $accountName"
        } else {
            title = if (en) "Expense recorded" else "Pengeluaran tercatat"
            val formatted = money.signed(amount, AmountKind.EXPENSE)
            body = if (en) "$formatted from $accountName" else "$formatted dari $accountName"
        }
        val publicTitle = if (en) "Uangku" else "Uangku"
        val publicBody = if (en) "New transaction recorded" else "Transaksi baru telah dicatat"

        val id = txNotificationId(txId)
        val notification = buildPrivateNotification(
            context = appContext,
            notificationId = id,
            title = title,
            body = body,
            publicTitle = publicTitle,
            publicBody = publicBody,
            route = ROUTE_BOOK,
            silent = false,
        )
        runCatching { manager.notify(id, notification) }
    }

    fun notifyTransferRecorded(
        context: Context,
        transferId: Int,
        fromName: String,
        toName: String,
        amount: Double,
        fee: Double,
        cancelledTransactionId: Int? = null,
    ) {
        val appContext = context.applicationContext
        val manager = notificationManager(appContext) ?: return
        if (cancelledTransactionId != null && cancelledTransactionId > 0) {
            runCatching { manager.cancel(txNotificationId(cancelledTransactionId)) }
        }
        if (transferId <= 0) return

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!isAutoRecordEnabled(prefs) || !hasNotificationPermission(appContext)) return

        val language = AppLanguage.resolve(prefs, appContext)
        val money = moneyFormatFrom(prefs)
        ensureChannel(manager, language)

        val en = language.equals("en", ignoreCase = true)
        val title = if (en) "Transfer recorded" else "Pemindahan dana tercatat"
        val base = if (en) {
            "${money.magnitude(amount)} from $fromName to $toName"
        } else {
            "${money.magnitude(amount)} dari $fromName ke $toName"
        }
        val body = if (fee > 0.0) {
            if (en) "$base (fee ${money.magnitude(fee)})" else "$base (biaya ${money.magnitude(fee)})"
        } else {
            base
        }
        val publicBody = if (en) "Transfer recorded" else "Pemindahan dana telah dicatat"

        val id = transferNotificationId(transferId)
        val notification = buildPrivateNotification(
            context = appContext,
            notificationId = id,
            title = title,
            body = body,
            publicTitle = "Uangku",
            publicBody = publicBody,
            route = ROUTE_BOOK,
            silent = false,
        )
        runCatching { manager.notify(id, notification) }
    }

    /**
     * Memperbarui notifikasi tunggal antrean "Perlu dicek" (OPEN + rekening belum dikonfirmasi).
     * Tidak pernah memuat nominal, nama rekening, atau teks asli notifikasi.
     * Hanya berbunyi bila dipicu item baru dan jumlah bertambah.
     */
    fun updateReviewNotification(
        context: Context,
        openCount: Int,
        hasNewItem: Boolean,
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val manager = notificationManager(appContext) ?: return

        if (openCount <= 0) {
            prefs.edit().putInt(PREF_LAST_REVIEW_COUNT, 0).apply()
            runCatching { manager.cancel(REVIEW_NOTIFICATION_ID) }
            return
        }

        val prevCount = prefs.getInt(PREF_LAST_REVIEW_COUNT, 0)
        prefs.edit().putInt(PREF_LAST_REVIEW_COUNT, openCount).apply()

        if (!isReviewEnabled(prefs) || !hasNotificationPermission(appContext)) {
            runCatching { manager.cancel(REVIEW_NOTIFICATION_ID) }
            return
        }

        val language = AppLanguage.resolve(prefs, appContext)
        ensureChannel(manager, language)

        val en = language.equals("en", ignoreCase = true)
        val title = if (en) "Needs review" else "Perlu dicek"
        val body = if (en) {
            if (openCount == 1) "1 item waiting for your decision" else "$openCount items waiting for your decision"
        } else {
            "$openCount catatan menunggu keputusan Anda"
        }
        val shouldBeSilent = !hasNewItem || openCount <= prevCount

        val notification = buildPrivateNotification(
            context = appContext,
            notificationId = REVIEW_NOTIFICATION_ID,
            title = title,
            body = body,
            publicTitle = title,
            publicBody = body,
            route = ROUTE_REVIEW,
            silent = shouldBeSilent,
        )
        runCatching { manager.notify(REVIEW_NOTIFICATION_ID, notification) }
    }

    suspend fun syncReviewNotificationFromDb(
        context: Context,
        hasNewItem: Boolean,
        repository: FinanceRepository = FinanceRepository(
            AppDatabase.getDatabase(context.applicationContext).financeDao()
        ),
    ) {
        val openEvents = repository.getOpenPendingEventsList().size
        val unconfirmedAccounts = repository.getAccounts().count { !it.isArchived && !it.isConfirmed }
        updateReviewNotification(
            context = context,
            openCount = openEvents + unconfirmedAccounts,
            hasNewItem = hasNewItem,
        )
    }

    fun cancelReviewNotification(context: Context) {
        val appContext = context.applicationContext
        val manager = notificationManager(appContext) ?: return
        runCatching { manager.cancel(REVIEW_NOTIFICATION_ID) }
    }

    private fun notificationManager(context: Context): NotificationManager? =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private fun moneyFormatFrom(prefs: SharedPreferences): MoneyFormat {
        val currency = prefs.getString("selected_currency", "IDR") ?: "IDR"
        val rate = prefs.getFloat("usd_to_idr_rate", 16_250f).toDouble()
        return MoneyFormat(currency, rate)
    }

    private fun ensureChannel(manager: NotificationManager, language: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                V3Strings.autoNotifChannelName(language),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = V3Strings.autoNotifChannelDesc(language)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildPrivateNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        publicTitle: String,
        publicBody: String,
        route: String,
        silent: Boolean,
    ): android.app.Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAVIGATE_TO, route)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(publicTitle)
            .setContentText(publicBody)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(if (silent) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(silent)
            .setOnlyAlertOnce(silent)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()
    }
}
