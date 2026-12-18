package com.example.domain

import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.service.LocalFinanceMLEngine
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

/** Ringkasan satu bulan untuk perbandingan 4 bulan. Transfer tidak pernah dihitung. */
data class MonthComparison(
    val year: Int,
    val month: Int,
    val shortLabel: String,
    val fullLabel: String,
    val income: Double,
    val expense: Double,
    val topCategory: String?,
    val topCategoryAmount: Double,
)

/** Porsi pengeluaran satu kategori pada bulan berjalan. */
data class CategoryShare(
    val category: String,
    val amount: Double,
    val sharePercent: Double,
)

/** Data lengkap untuk layar Laporan. Seluruh nilai berasal dari [Transaction]; [Transfer] dikecualikan. */
data class ReportSnapshot(
    val currentMonthLabel: String,
    val monthIncome: Double,
    val monthExpense: Double,
    val monthNet: Double,
    val savingsRatePercent: Double?,
    val fourMonths: List<MonthComparison>,
    val averageFourMonthIncome: Double,
    val averageFourMonthExpense: Double,
    val highestExpenseMonth: MonthComparison?,
    val categories: List<CategoryShare>,
    val topCategory: CategoryShare?,
    val forecastNext7DaysExpense: Double,
    val dailyBurnRate: Double,
    val healthScore: Int,
    val hasAnyTransactions: Boolean,
)

/** Peringatan satu baris di Beranda ketika pemakaian anggaran mencapai ambang batas. */
data class BudgetWarning(
    val category: String,
    val spent: Double,
    val limit: Double,
    val percent: Int,
    val thresholdPercent: Int,
    val exceeded: Boolean,
)

object ReportAnalytics {
    private val MONTHS_SHORT_ID = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val MONTHS_SHORT_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val MONTHS_FULL_ID = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )
    private val MONTHS_FULL_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    fun computeReportSnapshot(
        transactions: List<Transaction>,
        userName: String,
        currency: String,
        usdToIdr: Double,
        language: String,
        now: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): ReportSnapshot {
        val valid = transactions.filter { it.amount > 0.0 && !it.amount.isNaN() && !it.amount.isInfinite() }
        val english = language == "en"
        val shortNames = if (english) MONTHS_SHORT_EN else MONTHS_SHORT_ID
        val fullNames = if (english) MONTHS_FULL_EN else MONTHS_FULL_ID

        val nowCal = Calendar.getInstance(zone).apply { timeInMillis = now }
        val currYear = nowCal.get(Calendar.YEAR)
        val currMonth = nowCal.get(Calendar.MONTH)
        val currentMonthLabel = "${fullNames[currMonth]} $currYear"

        // Urutan kronologis 4 bulan: dari 3 bulan lalu sampai bulan ini.
        val fourMonths = (3 downTo 0).map { offset ->
            val cal = Calendar.getInstance(zone).apply {
                timeInMillis = now
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val monthTxs = valid.filter { tx ->
                val txCal = Calendar.getInstance(zone).apply { timeInMillis = tx.timestamp }
                txCal.get(Calendar.YEAR) == y && txCal.get(Calendar.MONTH) == m
            }
            val income = monthTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val expenses = monthTxs.filter { it.type == "EXPENSE" }
            val expense = expenses.sumOf { it.amount }
            val topCat = expenses
                .groupBy { it.category.ifBlank { "Lainnya" } }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .maxByOrNull { it.value }

            MonthComparison(
                year = y,
                month = m,
                shortLabel = shortNames[m],
                fullLabel = "${fullNames[m]} $y",
                income = income,
                expense = expense,
                topCategory = topCat?.key,
                topCategoryAmount = topCat?.value ?: 0.0,
            )
        }

        val currentBucket = fourMonths.last()
        val monthIncome = currentBucket.income
        val monthExpense = currentBucket.expense
        val monthNet = monthIncome - monthExpense
        val savingsRate = if (monthIncome > 0.0) {
            ((monthIncome - monthExpense) / monthIncome) * 100.0
        } else null

        val avgIncome = fourMonths.sumOf { it.income } / 4.0
        val avgExpense = fourMonths.sumOf { it.expense } / 4.0
        val highestExpense = fourMonths.filter { it.expense > 0.0 }.maxByOrNull { it.expense }

        val currentMonthExpenses = valid.filter { tx ->
            if (tx.type != "EXPENSE") return@filter false
            val txCal = Calendar.getInstance(zone).apply { timeInMillis = tx.timestamp }
            txCal.get(Calendar.YEAR) == currYear && txCal.get(Calendar.MONTH) == currMonth
        }
        val categories = currentMonthExpenses
            .groupBy { it.category.ifBlank { "Lainnya" } }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                val pct = if (monthExpense > 0.0) (sum / monthExpense) * 100.0 else 0.0
                CategoryShare(category = cat, amount = sum, sharePercent = pct)
            }
            .sortedByDescending { it.amount }

        val insight = if (valid.isNotEmpty()) {
            LocalFinanceMLEngine.analyzeTransactions(
                transactions = valid,
                userName = userName,
                currency = currency,
                exchangeRate = usdToIdr,
                lang = language,
            )
        } else null

        return ReportSnapshot(
            currentMonthLabel = currentMonthLabel,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            monthNet = monthNet,
            savingsRatePercent = savingsRate,
            fourMonths = fourMonths,
            averageFourMonthIncome = avgIncome,
            averageFourMonthExpense = avgExpense,
            highestExpenseMonth = highestExpense,
            categories = categories,
            topCategory = categories.firstOrNull(),
            forecastNext7DaysExpense = insight?.forecastedNextWeek ?: 0.0,
            dailyBurnRate = insight?.dailyBurnRate ?: 0.0,
            healthScore = insight?.financialHealthScore ?: 100,
            hasAnyTransactions = valid.isNotEmpty(),
        )
    }

    fun computeBudgetWarning(
        transactions: List<Transaction>,
        budgets: List<Budget>,
        now: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): BudgetWarning? {
        if (budgets.isEmpty()) return null
        val expenses = transactions.filter { it.type == "EXPENSE" && it.amount > 0.0 }
        val (dayStart, dayEnd) = LedgerEntries.dayRange(now, zone)
        val nowCal = Calendar.getInstance(zone).apply { timeInMillis = now }
        val currYear = nowCal.get(Calendar.YEAR)
        val currMonth = nowCal.get(Calendar.MONTH)

        val monthExpenses = expenses.filter { tx ->
            val cal = Calendar.getInstance(zone).apply { timeInMillis = tx.timestamp }
            cal.get(Calendar.YEAR) == currYear && cal.get(Calendar.MONTH) == currMonth
        }
        val monthTotal = monthExpenses.sumOf { it.amount }
        val todayTotal = expenses.filter { it.timestamp in dayStart until dayEnd }.sumOf { it.amount }

        val triggered = budgets.mapNotNull { budget ->
            if (budget.limitAmount <= 0.0) return@mapNotNull null
            val spent = when (budget.category) {
                "ALL" -> monthTotal
                "DAILY" -> todayTotal
                else -> monthExpenses
                    .filter { it.category.equals(budget.category, ignoreCase = true) }
                    .sumOf { it.amount }
            }
            val pct = ((spent / budget.limitAmount) * 100.0).roundToInt()
            if (pct >= budget.alertThresholdPercent) {
                BudgetWarning(
                    category = budget.category,
                    spent = spent,
                    limit = budget.limitAmount,
                    percent = pct,
                    thresholdPercent = budget.alertThresholdPercent,
                    exceeded = spent >= budget.limitAmount,
                )
            } else null
        }

        return triggered.maxWithOrNull(
            compareBy<BudgetWarning> { it.exceeded }
                .thenBy { it.percent }
                .thenBy {
                    when (it.category) {
                        "ALL" -> 2
                        "DAILY" -> 1
                        else -> 0
                    }
                },
        )
    }
}
