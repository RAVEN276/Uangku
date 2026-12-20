package com.example.domain

import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PlanRulesTest {
    private val zone = TimeZone.getTimeZone("Asia/Jakarta")

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12) = Calendar.getInstance(zone).apply {
        clear()
        set(year, month - 1, day, hour, 0)
    }.timeInMillis

    private val now = at(2026, 3, 10)

    private fun tx(amount: Double, ts: Long, category: String = "Makanan", type: String = "EXPENSE") =
        Transaction(title = "t", amount = amount, type = type, category = category, timestamp = ts)

    private val transactions = listOf(
        tx(100.0, at(2026, 3, 10)),
        tx(200.0, at(2026, 3, 2)),
        tx(400.0, at(2026, 3, 3), category = "Belanja"),
        tx(800.0, at(2026, 2, 28)),
        tx(1_600.0, at(2026, 3, 10), type = "INCOME"),
    )

    private fun spent(category: String) =
        PlanRules.budgetStatus(Budget(category, 1_000.0), transactions, now, zone).spent

    @Test fun budgetCountsOnlyExpensesInItsScope() {
        assertEquals(300.0, spent("Makanan"), 0.0)
        assertEquals(700.0, spent("ALL"), 0.0)
        assertEquals(100.0, spent("DAILY"), 0.0)
    }

    @Test fun nearStartsAtThresholdAndOverIsStrictlyAboveLimit() {
        fun status(spent: Double) = BudgetStatus(Budget("ALL", 1_000.0, 80), spent)
        assertFalse(status(799.0).near)
        assertTrue(status(800.0).near)
        assertTrue(status(1_000.0).near)
        assertFalse(status(1_000.0).over)
        assertTrue(status(1_001.0).over)
        assertFalse(status(1_001.0).near)
        assertEquals(1f, status(5_000.0).fraction, 0f)
        assertEquals(-4_000.0, status(5_000.0).left, 0.0)
    }

    @Test fun goalUsesAccountBalanceAndFallsBackToStoredAmount() {
        val goal = SavingGoal(1, "Liburan", 1_000.0, 250.0, "", "Lainnya", accountId = 7)
        assertEquals(900.0, PlanRules.goalStatus(goal, mapOf(7 to 900.0)).saved, 0.0)
        val legacy = PlanRules.goalStatus(goal.copy(accountId = null), mapOf(7 to 900.0))
        assertEquals(250.0, legacy.saved, 0.0)
        assertFalse(legacy.hasAccount)
        assertTrue(PlanRules.goalStatus(goal, mapOf(7 to 1_000.0)).reached)
    }

    private fun bill(cycle: String = "Bulanan", due: String = "Tanggal 5", paidAt: Long = 0) =
        RecurringBill(1, "Listrik", 100.0, "Tagihan", cycle, due, paidAt)

    private fun status(b: RecurringBill, at: Long = now) = PlanRules.billStatus(b, at, zone)

    @Test fun monthlyBillIsPaidOnlyWithinTheSameMonth() {
        assertTrue(status(bill(paidAt = at(2026, 3, 1))).paid)
        assertFalse(status(bill(paidAt = at(2026, 2, 28))).paid)
        assertFalse(status(bill(paidAt = at(2025, 3, 10))).paid)
        assertFalse(status(bill()).paid)
    }

    @Test fun weeklyAndYearlyUseTheirOwnPeriods() {
        // 10 Mar 2026 adalah Selasa; minggu dimulai Senin 9 Mar.
        assertTrue(status(bill("Mingguan", paidAt = at(2026, 3, 9))).paid)
        assertFalse(status(bill("Mingguan", paidAt = at(2026, 3, 8))).paid)
        assertTrue(status(bill("Tahunan", paidAt = at(2026, 1, 1))).paid)
        assertFalse(status(bill("Tahunan", paidAt = at(2025, 12, 31))).paid)
    }

    @Test fun overdueOnlyAfterTheDueDayOfAnUnpaidMonthlyBill() {
        assertTrue(status(bill(due = "Tanggal 5")).overdue)
        assertFalse(status(bill(due = "Tanggal 10")).overdue)
        assertFalse(status(bill(due = "Tanggal 5", paidAt = now)).overdue)
        assertFalse(status(bill("Mingguan", due = "Senin 5")).overdue)
        // Tanggal 31 di bulan 30 hari dianggap hari terakhir bulan itu.
        assertFalse(status(bill(due = "Tanggal 31"), at(2026, 4, 30)).overdue)
    }

    @Test fun dueDayRejectsTextWithoutAValidDay() {
        assertEquals(10, PlanRules.dueDay("Setiap tanggal 10"))
        assertNull(PlanRules.dueDay("Awal bulan"))
        assertNull(PlanRules.dueDay("Tanggal 45"))
    }

    @Test fun remindersSkipPaidAndNonMonthlyBills() {
        assertTrue(PlanRules.needsReminder(bill(), now, zone))
        assertFalse(PlanRules.needsReminder(bill(paidAt = now), now, zone))
        assertFalse(PlanRules.needsReminder(bill("Tahunan", due = "17 Agustus"), now, zone))
        assertFalse(PlanRules.needsReminder(bill("Mingguan"), now, zone))
    }
}
