package com.example.domain

import com.example.data.model.Budget
import com.example.data.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReportAnalyticsTest {
    private val wib: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

    private fun ts(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(wib).apply {
            set(year, monthZeroBased, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val now = ts(2026, Calendar.MARCH, 15, 14)

    @Test
    fun computeReportSnapshotBucketsFourMonthsChronologicallyAndSummarizesCurrentMonth() {
        val txs = listOf(
            Transaction(id = 1, title = "Gaji Des", amount = 3_000_000.0, type = "INCOME", category = "Gaji", timestamp = ts(2025, Calendar.DECEMBER, 25)),
            Transaction(id = 2, title = "Kopi Jan", amount = 200_000.0, type = "EXPENSE", category = "Makanan", timestamp = ts(2026, Calendar.JANUARY, 10)),
            Transaction(id = 3, title = "Tiket Feb", amount = 800_000.0, type = "EXPENSE", category = "Transportasi", timestamp = ts(2026, Calendar.FEBRUARY, 14)),
            Transaction(id = 4, title = "Gaji Mar", amount = 5_000_000.0, type = "INCOME", category = "Gaji", timestamp = ts(2026, Calendar.MARCH, 1)),
            Transaction(id = 5, title = "Nasi uduk", amount = 300_000.0, type = "EXPENSE", category = "Makanan", timestamp = ts(2026, Calendar.MARCH, 5)),
            Transaction(id = 6, title = "Listrik", amount = 200_000.0, type = "EXPENSE", category = "Tagihan", timestamp = ts(2026, Calendar.MARCH, 8)),
            // Transaksi di luar jendela 4 bulan tidak masuk grafik 4 bulan.
            Transaction(id = 7, title = "Lama Nov", amount = 900_000.0, type = "EXPENSE", category = "Belanja", timestamp = ts(2025, Calendar.NOVEMBER, 10)),
        )

        val snap = ReportAnalytics.computeReportSnapshot(
            transactions = txs,
            userName = "Budi",
            currency = "IDR",
            usdToIdr = 16_000.0,
            language = "id",
            now = now,
            zone = wib,
        )

        assertTrue(snap.hasAnyTransactions)
        assertEquals("Maret 2026", snap.currentMonthLabel)
        assertEquals(5_000_000.0, snap.monthIncome, 0.0)
        assertEquals(500_000.0, snap.monthExpense, 0.0)
        assertEquals(4_500_000.0, snap.monthNet, 0.0)
        assertEquals(90.0, snap.savingsRatePercent!!, 0.01)

        assertEquals(listOf("Des", "Jan", "Feb", "Mar"), snap.fourMonths.map { it.shortLabel })
        assertEquals(3_000_000.0, snap.fourMonths[0].income, 0.0)
        assertEquals(200_000.0, snap.fourMonths[1].expense, 0.0)
        assertEquals(800_000.0, snap.fourMonths[2].expense, 0.0)
        assertEquals(500_000.0, snap.fourMonths[3].expense, 0.0)
        assertEquals("Feb", snap.highestExpenseMonth?.shortLabel)
        assertEquals(375_000.0, snap.averageFourMonthExpense, 0.0)
        assertEquals(2_000_000.0, snap.averageFourMonthIncome, 0.0)

        assertEquals(2, snap.categories.size)
        assertEquals("Makanan", snap.topCategory?.category)
        assertEquals(60.0, snap.topCategory?.sharePercent ?: 0.0, 0.01)
    }

    @Test
    fun emptyTransactionsProducesHonestEmptySnapshot() {
        val snap = ReportAnalytics.computeReportSnapshot(
            transactions = emptyList(),
            userName = "Budi",
            currency = "IDR",
            usdToIdr = 16_000.0,
            language = "id",
            now = now,
            zone = wib,
        )

        assertFalse(snap.hasAnyTransactions)
        assertEquals(0.0, snap.monthIncome, 0.0)
        assertEquals(0.0, snap.monthExpense, 0.0)
        assertNull(snap.savingsRatePercent)
        assertNull(snap.highestExpenseMonth)
        assertTrue(snap.categories.isEmpty())
        assertEquals(0.0, snap.forecastNext7DaysExpense, 0.0)
    }

    @Test
    fun budgetWarningDetectsThresholdAndPrioritizesExceededBudget() {
        val txs = listOf(
            Transaction(id = 1, title = "Makan siang", amount = 420_000.0, type = "EXPENSE", category = "Makanan", timestamp = ts(2026, Calendar.MARCH, 15, 11)),
            Transaction(id = 2, title = "Belanja", amount = 150_000.0, type = "EXPENSE", category = "Belanja", timestamp = ts(2026, Calendar.MARCH, 2, 10)),
            Transaction(id = 3, title = "Gaji", amount = 5_000_000.0, type = "INCOME", category = "Gaji", timestamp = ts(2026, Calendar.MARCH, 1, 9)),
        )
        val budgets = listOf(
            Budget(category = "ALL", limitAmount = 600_000.0, alertThresholdPercent = 80), // 570k / 600k = 95%
            Budget(category = "Makanan", limitAmount = 400_000.0, alertThresholdPercent = 80), // 420k / 400k = 105% (exceeded)
        )

        val warning = ReportAnalytics.computeBudgetWarning(txs, budgets, now, wib)
        assertNotNull(warning)
        assertEquals("Makanan", warning?.category)
        assertTrue(warning?.exceeded == true)
        assertEquals(105, warning?.percent)
    }

    @Test
    fun budgetWarningReturnsNullWhenUnderThreshold() {
        val txs = listOf(
            Transaction(id = 1, title = "Sarapan", amount = 25_000.0, type = "EXPENSE", category = "Makanan", timestamp = ts(2026, Calendar.MARCH, 15, 8)),
        )
        val budgets = listOf(
            Budget(category = "ALL", limitAmount = 1_000_000.0, alertThresholdPercent = 80),
            Budget(category = "DAILY", limitAmount = 100_000.0, alertThresholdPercent = 80),
        )

        assertNull(ReportAnalytics.computeBudgetWarning(txs, budgets, now, wib))
    }
}
