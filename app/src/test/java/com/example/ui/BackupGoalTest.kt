package com.example.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.SavingGoal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupGoalTest {

    @Test
    fun `backup keeps the link between a goal and its account`() = runBlocking<Unit> {
        val app: Application = ApplicationProvider.getApplicationContext()
        val dao = AppDatabase.getDatabase(app).financeDao()
        dao.insertSavingGoal(SavingGoal(id = 1, title = "Liburan", targetAmount = 900.0, currentAmount = 0.0, targetDate = "", category = "Lainnya", accountId = 7))
        dao.insertSavingGoal(SavingGoal(id = 2, title = "Lama", targetAmount = 500.0, currentAmount = 100.0, targetDate = "", category = "Lainnya"))

        val vm = FinanceViewModel(app)
        val restored = vm.parseBackup(vm.buildBackupJson()).goals.associateBy { it.id }

        assertEquals(7, restored[1]?.accountId)
        assertNull(restored[2]?.accountId)
    }
}
