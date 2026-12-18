package com.example.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.service.MyNotificationListenerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LedgerExportsTest {

    private val accounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 100_000.0),
        Account(id = 2, name = "BCA", type = AccountType.BANK, initialBalance = 1_000_000.0),
    )

    private val txs = listOf(
        Transaction(id = 1, title = "Makan \"Siang\", Warteg", amount = 25_000.0, type = "EXPENSE", category = "Makanan", timestamp = 1_773_126_000_000L, accountId = 1),
        Transaction(id = 2, title = "Gaji", amount = 3_000_000.0, type = "INCOME", category = "Gaji", timestamp = 1_773_125_000_000L, accountId = 2, bankSource = "BCA"),
    )

    private val transfers = listOf(
        Transfer(id = 1, fromAccountId = 2, toAccountId = 1, amount = 200_000.0, fee = 2_500.0, timestamp = 1_773_127_000_000L, note = "Tarik ATM"),
    )

    @Test
    fun csvIncludesTransactionsAndTransfersWithCsvEscaping() {
        val csv = LedgerExports.buildCsvContent(txs, transfers, accounts, "id")
        assertTrue(csv.startsWith("Tanggal,Waktu,Jenis,Uraian,Rekening,RekeningTujuan,Kategori,Nominal,Biaya,Sumber"))
        assertTrue(csv.contains("\"Makan \"\"Siang\"\", Warteg\""))
        assertTrue(csv.contains("\"TRANSFER\",\"Tarik ATM\",\"BCA\",\"Dompet\""))
        assertTrue(csv.contains(",200000,2500,"))
    }

    @Test
    fun pdfSummaryExcludesTransfersFromIncomeExpenseAndMakesValidPdfBytes() {
        val money = MoneyFormat("IDR")
        val balances = AccountBalances.compute(accounts, txs, transfers)
        val budgets = listOf(Budget(category = "Makanan", limitAmount = 500_000.0))

        val summary = LedgerExports.buildPdfSummaryText(
            userName = "Lin",
            accounts = accounts,
            balances = balances,
            transactions = txs,
            transfers = transfers,
            budgets = budgets,
            money = money,
            language = "id",
            now = 1_773_127_000_000L,
        )
        assertTrue(summary.contains("+Rp3.000.000"))
        assertTrue(summary.contains("−Rp25.000"))
        assertTrue(summary.contains("transfer antar rekening sendiri tidak dihitung", ignoreCase = true))
        assertFalse(summary.contains("terenkripsi", ignoreCase = true))
        assertFalse(summary.contains("asisten cerdas", ignoreCase = true))

        val bytes = LedgerExports.buildPdfDocumentBytes(
            userName = "Lin",
            accounts = accounts,
            balances = balances,
            transactions = txs,
            transfers = transfers,
            budgets = budgets,
            money = money,
            language = "id",
            now = 1_773_127_000_000L,
        )
        assertTrue(bytes.size > 500)
        assertEquals("%PDF", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
    }

    @Test
    fun monitoredAppToggleUpdatesAllowlistInPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_notif_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val apps = MyNotificationListenerService.officialFinancialApps()
        val bca = apps.first { it.name == "BCA" }
        assertTrue(MyNotificationListenerService.isPackageEnabled(prefs, "com.bca"))
        assertTrue(MyNotificationListenerService.isPackageEnabled(prefs, "com.bca.mybca.omni.android"))

        MyNotificationListenerService.setPackagesEnabled(prefs, bca.packages, false)
        assertFalse(MyNotificationListenerService.isPackageEnabled(prefs, "com.bca"))
        assertFalse(MyNotificationListenerService.isPackageEnabled(prefs, "com.bca.mybca.omni.android"))
        assertTrue(MyNotificationListenerService.isPackageEnabled(prefs, "id.dana"))

        MyNotificationListenerService.setPackagesEnabled(prefs, bca.packages, true)
        assertTrue(MyNotificationListenerService.isPackageEnabled(prefs, "com.bca"))
    }
}
