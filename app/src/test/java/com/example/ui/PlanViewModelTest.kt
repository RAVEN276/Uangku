package com.example.ui

import android.app.Application
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.AccountBalances
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Aksi Rencana terhadap database Room sungguhan (di memori). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlanViewModelTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var vm: PlanViewModel

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        vm = PlanViewModel(app, db)
        runBlocking { db.financeDao().insertAccount(Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 1_000.0)) }
    }

    @After fun tearDown() = db.close()

    private val dao get() = db.financeDao()
    private fun goals() = runBlocking { dao.getAllSavingGoals().first() }
    private fun accounts() = runBlocking { dao.getAllAccounts().first() }
    private fun transactions() = runBlocking { dao.getAllTransactions().first() }
    private fun transfers() = runBlocking { dao.getAllTransfers().first() }
    private fun bills() = runBlocking { dao.getAllRecurringBills().first() }
    private fun balances() = AccountBalances.compute(accounts(), transactions(), transfers())

    /** Menunggu kerja di viewModelScope dan executor Room selesai. */
    private fun await(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("Timeout menunggu: $what")
    }

    private fun createGoal(alreadySaved: Double = 0.0): SavingGoal {
        vm.createGoal("Liburan", 5_000.0, "", alreadySaved)
        await("target dibuat") { goals().size == 1 }
        return goals().single()
    }

    @Test fun newGoalGetsItsOwnSavingsAccount() {
        val goal = createGoal(alreadySaved = 200.0)
        val account = accounts().single { it.id == goal.accountId }
        assertEquals("Liburan", account.name)
        assertEquals(AccountType.SAVINGS, account.type)
        assertEquals(200.0, balances()[account.id]!!, 0.0)
    }

    @Test fun depositAndWithdrawAreTransfersNotIncomeOrExpense() {
        val goal = createGoal()
        vm.deposit(goal, fromAccountId = 1, amount = 300.0, note = "Setor")
        await("setor") { transfers().size == 1 }
        vm.withdraw(goal, toAccountId = 1, amount = 100.0, note = "Tarik")
        await("tarik") { transfers().size == 2 }

        assertTrue(transactions().isEmpty())
        assertEquals(200.0, balances()[goal.accountId]!!, 0.0)
        assertEquals(800.0, balances()[1]!!, 0.0)
    }

    @Test fun deletingAnEmptyGoalArchivesItsAccountAndUndoRestoresBoth() {
        val goal = createGoal()
        vm.deleteGoal(goal)
        await("hapus") { goals().isEmpty() && accounts().single { it.id == goal.accountId }.isArchived }
        vm.restoreGoal(goal)
        await("pulihkan") { goals().size == 1 && !accounts().single { it.id == goal.accountId }.isArchived }
    }

    @Test fun deletingAGoalWithMoneyKeepsTheAccountVisible() {
        val goal = createGoal(alreadySaved = 50.0)
        vm.deleteGoal(goal)
        await("hapus") { goals().isEmpty() }
        assertEquals(false, accounts().single { it.id == goal.accountId }.isArchived)
    }

    @Test fun legacyGoalGetsAccountWithChosenOpeningBalance() {
        runBlocking { dao.insertSavingGoal(SavingGoal(title = "Motor", targetAmount = 900.0, currentAmount = 400.0, targetDate = "", category = "Lainnya")) }
        val legacy = goals().single()
        assertNull(legacy.accountId)
        vm.attachAccount(legacy, 250.0)
        await("rekening dibuat") { goals().single().accountId != null }
        assertEquals(250.0, balances()[goals().single().accountId]!!, 0.0)
        assertEquals(0.0, goals().single().currentAmount, 0.0)
    }

    @Test fun payingABillTwiceRecordsOneExpenseAndUndoRestoresIt() {
        runBlocking { dao.insertRecurringBill(RecurringBill(title = "Listrik", amount = 100.0, category = "Tagihan", billingCycle = "Bulanan", dueDate = "Tanggal 5")) }
        val bill = bills().single()

        var payment: BillPayment? = null
        var calls = 0
        vm.payBill(bill, 1, "Bayar tagihan: Listrik") { payment = it; calls++ }
        vm.payBill(bill, 1, "Bayar tagihan: Listrik") { calls++ }
        await("dibayar") { payment != null }
        await("antrean selesai") { transactions().size == 1 }
        Thread.sleep(100)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1, calls)
        assertEquals(1, transactions().size)
        assertEquals("EXPENSE", transactions().single().type)
        assertEquals(900.0, balances()[1]!!, 0.0)
        assertNotNull(payment)

        vm.undoPayment(payment!!)
        await("dibatalkan") { transactions().isEmpty() }
        assertEquals(0L, bills().single().lastClaimedTimestamp)
    }
}
