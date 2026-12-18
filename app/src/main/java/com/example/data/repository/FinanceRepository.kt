package com.example.data.repository

import com.example.data.db.FinanceDao
import com.example.data.model.Account
import com.example.data.model.PendingEvent
import com.example.data.model.Transfer
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.SavingGoal
import com.example.data.model.RecurringBill
import kotlinx.coroutines.flow.Flow

class FinanceRepository(private val financeDao: FinanceDao) {

    val allTransactions: Flow<List<Transaction>> = financeDao.getAllTransactions()
    val allBudgets: Flow<List<Budget>> = financeDao.getAllBudgets()
    val allAccounts: Flow<List<Account>> = financeDao.getAllAccounts()
    val allTransfers: Flow<List<Transfer>> = financeDao.getAllTransfers()
    val openPendingEvents: Flow<List<PendingEvent>> = financeDao.getOpenPendingEvents()
    val dismissedPendingEvents: Flow<List<PendingEvent>> = financeDao.getDismissedPendingEvents()
    val allSavingGoals: Flow<List<SavingGoal>> = financeDao.getAllSavingGoals()
    val allRecurringBills: Flow<List<RecurringBill>> = financeDao.getAllRecurringBills()

    suspend fun insertTransaction(transaction: Transaction) {
        financeDao.insertTransaction(transaction)
    }

    suspend fun insertTransactionReturningId(transaction: Transaction): Long =
        financeDao.insertTransactionReturningId(transaction)

    suspend fun deleteTransaction(transaction: Transaction) {
        financeDao.deleteTransaction(transaction)
    }

    suspend fun clearAllTransactions() {
        financeDao.clearAllTransactions()
    }

    /** Hapus sisa transaksi simulasi bank lama bertanda "... Sandbox". Tabel bank_connections sudah dihapus di MIGRATION_2_3. */
    suspend fun purgeSandboxBankData() {
        financeDao.deleteSandboxTransactions()
    }

    suspend fun getBudgetByCategory(category: String): Budget? {
        return financeDao.getBudgetByCategory(category)
    }

    suspend fun insertBudget(budget: Budget) {
        financeDao.insertBudget(budget)
    }

    suspend fun deleteBudget(budget: Budget) {
        financeDao.deleteBudget(budget)
    }

    suspend fun clearBudgets() {
        financeDao.clearBudgets()
    }

    // --- Accounts ---
    suspend fun getAccounts(): List<Account> = financeDao.getAllAccountsList()

    suspend fun insertAccount(account: Account): Long = financeDao.insertAccount(account)

    suspend fun updateAccount(account: Account) {
        financeDao.updateAccount(account)
    }

    suspend fun clearAllAccounts() {
        financeDao.clearAllAccounts()
    }

    // --- Transfers ---
    suspend fun insertTransfer(transfer: Transfer) {
        financeDao.insertTransfer(transfer)
    }

    suspend fun insertTransferReturningId(transfer: Transfer): Long =
        financeDao.insertTransferReturningId(transfer)

    suspend fun deleteTransfer(transfer: Transfer) {
        financeDao.deleteTransfer(transfer)
    }

    suspend fun clearAllTransfers() {
        financeDao.clearAllTransfers()
    }

    // --- Pending notification events ---
    suspend fun getOpenPendingEventsList(): List<PendingEvent> = financeDao.getOpenPendingEventsList()

    suspend fun getTransactionsInTimeRange(startTime: Long, endTime: Long): List<Transaction> =
        financeDao.getTransactionsInTimeRange(startTime, endTime)

    suspend fun insertPendingEvent(event: PendingEvent): Long = financeDao.insertPendingEvent(event)

    suspend fun updatePendingEvent(event: PendingEvent) {
        financeDao.updatePendingEvent(event)
    }

    suspend fun clearAllPendingEvents() {
        financeDao.clearAllPendingEvents()
    }

    suspend fun pruneExpiredDismissedEvents(cutoffTime: Long) {
        financeDao.deleteExpiredDismissedPendingEvents(cutoffTime)
    }

    // --- Saving Goals ---
    suspend fun insertSavingGoal(goal: SavingGoal) {
        financeDao.insertSavingGoal(goal)
    }

    suspend fun insertSavingGoalReturningId(goal: SavingGoal): Long =
        financeDao.insertSavingGoalReturningId(goal)

    suspend fun updateSavingGoal(goal: SavingGoal) {
        financeDao.updateSavingGoal(goal)
    }

    suspend fun deleteSavingGoal(goal: SavingGoal) {
        financeDao.deleteSavingGoal(goal)
    }

    suspend fun clearAllSavingGoals() {
        financeDao.clearAllSavingGoals()
    }

    // --- Recurring Bills ---
    suspend fun insertRecurringBill(bill: RecurringBill) {
        financeDao.insertRecurringBill(bill)
    }

    suspend fun insertRecurringBillReturningId(bill: RecurringBill): Long =
        financeDao.insertRecurringBillReturningId(bill)

    suspend fun updateRecurringBill(bill: RecurringBill) {
        financeDao.updateRecurringBill(bill)
    }

    suspend fun deleteRecurringBill(bill: RecurringBill) {
        financeDao.deleteRecurringBill(bill)
    }

    suspend fun clearAllRecurringBills() {
        financeDao.clearAllRecurringBills()
    }

    // Prepopulate database with realistic dummy/seed data for a polished first use
    suspend fun prepopulateSeedDataIfNeeded() {
        // We will do a seed check inside the ViewModel or inside DB initialization
    }
}
