package com.example.ui

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.BackupSettings
import com.example.domain.FullBackupCodec
import com.example.domain.FullBackupData
import com.example.service.PlanReminderNotifier
import com.example.service.TransactionNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsViewModelRestoreTest {

    private lateinit var app: Application
    private lateinit var viewModel: SettingsViewModel
    private lateinit var prefs: android.content.SharedPreferences

    @Before
    fun setUp() = runBlocking(Dispatchers.IO) {
        app = ApplicationProvider.getApplicationContext()
        prefs = app.getSharedPreferences("uangku_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        AppDatabase.getDatabase(app).clearAllTables()
        viewModel = SettingsViewModel(app)
    }

    @After
    fun tearDown() = runBlocking(Dispatchers.IO) {
        prefs.edit().clear().commit()
        AppDatabase.getDatabase(app).clearAllTables()
    }

    @Test
    fun restoringV2BackupWithoutSettingsClearsStaleGoalAndBillPrefs() = runBlocking(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(app).financeDao()
        dao.insertSavingGoal(
            SavingGoal(id = 1, title = "Dana Lama", targetAmount = 1_000_000.0, currentAmount = 0.0, targetDate = "", category = "Lainnya")
        )
        dao.insertRecurringBill(
            RecurringBill(id = 2, title = "Tagihan Lama", amount = 50_000.0, category = "Lainnya", billingCycle = "Bulanan", dueDate = "5", lastClaimedTimestamp = 0L)
        )

        prefs.edit()
            .putInt("saving_goal_account_1", 9)
            .putLong(PlanReminderNotifier.goalTargetMillisKey(1), 1_800_000_000_000L)
            .putBoolean(PlanReminderNotifier.goalReminderEnabledKey(1), true)
            .putBoolean(PlanReminderNotifier.billReminderEnabledKey(2), false)
            .putInt("saving_goal_account_99", 7)
            .commit()

        val v2JsonWithoutSettings = """
            {
              "app": "uangku",
              "backupVersion": 2,
              "transactions": [],
              "accounts": [{"id": 1, "name": "Dompet", "type": "CASH", "providerKey": null, "initialBalance": 0.0, "isArchived": false}],
              "transfers": [],
              "budgets": [],
              "savingGoals": [{"id": 1, "title": "Dana Baru", "targetAmount": 500000.0, "currentAmount": 0.0, "targetDate": "", "category": "Lainnya"}],
              "recurringBills": [{"id": 2, "title": "Internet", "amount": 250000.0, "category": "Lainnya", "billingCycle": "Bulanan", "dueDate": "10", "lastClaimedTimestamp": 0}]
            }
        """.trimIndent()

        val summary = viewModel.restoreFromJsonText(v2JsonWithoutSettings)
        assertEquals(null, summary.settings)
        assertFalse(prefs.contains("saving_goal_account_1"))
        assertFalse(prefs.contains(PlanReminderNotifier.goalTargetMillisKey(1)))
        assertFalse(prefs.contains(PlanReminderNotifier.goalReminderEnabledKey(1)))
        assertFalse(prefs.contains(PlanReminderNotifier.billReminderEnabledKey(2)))
        assertFalse(prefs.contains("saving_goal_account_99"))
    }

    @Test
    fun restoringV3BackupAppliesNotificationToggleSettings() = runBlocking(Dispatchers.IO) {
        val json = FullBackupCodec.encode(
            FullBackupData(
                accounts = emptyList(),
                transfers = emptyList(),
                transactions = emptyList(),
                budgets = emptyList(),
                goals = emptyList(),
                bills = emptyList(),
                settings = BackupSettings(
                    autoRecordNotificationEnabled = false,
                    reviewNotificationEnabled = false,
                ),
            )
        )

        viewModel.restoreFromJsonText(json)
        assertFalse(TransactionNotifier.isAutoRecordEnabled(prefs))
        assertFalse(TransactionNotifier.isReviewEnabled(prefs))
        assertFalse(viewModel.autoRecordNotificationEnabled.value)
        assertFalse(viewModel.reviewNotificationEnabled.value)
    }

    @Test
    fun restoringV1BackupWithoutAccountsOrSettingsClearsStalePrefs() = runBlocking(Dispatchers.IO) {
        prefs.edit()
            .putInt("saving_goal_account_5", 3)
            .putBoolean(PlanReminderNotifier.billReminderEnabledKey(8), false)
            .commit()

        val v1Json = """
            {
              "app": "uangku",
              "backupVersion": 1,
              "transactions": [],
              "budgets": [],
              "savingGoals": [],
              "recurringBills": []
            }
        """.trimIndent()

        viewModel.restoreFromJsonText(v1Json)
        assertFalse(prefs.contains("saving_goal_account_5"))
        assertFalse(prefs.contains(PlanReminderNotifier.billReminderEnabledKey(8)))
        assertTrue(TransactionNotifier.isAutoRecordEnabled(prefs))
    }
}
