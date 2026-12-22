package com.example.service

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.domain.NotificationDecision
import com.example.domain.NotificationOutcome
import com.example.ui.util.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TransactionNotifierTest {

    private lateinit var app: Application
    private lateinit var manager: NotificationManager
    private lateinit var prefs: android.content.SharedPreferences

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        prefs = app.getSharedPreferences(TransactionNotifier.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear()
            .putString(AppLanguage.PREF_KEY, AppLanguage.MODE_ID)
            .putString("selected_currency", "IDR")
            .putFloat("usd_to_idr_rate", 16_250f)
            .commit()
        manager.cancelAll()
    }

    @After
    fun tearDown() = runBlocking(Dispatchers.IO) {
        manager.cancelAll()
        AppDatabase.getDatabase(app).clearAllTables()
    }

    @Test
    fun incomeAndExpenseNotificationsUseSeparateChannelAndFormatAndHidePrivateDetails() {
        TransactionNotifier.notifyTransactionRecorded(app, txId = 1, type = "INCOME", amount = 250_000.0, accountName = "BCA")
        TransactionNotifier.notifyTransactionRecorded(app, txId = 2, type = "EXPENSE", amount = 25_000.0, accountName = "GoPay")

        val shadowNm = shadowOf(manager)
        val income = shadowNm.getNotification(TransactionNotifier.txNotificationId(1))
        val expense = shadowNm.getNotification(TransactionNotifier.txNotificationId(2))

        assertNotNull(income)
        assertNotNull(expense)
        assertEquals(TransactionNotifier.CHANNEL_ID, income.channelId)
        assertNotEquals("uangku_plan_reminders", income.channelId)
        assertEquals("Pemasukan tercatat", income.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("+Rp250.000 ke BCA", income.extras.getString(Notification.EXTRA_TEXT))
        assertEquals("Pengeluaran tercatat", expense.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("−Rp25.000 dari GoPay", expense.extras.getString(Notification.EXTRA_TEXT))

        // Privasi layar kunci
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, income.visibility)
        assertNotNull(income.publicVersion)
        val pubText = income.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse(pubText.contains("250"))
        assertFalse(pubText.contains("Rp"))
        assertFalse(pubText.contains("BCA"))

        val expPubText = expense.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse(expPubText.contains("25"))
        assertFalse(expPubText.contains("GoPay"))

        // Deep link ke Buku
        val intent = shadowOf(income.contentIntent).savedIntent
        assertEquals(TransactionNotifier.ROUTE_BOOK, intent.getStringExtra(TransactionNotifier.EXTRA_NAVIGATE_TO))
    }

    @Test
    fun transferCancelsPreviousTransactionNotificationAndPostsOneWithFee() {
        TransactionNotifier.notifyTransactionRecorded(app, txId = 7, type = "EXPENSE", amount = 500_000.0, accountName = "ShopeePay")
        assertNotNull(shadowOf(manager).getNotification(TransactionNotifier.txNotificationId(7)))

        TransactionNotifier.notifyTransferRecorded(
            context = app,
            transferId = 3,
            fromName = "ShopeePay",
            toName = "BCA",
            amount = 500_000.0,
            fee = 2_500.0,
            cancelledTransactionId = 7,
        )

        val shadowNm = shadowOf(manager)
        assertNull(shadowNm.getNotification(TransactionNotifier.txNotificationId(7)))
        val transfer = shadowNm.getNotification(TransactionNotifier.transferNotificationId(3))
        assertNotNull(transfer)
        assertEquals(1, shadowNm.allNotifications.size)
        assertEquals("Pemindahan dana tercatat", transfer.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Rp500.000 dari ShopeePay ke BCA (biaya Rp2.500)", transfer.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(NotificationCompat.VISIBILITY_PRIVATE, transfer.visibility)
        val pubText = transfer.publicVersion.extras.getString(Notification.EXTRA_TEXT).orEmpty()
        assertFalse(pubText.contains("500"))
        assertFalse(pubText.contains("ShopeePay"))
        assertFalse(pubText.contains("BCA"))
    }

    @Test
    fun autoRecordSwitchOffDoesNotPostNotifications() {
        TransactionNotifier.setAutoRecordEnabled(prefs, false)
        TransactionNotifier.notifyTransactionRecorded(app, txId = 1, type = "INCOME", amount = 100_000.0, accountName = "BCA")
        TransactionNotifier.notifyTransferRecorded(app, transferId = 1, fromName = "BCA", toName = "GoPay", amount = 50_000.0, fee = 0.0)
        assertEquals(0, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun deniedPostNotificationsPermissionDoesNotPostNotifications() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        TransactionNotifier.notifyTransactionRecorded(app, txId = 1, type = "INCOME", amount = 100_000.0, accountName = "BCA")
        TransactionNotifier.updateReviewNotification(app, openCount = 2, hasNewItem = true)
        assertEquals(0, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun reviewNotificationUpdatesSingleIdSilentOnDecreaseAndCancelsWhenEmpty() {
        val shadowNm = shadowOf(manager)

        // Item pertama: berbunyi, 1 notifikasi
        TransactionNotifier.updateReviewNotification(app, openCount = 1, hasNewItem = true)
        val first = shadowNm.getNotification(TransactionNotifier.REVIEW_NOTIFICATION_ID)
        assertNotNull(first)
        assertEquals("Perlu dicek", first.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("1 catatan menunggu keputusan Anda", first.extras.getString(Notification.EXTRA_TEXT))
        assertFalse((first.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0)
        val intent = shadowOf(first.contentIntent).savedIntent
        assertEquals(TransactionNotifier.ROUTE_REVIEW, intent.getStringExtra(TransactionNotifier.EXTRA_NAVIGATE_TO))

        // Item kedua: memperbarui ID yang sama, tidak menumpuk
        TransactionNotifier.updateReviewNotification(app, openCount = 2, hasNewItem = true)
        assertEquals(1, shadowNm.allNotifications.size)
        val second = shadowNm.getNotification(TransactionNotifier.REVIEW_NOTIFICATION_ID)
        assertEquals("2 catatan menunggu keputusan Anda", second.extras.getString(Notification.EXTRA_TEXT))
        assertFalse((second.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0)

        // Jumlah berkurang: senyap
        TransactionNotifier.updateReviewNotification(app, openCount = 1, hasNewItem = false)
        val reduced = shadowNm.getNotification(TransactionNotifier.REVIEW_NOTIFICATION_ID)
        assertEquals("1 catatan menunggu keputusan Anda", reduced.extras.getString(Notification.EXTRA_TEXT))
        assertTrue((reduced.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0)

        // Antrean kosong: dibatalkan
        TransactionNotifier.updateReviewNotification(app, openCount = 0, hasNewItem = false)
        assertNull(shadowNm.getNotification(TransactionNotifier.REVIEW_NOTIFICATION_ID))
    }

    @Test
    fun reviewSwitchOffDoesNotPostReviewNotification() {
        TransactionNotifier.setReviewEnabled(prefs, false)
        TransactionNotifier.updateReviewNotification(app, openCount = 3, hasNewItem = true)
        assertEquals(0, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun dismissedNotificationFromListenerDoesNotTriggerAnyNotification() = runBlocking {
        val service = org.robolectric.Robolectric.buildService(MyNotificationListenerService::class.java).create().get()
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            service.handleDecision(
                packageName = "com.bca",
                title = "Promo Diskon 50%",
                body = "Kode OTP 123456 jangan dibagikan",
                postTime = System.currentTimeMillis(),
                decision = NotificationDecision(
                    outcome = NotificationOutcome.DISMISS,
                    bankSource = "BCA",
                    providerKey = "bca",
                    isWallet = false,
                    title = "Promo",
                    category = "Lainnya",
                    suggestedKind = null,
                    amount = null,
                    confidence = 0,
                ),
            )
        }
        assertEquals(0, shadowOf(manager).allNotifications.size)
    }
}
