package com.example.domain

import com.example.data.model.Account
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import java.util.Calendar
import java.util.TimeZone

/** Satu baris di Beranda dan Buku: transaksi atau transfer, dalam bentuk seragam. */
data class LedgerEntry(
    val key: String,
    val kind: AmountKind,
    val title: String,
    val amount: Double,
    val timestamp: Long,
    /** Rekening asal (atau satu-satunya rekening untuk pemasukan dan pengeluaran). */
    val accountName: String,
    /** Rekening tujuan, hanya untuk transfer. */
    val toAccountName: String? = null,
    val fee: Double = 0.0,
    val automatic: Boolean = false,
    /** Id baris asal di tabel transactions atau transfers, tergantung [kind]. */
    val sourceId: Int = 0,
    val category: String = "",
    val accountId: Int = DEFAULT_ACCOUNT_ID,
    val toAccountId: Int? = null,
    /** Catatan transfer; kosong untuk pemasukan dan pengeluaran. */
    val note: String = "",
)

/** Saringan Buku. Semua kolom opsional; kolom kosong berarti tidak menyaring. */
data class BookFilter(
    val accountId: Int? = null,
    val kind: AmountKind? = null,
    val category: String? = null,
    val query: String = "",
) {
    val isActive: Boolean get() = accountId != null || kind != null || category != null || query.isNotBlank()
}

/** Satu hari di Buku, dengan total pemasukan dan pengeluaran hari itu (transfer tidak dihitung). */
data class DayGroup(
    val dayStart: Long,
    val entries: List<LedgerEntry>,
    val income: Double,
    val expense: Double,
) {
    val net: Double get() = income - expense
}

object LedgerEntries {
    /** Rekening tidak dikenal (data lama atau rekening terhapus) jatuh ke rekening bawaan, sama seperti AccountBalances. */
    private const val FALLBACK_NAME = "Dompet"

    fun build(
        transactions: List<Transaction>,
        transfers: List<Transfer>,
        accounts: List<Account>,
    ): List<LedgerEntry> {
        val names = accounts.associate { it.id to it.name }
        val fallback = names[DEFAULT_ACCOUNT_ID] ?: FALLBACK_NAME
        fun nameOf(id: Int) = names[id] ?: fallback

        val fromTx = transactions.map { tx ->
            LedgerEntry(
                key = "tx-${tx.id}",
                kind = if (tx.type == "INCOME") AmountKind.INCOME else AmountKind.EXPENSE,
                title = tx.title,
                amount = tx.amount,
                timestamp = tx.timestamp,
                accountName = nameOf(tx.accountId),
                automatic = tx.bankSource != null,
                sourceId = tx.id,
                category = tx.category,
                accountId = tx.accountId,
            )
        }
        val fromTransfers = transfers.map { t ->
            LedgerEntry(
                key = "tf-${t.id}",
                kind = AmountKind.TRANSFER,
                title = "",
                amount = t.amount,
                timestamp = t.timestamp,
                accountName = nameOf(t.fromAccountId),
                toAccountName = nameOf(t.toAccountId),
                fee = t.fee,
                automatic = t.source == com.example.data.model.TransferSource.NOTIFICATION,
                sourceId = t.id,
                accountId = t.fromAccountId,
                toAccountId = t.toAccountId,
                note = t.note,
            )
        }
        return (fromTx + fromTransfers).sortedByDescending { it.timestamp }
    }

    fun filter(entries: List<LedgerEntry>, filter: BookFilter): List<LedgerEntry> {
        if (!filter.isActive) return entries
        val q = filter.query.trim().lowercase()
        return entries.filter { e ->
            (filter.accountId == null || e.accountId == filter.accountId || e.toAccountId == filter.accountId) &&
                (filter.kind == null || e.kind == filter.kind) &&
                (filter.category == null || e.category == filter.category) &&
                (q.isEmpty() || listOf(e.title, e.category, e.accountName, e.toAccountName ?: "", e.note)
                    .any { it.lowercase().contains(q) })
        }
    }

    /** Mengelompokkan entri (sudah urut terbaru dulu) per hari lokal. */
    fun groupByDay(entries: List<LedgerEntry>, zone: TimeZone = TimeZone.getDefault()): List<DayGroup> {
        val groups = LinkedHashMap<Long, MutableList<LedgerEntry>>()
        for (e in entries) groups.getOrPut(dayRange(e.timestamp, zone).first) { mutableListOf() }.add(e)
        return groups.map { (day, list) ->
            val (income, expense) = totals(list, Long.MIN_VALUE, Long.MAX_VALUE)
            DayGroup(day, list, income, expense)
        }
    }

    private val MONTHS_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val DAYS_ID = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
    private val DAYS_EN = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    /** "Hari ini", "Kemarin", atau "Selasa, 10 Mar 2026". Deterministik, tidak bergantung locale. */
    fun dayLabel(dayStart: Long, now: Long, english: Boolean, zone: TimeZone = TimeZone.getDefault()): String {
        val today = dayRange(now, zone).first
        val cal = Calendar.getInstance(zone).apply { timeInMillis = today; add(Calendar.DAY_OF_MONTH, -1) }
        if (dayStart == today) return if (english) "Today" else "Hari ini"
        if (dayStart == cal.timeInMillis) return if (english) "Yesterday" else "Kemarin"
        val d = Calendar.getInstance(zone).apply { timeInMillis = dayStart }
        val weekday = (if (english) DAYS_EN else DAYS_ID)[d.get(Calendar.DAY_OF_WEEK) - 1]
        val month = (if (english) MONTHS_EN else MONTHS_ID)[d.get(Calendar.MONTH)]
        return "$weekday, ${d.get(Calendar.DAY_OF_MONTH)} $month ${d.get(Calendar.YEAR)}"
    }

    /** Pemasukan dan pengeluaran pada rentang waktu. Transfer sengaja tidak dihitung. */
    fun totals(entries: List<LedgerEntry>, startInclusive: Long, endExclusive: Long): Pair<Double, Double> {
        var income = 0.0
        var expense = 0.0
        for (e in entries) {
            if (e.timestamp < startInclusive || e.timestamp >= endExclusive) continue
            when (e.kind) {
                AmountKind.INCOME -> income += e.amount
                AmountKind.EXPENSE -> expense += e.amount
                else -> Unit
            }
        }
        return income to expense
    }

    /** Awal dan akhir (eksklusif) hari yang memuat [now] di zona waktu [zone]. */
    fun dayRange(now: Long, zone: TimeZone = TimeZone.getDefault()): Pair<Long, Long> {
        val cal = Calendar.getInstance(zone).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return start to cal.timeInMillis
    }

    private val MONTHS_ID = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    /** Jam untuk hari ini, tanggal dan jam untuk hari lain. Deterministik, tidak bergantung locale. */
    fun whenLabel(timestamp: Long, now: Long, zone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(zone).apply { timeInMillis = timestamp }
        val hm = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val (start, end) = dayRange(now, zone)
        return if (timestamp in start until end) hm
        else "${cal.get(Calendar.DAY_OF_MONTH)} ${MONTHS_ID[cal.get(Calendar.MONTH)]} $hm"
    }
}
