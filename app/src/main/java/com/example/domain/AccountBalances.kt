package com.example.domain

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.Transaction
import com.example.data.model.Transfer

/**
 * Hitung saldo per rekening dari catatan.
 *
 * saldo = saldo awal + pemasukan - pengeluaran + transfer masuk - transfer keluar - biaya transfer
 *
 * Transfer hanya memindahkan uang antar-rekening, jadi total semua rekening hanya berkurang
 * oleh biaya transfer. Transaksi yang menunjuk rekening yang sudah tidak ada dihitung ke
 * rekening bawaan supaya uangnya tidak hilang dari total.
 */
object AccountBalances {

    fun compute(
        accounts: List<Account>,
        transactions: List<Transaction>,
        transfers: List<Transfer>
    ): Map<Int, Double> {
        val effective = accounts.ifEmpty { listOf(fallbackAccount()) }
        val ids = effective.map { it.id }.toSet()
        val fallbackId = if (DEFAULT_ACCOUNT_ID in ids) DEFAULT_ACCOUNT_ID else effective.first().id

        val balances = effective.associate { it.id to it.initialBalance }.toMutableMap()

        fun add(accountId: Int, delta: Double) {
            val target = if (accountId in ids) accountId else fallbackId
            balances[target] = (balances[target] ?: 0.0) + delta
        }

        for (tx in transactions) {
            if (tx.amount <= 0.0) continue
            when (tx.type) {
                "INCOME" -> add(tx.accountId, tx.amount)
                "EXPENSE" -> add(tx.accountId, -tx.amount)
            }
        }
        for (t in transfers) {
            if (t.amount <= 0.0) continue
            add(t.fromAccountId, -(t.amount + t.fee.coerceAtLeast(0.0)))
            add(t.toAccountId, t.amount)
        }
        return balances
    }

    /** Total saldo semua rekening yang tidak diarsipkan dan sudah dikonfirmasi. */
    fun total(accounts: List<Account>, balances: Map<Int, Double>): Double {
        val active = accounts.ifEmpty { listOf(fallbackAccount()) }.filter { !it.isArchived && it.isConfirmed }
        return active.sumOf { balances[it.id] ?: 0.0 }
    }

    private fun fallbackAccount() = Account(id = DEFAULT_ACCOUNT_ID, name = "Dompet", type = AccountType.CASH)
}
