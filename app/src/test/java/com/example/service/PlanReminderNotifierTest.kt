package com.example.service

import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.MoneyFormat
import com.example.ui.PlanCalculations
import com.example.ui.design.LedgerDatePickerUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PlanReminderNotifierTest {

    private val money = MoneyFormat("IDR", 16_000.0)

    @Test
    fun datePickerUtilsFormatAndParseRoundTripCleanly() {
        val utcMillis = LedgerDatePickerUtils.utcMidnight(2026, Calendar.DECEMBER, 18)
        assertEquals(18, LedgerDatePickerUtils.dayOfMonthUtc(utcMillis))
        val formattedId = LedgerDatePickerUtils.formatPickedDate(utcMillis, "id")
        val parsedBack = LedgerDatePickerUtils.parseExistingDateMillis(formattedId)
        assertEquals(utcMillis, parsedBack)

        assertEquals(formattedId, LedgerDatePickerUtils.formatBillDueDate(utcMillis, "Bulanan", "id"))
        assertEquals(formattedId, LedgerDatePickerUtils.formatBillDueDate(utcMillis, "Tahunan", "id"))
        assertEquals("1 Jan 2027", LedgerDatePickerUtils.resolveBillDisplayDate("Tanggal 1", "Bulanan", false, "id", utcMillis))
        assertEquals("28 Des 2026", LedgerDatePickerUtils.resolveBillDisplayDate("Tanggal 28", "Bulanan", false, "id", utcMillis))
        assertEquals("28 Jan 2027", LedgerDatePickerUtils.resolveBillDisplayDate("Tanggal 28", "Bulanan", true, "id", utcMillis))
        assertEquals(18, PlanCalculations.extractDueDay("Tanggal 18"))
        assertEquals(18, PlanCalculations.extractDueDay("18 Des 2026"))
        assertNull(PlanCalculations.extractDueDay("Tanpa tanggal"))
    }

    @Test
    fun evaluateRemindersCoversUnpaidBillsAndSavingGoalsByContext() {
        val today = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.MAY, 15, 9, 0, 0)
        }.timeInMillis
        val todayMidnight = LedgerDatePickerUtils.utcMidnight(2026, Calendar.MAY, 15)
        val tomorrowMidnight = LedgerDatePickerUtils.utcMidnight(2026, Calendar.MAY, 16)
        val inThreeDaysMidnight = LedgerDatePickerUtils.utcMidnight(2026, Calendar.MAY, 18)

        val bills = listOf(
            RecurringBill(1, "Listrik", 250_000.0, "Tagihan", "Bulanan", "Tanggal 16", 0L),
            RecurringBill(2, "Sudah Bayar", 100_000.0, "Tagihan", "Bulanan", "Tanggal 15", today),
            RecurringBill(3, "Notif Mati", 150_000.0, "Tagihan", "Bulanan", "Tanggal 15", 0L),
        )
        val goals = listOf(
            SavingGoal(10, "Dana Darurat", 5_000_000.0, 2_000_000.0, "18 Mei 2026", "Dana Darurat"),
            SavingGoal(11, "Target Tercapai", 1_000_000.0, 1_000_000.0, "15 Mei 2026", "Lainnya"),
            SavingGoal(12, "Tanpa Notif", 1_000_000.0, 100_000.0, "16 Mei 2026", "Lainnya"),
        )

        val due = PlanReminderNotifier.evaluateReminders(
            bills = bills,
            goals = goals,
            goalCollectedAmounts = mapOf(10 to 2_000_000.0, 11 to 1_000_000.0, 12 to 100_000.0),
            goalTargetMillis = mapOf(
                10 to inThreeDaysMidnight,
                11 to todayMidnight,
                12 to tomorrowMidnight,
            ),
            goalReminderEnabled = mapOf(10 to true, 11 to true, 12 to false),
            billReminderEnabled = mapOf(1 to true, 2 to true, 3 to false),
            money = money,
            language = "id",
            nowMillis = today,
        )

        assertEquals(2, due.size)
        assertTrue(due.any { it.title == "Tagihan jatuh tempo besok" && it.message.contains("Listrik") })
        assertTrue(due.any { it.title == "Target menabung dalam 3 hari" && it.message.contains("Dana Darurat") })
    }
}
