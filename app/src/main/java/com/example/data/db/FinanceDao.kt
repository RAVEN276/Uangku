package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Account
import com.example.data.model.PendingEvent
import com.example.data.model.Transfer
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.SavingGoal
import com.example.data.model.RecurringBill
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsList(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    suspend fun getTransactionsInTimeRange(startTime: Long, endTime: Long): List<Transaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionReturningId(transaction: Transaction): Long

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    // Transaksi contoh dari simulasi "koneksi bank" versi lama. Fitur itu sudah dibuang.
    @Query("DELETE FROM transactions WHERE bankSource LIKE '% Sandbox'")
    suspend fun deleteSandboxTransactions()

    // --- Budgets ---
    @Query("SELECT * FROM budgets")
    fun getAllBudgets(): Flow<List<Budget>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsList(): List<Budget>

    @Query("SELECT * FROM budgets WHERE category = :category LIMIT 1")
    suspend fun getBudgetByCategory(category: String): Budget?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget)

    @Delete
    suspend fun deleteBudget(budget: Budget)

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    // --- Accounts ---
    @Query("SELECT * FROM accounts ORDER BY id")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY id")
    suspend fun getAllAccountsList(): List<Account>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account): Long

    @Update
    suspend fun updateAccount(account: Account)

    @Query("DELETE FROM accounts")
    suspend fun clearAllAccounts()

    // --- Transfers ---
    @Query("SELECT * FROM transfers ORDER BY timestamp DESC")
    fun getAllTransfers(): Flow<List<Transfer>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: Transfer)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransferReturningId(transfer: Transfer): Long

    @Delete
    suspend fun deleteTransfer(transfer: Transfer)

    @Query("DELETE FROM transfers")
    suspend fun clearAllTransfers()

    // --- Pending notification events ---
    @Query("SELECT * FROM pending_events WHERE status = 'OPEN' ORDER BY postTime DESC")
    fun getOpenPendingEvents(): Flow<List<PendingEvent>>

    @Query("SELECT * FROM pending_events WHERE status = 'OPEN' ORDER BY postTime DESC")
    suspend fun getOpenPendingEventsList(): List<PendingEvent>

    @Query("SELECT * FROM pending_events WHERE status = 'DISMISSED' ORDER BY postTime DESC")
    fun getDismissedPendingEvents(): Flow<List<PendingEvent>>

    @Query("DELETE FROM pending_events WHERE status = 'DISMISSED' AND postTime < :cutoffTime")
    suspend fun deleteExpiredDismissedPendingEvents(cutoffTime: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingEvent(event: PendingEvent): Long

    @Update
    suspend fun updatePendingEvent(event: PendingEvent)

    @Query("DELETE FROM pending_events")
    suspend fun clearAllPendingEvents()

    // --- Saving Goals ---
    @Query("SELECT * FROM saving_goals")
    fun getAllSavingGoals(): Flow<List<SavingGoal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingGoal(goal: SavingGoal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingGoalReturningId(goal: SavingGoal): Long

    @Update
    suspend fun updateSavingGoal(goal: SavingGoal)

    @Delete
    suspend fun deleteSavingGoal(goal: SavingGoal)

    @Query("DELETE FROM saving_goals")
    suspend fun clearAllSavingGoals()

    // --- Recurring Bills ---
    @Query("SELECT * FROM recurring_bills")
    fun getAllRecurringBills(): Flow<List<RecurringBill>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringBill(bill: RecurringBill)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringBillReturningId(bill: RecurringBill): Long

    @Update
    suspend fun updateRecurringBill(bill: RecurringBill)

    @Delete
    suspend fun deleteRecurringBill(bill: RecurringBill)

    @Query("DELETE FROM recurring_bills")
    suspend fun clearAllRecurringBills()
}
