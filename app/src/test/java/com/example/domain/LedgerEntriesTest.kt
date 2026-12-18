package com.example.domain

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class LedgerEntriesTest {
    private val zone = TimeZone.getTimeZone("Asia/Jakarta")
    // 2026-03-10 14:05 WIB
    private val now = 1_773_126_300_000L
    private val accounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH),
        Account(id = 2, name = "BCA", type = AccountType.BANK),
    )

    private fun tx(id: Int, type: String, amount: Double, ts: Long, acc: Int = 1, src: String? = null) =
        Transaction(id = id, title = "t$id", amount = amount, type = type, category = "Lainnya", timestamp = ts, bankSource = src, accountId = acc)

    @Test fun entriesAreNewestFirstAndMixTransfers() {
        val list = LedgerEntries.build(
            listOf(tx(1, "EXPENSE", 10.0, 1_000), tx(2, "INCOME", 20.0, 3_000)),
            listOf(Transfer(id = 1, fromAccountId = 1, toAccountId = 2, amount = 5.0, timestamp = 2_000)),
            accounts,
        )
        assertEquals(listOf("tx-2", "tf-1", "tx-1"), list.map { it.key })
        assertEquals(AmountKind.TRANSFER, list[1].kind)
        assertEquals("Dompet", list[1].accountName)
        assertEquals("BCA", list[1].toAccountName)
    }

    @Test fun unknownAccountFallsBackToDefaultName() {
        val list = LedgerEntries.build(listOf(tx(1, "EXPENSE", 10.0, 1, acc = 99)), emptyList(), accounts)
        assertEquals("Dompet", list.single().accountName)
        val noAccounts = LedgerEntries.build(listOf(tx(1, "EXPENSE", 10.0, 1, acc = 1)), emptyList(), emptyList())
        assertEquals("Dompet", noAccounts.single().accountName)
    }

    @Test fun notificationSourceMarksEntryAutomatic() {
        val list = LedgerEntries.build(listOf(tx(1, "EXPENSE", 10.0, 1, src = "BCA"), tx(2, "EXPENSE", 10.0, 2)), emptyList(), accounts)
        assertTrue(list.first { it.key == "tx-1" }.automatic)
        assertTrue(!list.first { it.key == "tx-2" }.automatic)
    }

    @Test fun totalsIgnoreTransfersAndOtherDays() {
        val (start, end) = LedgerEntries.dayRange(now, zone)
        val entries = LedgerEntries.build(
            listOf(
                tx(1, "INCOME", 100.0, start + 1_000),
                tx(2, "EXPENSE", 30.0, start + 2_000),
                tx(3, "EXPENSE", 999.0, start - 1),
                tx(4, "EXPENSE", 999.0, end),
            ),
            listOf(Transfer(fromAccountId = 1, toAccountId = 2, amount = 500.0, fee = 2.0, timestamp = start + 3_000)),
            accounts,
        )
        val (income, expense) = LedgerEntries.totals(entries, start, end)
        assertEquals(100.0, income, 0.0)
        assertEquals(30.0, expense, 0.0)
    }

    @Test fun dayRangeSpansExactlyOneLocalDay() {
        val (start, end) = LedgerEntries.dayRange(now, zone)
        assertEquals(24 * 3600 * 1000L, end - start)
        assertTrue(now in start until end)
    }

    @Test fun whenLabelShowsTimeTodayAndDateOtherwise() {
        val (start, _) = LedgerEntries.dayRange(now, zone)
        assertEquals("14:05", LedgerEntries.whenLabel(now, now, zone))
        assertEquals("9 Mar 23:59", LedgerEntries.whenLabel(start - 60_000, now, zone))
    }

    private fun sample(): List<LedgerEntry> = LedgerEntries.build(
        listOf(
            Transaction(id = 1, title = "Nasi uduk", amount = 25_000.0, type = "EXPENSE", category = "Makanan", timestamp = now, accountId = 1),
            Transaction(id = 2, title = "Gaji", amount = 4_000_000.0, type = "INCOME", category = "Gaji", timestamp = now - 1_000, accountId = 2),
            Transaction(id = 3, title = "Kopi", amount = 18_000.0, type = "EXPENSE", category = "Makanan", timestamp = now - 86_400_000L, accountId = 2),
        ),
        listOf(Transfer(id = 1, fromAccountId = 2, toAccountId = 1, amount = 100_000.0, fee = 2_500.0, timestamp = now - 2_000, note = "Isi dompet")),
        accounts,
    )

    @Test fun inactiveFilterReturnsEverything() {
        assertEquals(4, LedgerEntries.filter(sample(), BookFilter()).size)
        assertTrue(!BookFilter().isActive && BookFilter(query = "  ").let { !it.isActive })
    }

    @Test fun accountFilterMatchesSenderAndReceiverOfTransfers() {
        val keys = LedgerEntries.filter(sample(), BookFilter(accountId = 1)).map { it.key }.toSet()
        assertEquals(setOf("tx-1", "tf-1"), keys)
    }

    @Test fun kindAndCategoryFilters() {
        assertEquals(listOf("tf-1"), LedgerEntries.filter(sample(), BookFilter(kind = AmountKind.TRANSFER)).map { it.key })
        assertEquals(setOf("tx-1", "tx-3"), LedgerEntries.filter(sample(), BookFilter(category = "Makanan")).map { it.key }.toSet())
    }

    @Test fun searchIsCaseInsensitiveAndCoversTitleAccountAndNote() {
        assertEquals(listOf("tx-1"), LedgerEntries.filter(sample(), BookFilter(query = "NASI")).map { it.key })
        assertEquals(listOf("tf-1"), LedgerEntries.filter(sample(), BookFilter(query = "isi dompet")).map { it.key })
        assertEquals(0, LedgerEntries.filter(sample(), BookFilter(query = "tidak ada")).size)
    }

    @Test fun filtersCombineWithAnd() {
        val f = BookFilter(accountId = 2, category = "Makanan")
        assertEquals(listOf("tx-3"), LedgerEntries.filter(sample(), f).map { it.key })
    }

    @Test fun groupsByDayWithTotalsThatSkipTransfers() {
        val groups = LedgerEntries.groupByDay(sample(), zone)
        assertEquals(2, groups.size)
        val today = groups[0]
        assertEquals(3, today.entries.size)
        assertEquals(4_000_000.0, today.income, 0.0)
        assertEquals(25_000.0, today.expense, 0.0)
        assertEquals(3_975_000.0, today.net, 0.0)
        assertEquals(-18_000.0, groups[1].net, 0.0)
    }

    @Test fun dayLabelsAreRelativeThenWeekdayAndDate() {
        val (today, _) = LedgerEntries.dayRange(now, zone)
        val yesterday = LedgerEntries.dayRange(today - 1, zone).first
        assertEquals("Hari ini", LedgerEntries.dayLabel(today, now, false, zone))
        assertEquals("Yesterday", LedgerEntries.dayLabel(yesterday, now, true, zone))
        val older = LedgerEntries.dayRange(today - 5 * 86_400_000L, zone).first
        assertEquals("Kamis, 5 Mar 2026", LedgerEntries.dayLabel(older, now, false, zone))
    }
}
