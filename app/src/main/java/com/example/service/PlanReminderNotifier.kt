package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.db.AppDatabase
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.repository.FinanceRepository
import com.example.domain.AccountBalances
import com.example.domain.MoneyFormat
import com.example.ui.PlanCalculations
import com.example.ui.design.LedgerDatePickerUtils
import com.example.ui.util.AppLanguage
import com.example.ui.util.V3Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class PlanDueReminder(
    val notificationId: Int,
    val dedupeKey: String,
    val title: String,
    val message: String,
)

/**
 * Pengingat notifikasi lokal kontekstual untuk tanggal tagihan rutin dan target menabung.
 * Sepenuhnya lokal di perangkat, tanpa layanan jaringan.
 */
object PlanReminderNotifier {

    private const val CHANNEL_ID = "uangku_plan_reminders"
    private const val DAY_MS = 86_400_000L

    fun goalTargetMillisKey(goalId: Int): String = "goal_target_millis_$goalId"
    fun goalReminderEnabledKey(goalId: Int): String = "goal_reminder_enabled_$goalId"
    fun billReminderEnabledKey(billId: Int): String = "bill_reminder_enabled_$billId"

    fun evaluateReminders(
        bills: List<RecurringBill>,
        goals: List<SavingGoal>,
        goalCollectedAmounts: Map<Int, Double>,
        goalTargetMillis: Map<Int, Long>,
        goalReminderEnabled: Map<Int, Boolean>,
        billReminderEnabled: Map<Int, Boolean>,
        money: MoneyFormat,
        language: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<PlanDueReminder> {
        val todayUtc = LedgerDatePickerUtils.todayUtcMidnight(nowMillis)
        val todayStamp = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(todayUtc))
        val en = language.equals("en", ignoreCase = true)

        val out = mutableListOf<PlanDueReminder>()

        for (bill in bills) {
            val enabled = billReminderEnabled[bill.id] ?: true
            if (!enabled || PlanCalculations.isBillPaidInCycle(bill, nowMillis)) continue
            val daysUntil = daysUntilBillDue(bill, todayUtc) ?: continue
            if (daysUntil !in setOf(0, 1, 3)) continue

            val amountText = money.magnitude(bill.amount)
            val title = when (daysUntil) {
                0 -> if (en) "Bill due today" else "Tagihan jatuh tempo hari ini"
                1 -> if (en) "Bill due tomorrow" else "Tagihan jatuh tempo besok"
                else -> if (en) "Bill due in 3 days" else "Tagihan jatuh tempo dalam 3 hari"
            }
            val message = when (daysUntil) {
                0 -> if (en) "${bill.title} ($amountText) is due today." else "${bill.title} ($amountText) jatuh tempo hari ini."
                1 -> if (en) "${bill.title} ($amountText) is due tomorrow." else "${bill.title} ($amountText) jatuh tempo besok."
                else -> if (en) "${bill.title} ($amountText) is due in 3 days." else "${bill.title} ($amountText) jatuh tempo dalam 3 hari."
            }
            out += PlanDueReminder(
                notificationId = 10_000 + bill.id * 10 + daysUntil,
                dedupeKey = "plan_notified_bill_${bill.id}_${daysUntil}_$todayStamp",
                title = title,
                message = message,
            )
        }

        for (goal in goals) {
            val enabled = goalReminderEnabled[goal.id] ?: false
            if (!enabled) continue
            val collected = goalCollectedAmounts[goal.id] ?: goal.currentAmount.coerceAtLeast(0.0)
            val remaining = (goal.targetAmount - collected).coerceAtLeast(0.0)
            if (remaining <= 0.0) continue

            val targetUtc = goalTargetMillis[goal.id]
                ?: LedgerDatePickerUtils.parseExistingDateMillis(goal.targetDate, nowMillis)
                ?: continue
            val diffDays = ((targetUtc - todayUtc).toDouble() / DAY_MS).roundToInt()
            if (diffDays !in setOf(0, 1, 3)) continue

            val remText = money.magnitude(remaining)
            val title = when (diffDays) {
                0 -> if (en) "Saving goal target today" else "Target menabung hari ini"
                1 -> if (en) "Saving goal target tomorrow" else "Target menabung besok"
                else -> if (en) "Saving goal target in 3 days" else "Target menabung dalam 3 hari"
            }
            val message = if (en) {
                "${goal.title} still needs $remText to reach your goal."
            } else {
                "Target ${goal.title} masih kurang $remText untuk mencapai sasaran."
            }
            out += PlanDueReminder(
                notificationId = 20_000 + goal.id * 10 + diffDays,
                dedupeKey = "plan_notified_goal_${goal.id}_${diffDays}_$todayStamp",
                title = title,
                message = message,
            )
        }

        return out
    }

    private fun daysUntilBillDue(bill: RecurringBill, todayUtc: Long): Int? {
        val utc = TimeZone.getTimeZone("UTC")
        if (!bill.billingCycle.equals("Bulanan", ignoreCase = true)) {
            val parsedFull = LedgerDatePickerUtils.parseExistingDateMillis(bill.dueDate, todayUtc)
            if (parsedFull != null) {
                val diff = ((parsedFull - todayUtc).toDouble() / DAY_MS).roundToInt()
                if (diff in 0..3) return diff
            }
        }
        val day = PlanCalculations.extractDueDay(bill.dueDate) ?: return null
        val cal = Calendar.getInstance(utc).apply { timeInMillis = todayUtc }
        val maxThisMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val candidateDayThisMonth = day.coerceAtMost(maxThisMonth)
        val candidateThisMonth = LedgerDatePickerUtils.utcMidnight(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            candidateDayThisMonth,
        )
        val targetUtc = if (candidateThisMonth >= todayUtc) {
            candidateThisMonth
        } else {
            val nextMonth = Calendar.getInstance(utc).apply {
                timeInMillis = todayUtc
                add(Calendar.MONTH, 1)
            }
            val maxNext = nextMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
            LedgerDatePickerUtils.utcMidnight(
                nextMonth.get(Calendar.YEAR),
                nextMonth.get(Calendar.MONTH),
                day.coerceAtMost(maxNext),
            )
        }
        return ((targetUtc - todayUtc).toDouble() / DAY_MS).roundToInt()
    }

    suspend fun checkAndNotifyAll(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences("uangku_prefs", Context.MODE_PRIVATE)
            val language = AppLanguage.resolve(prefs, appContext)
            val currency = prefs.getString("selected_currency", "IDR") ?: "IDR"
            val rate = prefs.getFloat("usd_to_idr_rate", 16000f).toDouble()
            val money = MoneyFormat(currency, rate)

            val repo = FinanceRepository(AppDatabase.getDatabase(appContext).financeDao())
            val bills = repo.allRecurringBills.first()
            val goals = repo.allSavingGoals.first()
            val accounts = repo.allAccounts.first()
            val transactions = repo.allTransactions.first()
            val transfers = repo.allTransfers.first()
            val balances = AccountBalances.compute(accounts, transactions, transfers)

            val goalCollected = mutableMapOf<Int, Double>()
            val goalTargetMillis = mutableMapOf<Int, Long>()
            val goalEnabled = mutableMapOf<Int, Boolean>()
            for (g in goals) {
                val linkedId = prefs.getInt("saving_goal_account_${g.id}", -1).takeIf { it > 0 }
                goalCollected[g.id] = if (linkedId != null) {
                    (balances[linkedId] ?: 0.0).coerceAtLeast(0.0)
                } else {
                    g.currentAmount.coerceAtLeast(0.0)
                }
                val savedMillis = prefs.getLong(goalTargetMillisKey(g.id), -1L)
                if (savedMillis > 0L) goalTargetMillis[g.id] = savedMillis
                goalEnabled[g.id] = prefs.getBoolean(goalReminderEnabledKey(g.id), false)
            }

            val billEnabled = mutableMapOf<Int, Boolean>()
            for (b in bills) {
                billEnabled[b.id] = prefs.getBoolean(billReminderEnabledKey(b.id), true)
            }

            val due = evaluateReminders(
                bills = bills,
                goals = goals,
                goalCollectedAmounts = goalCollected,
                goalTargetMillis = goalTargetMillis,
                goalReminderEnabled = goalEnabled,
                billReminderEnabled = billEnabled,
                money = money,
                language = language,
                nowMillis = nowMillis,
            )

            for (item in due) {
                if (!prefs.getBoolean(item.dedupeKey, false)) {
                    postLocalNotification(appContext, language, item)
                    prefs.edit().putBoolean(item.dedupeKey, true).apply()
                }
            }
        }
    }

    private fun postLocalNotification(context: Context, language: String, reminder: PlanDueReminder) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                V3Strings.planNotificationChannelName(language),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = V3Strings.planNotificationChannelDesc(language)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("NAVIGATE_TO", "plan")
        }
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val pendingIntent = PendingIntent.getActivity(context, reminder.notificationId, intent, flags)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(reminder.title)
            .setContentText(reminder.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            manager.notify(reminder.notificationId, notification)
        }
    }
}
