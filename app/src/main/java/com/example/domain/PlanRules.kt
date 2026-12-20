package com.example.domain

import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.data.model.Transaction
import java.util.Calendar
import java.util.TimeZone

data class BudgetStatus(val budget: Budget, val spent: Double) {
    val over: Boolean get() = spent > budget.limitAmount
    val left: Double get() = budget.limitAmount - spent
    /** Sudah menyentuh ambang peringatan tetapi belum lewat batas. */
    val near: Boolean
        get() = !over && budget.limitAmount > 0 && spent * 100 >= budget.limitAmount * budget.alertThresholdPercent
    val fraction: Float
        get() = if (budget.limitAmount <= 0) 0f else (spent / budget.limitAmount).coerceIn(0.0, 1.0).toFloat()
}

data class GoalStatus(val goal: SavingGoal, val saved: Double, val hasAccount: Boolean) {
    val left: Double get() = (goal.targetAmount - saved).coerceAtLeast(0.0)
    val reached: Boolean get() = goal.targetAmount > 0 && saved >= goal.targetAmount
    val fraction: Float
        get() = if (goal.targetAmount <= 0) 0f else (saved / goal.targetAmount).coerceIn(0.0, 1.0).toFloat()
}

data class BillStatus(val bill: RecurringBill, val paid: Boolean, val overdue: Boolean)

/** Aturan Rencana. Tanpa dependensi Android supaya bisa diuji langsung. */
object PlanRules {
    const val MONTHLY = "Bulanan"
    const val WEEKLY = "Mingguan"
    const val YEARLY = "Tahunan"

    private fun calendar(time: Long, zone: TimeZone) = Calendar.getInstance(zone).apply {
        firstDayOfWeek = Calendar.MONDAY
        minimalDaysInFirstWeek = 4
        timeInMillis = time
    }

    private fun sameMonth(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.MONTH) == b.get(Calendar.MONTH)

    /**
     * Pengeluaran yang dihitung untuk satu anggaran: "ALL" sebulan penuh, "DAILY" hari ini,
     * selain itu kategori yang sama pada bulan berjalan. Transfer tidak pernah dihitung.
     */
    fun budgetStatus(
        budget: Budget,
        transactions: List<Transaction>,
        now: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): BudgetStatus {
        val current = calendar(now, zone)
        val (dayStart, dayEnd) = LedgerEntries.dayRange(now, zone)
        val spent = transactions.asSequence()
            .filter { it.type == "EXPENSE" && it.amount > 0 }
            .filter {
                when (budget.category) {
                    "DAILY" -> it.timestamp >= dayStart && it.timestamp < dayEnd
                    "ALL" -> sameMonth(calendar(it.timestamp, zone), current)
                    else -> it.category == budget.category && sameMonth(calendar(it.timestamp, zone), current)
                }
            }
            .sumOf { it.amount }
        return BudgetStatus(budget, spent)
    }

    /** Terkumpul = saldo rekening target; target lama tanpa rekening memakai angka tersimpan. */
    fun goalStatus(goal: SavingGoal, balances: Map<Int, Double>): GoalStatus {
        val balance = goal.accountId?.let { balances[it] }
        return GoalStatus(goal, balance ?: goal.currentAmount, hasAccount = balance != null)
    }

    /** Tanggal jatuh tempo bulanan dari teks seperti "Tanggal 10", atau null bila tidak ada angka yang sah. */
    fun dueDay(dueDate: String): Int? =
        Regex("\\d+").find(dueDate)?.value?.toIntOrNull()?.takeIf { it in 1..31 }

    fun billStatus(bill: RecurringBill, now: Long, zone: TimeZone = TimeZone.getDefault()): BillStatus {
        val current = calendar(now, zone)
        val paid = bill.lastClaimedTimestamp > 0 && calendar(bill.lastClaimedTimestamp, zone).let { last ->
            when (bill.billingCycle) {
                WEEKLY -> last.weekYear == current.weekYear &&
                    last.get(Calendar.WEEK_OF_YEAR) == current.get(Calendar.WEEK_OF_YEAR)
                YEARLY -> last.get(Calendar.YEAR) == current.get(Calendar.YEAR)
                else -> sameMonth(last, current)
            }
        }
        // Lewat tempo hanya dinilai untuk tagihan bulanan: hanya itu yang punya tanggal terstruktur.
        val day = if (bill.billingCycle == MONTHLY) dueDay(bill.dueDate) else null
        val overdue = !paid && day != null &&
            current.get(Calendar.DAY_OF_MONTH) > minOf(day, current.getActualMaximum(Calendar.DAY_OF_MONTH))
        return BillStatus(bill, paid, overdue)
    }

    /**
     * Pengingat hanya untuk tagihan bulanan yang belum dibayar bulan ini. Siklus lain tidak punya
     * tanggal terstruktur, jadi angka di teksnya tidak boleh dibaca sebagai tanggal bulanan.
     */
    fun needsReminder(bill: RecurringBill, now: Long, zone: TimeZone = TimeZone.getDefault()): Boolean =
        bill.billingCycle == MONTHLY && !billStatus(bill, now, zone).paid
}
