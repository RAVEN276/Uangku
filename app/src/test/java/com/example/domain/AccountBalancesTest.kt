package com.example.domain

import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountBalancesTest {

    private val dompet = Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 100_000.0)
    private val bca = Account(id = 2, name = "BCA", type = AccountType.BANK, providerKey = "bca", initialBalance = 1_000_000.0)
    private val shopee = Account(id = 3, name = "ShopeePay", type = AccountType.EWALLET, providerKey = "shopeepay")

    private fun tx(type: String, amount: Double, accountId: Int) =
        Transaction(title = "t", amount = amount, type = type, category = "Lainnya", accountId = accountId)

    @Test
    fun `income and expense move only their own account`() {
        val result = AccountBalances.compute(
            listOf(dompet, bca),
            listOf(tx("INCOME", 50_000.0, 1), tx("EXPENSE", 20_000.0, 2)),
            emptyList()
        )
        assertEquals(150_000.0, result[1]!!, 0.0)
        assertEquals(980_000.0, result[2]!!, 0.0)
    }

    @Test
    fun `transfer moves money between accounts and charges the fee to the sender`() {
        val result = AccountBalances.compute(
            listOf(bca, shopee),
            emptyList(),
            listOf(Transfer(fromAccountId = 3, toAccountId = 2, amount = 500_000.0, fee = 1_500.0))
        )
        assertEquals(1_500_000.0, result[2]!!, 0.0)
        assertEquals(-501_500.0, result[3]!!, 0.0)
    }

    @Test
    fun `a transfer is not income or expense and only the fee reduces the total`() {
        val accounts = listOf(bca, shopee)
        val balances = AccountBalances.compute(
            accounts,
            emptyList(),
            listOf(Transfer(fromAccountId = 2, toAccountId = 3, amount = 200_000.0, fee = 2_500.0))
        )
        assertEquals(1_000_000.0 - 2_500.0, AccountBalances.total(accounts, balances), 0.0)
    }

    @Test
    fun `transactions pointing at a missing account fall back to the default account`() {
        val result = AccountBalances.compute(listOf(dompet, bca), listOf(tx("INCOME", 40_000.0, 99)), emptyList())
        assertEquals(140_000.0, result[1]!!, 0.0)
    }

    @Test
    fun `archived accounts are left out of the total`() {
        val archived = bca.copy(isArchived = true)
        val accounts = listOf(dompet, archived)
        val balances = AccountBalances.compute(accounts, emptyList(), emptyList())
        assertEquals(100_000.0, AccountBalances.total(accounts, balances), 0.0)
    }

    @Test
    fun `no accounts yet still counts transactions in a virtual default account`() {
        val accounts = emptyList<Account>()
        val balances = AccountBalances.compute(accounts, listOf(tx("INCOME", 10_000.0, 1), tx("EXPENSE", 4_000.0, 1)), emptyList())
        assertEquals(6_000.0, AccountBalances.total(accounts, balances), 0.0)
    }

    @Test
    fun `unconfirmed accounts are left out of the total until confirmed`() {
        val unconfirmedBca = bca.copy(isConfirmed = false)
        val accounts = listOf(dompet, unconfirmedBca)
        val balances = AccountBalances.compute(accounts, listOf(tx("INCOME", 50_000.0, 2)), emptyList())
        assertEquals(1_050_000.0, balances[2]!!, 0.0)
        assertEquals(100_000.0, AccountBalances.total(accounts, balances), 0.0)
    }

    @Test
    fun `invalid amounts are ignored`() {
        val result = AccountBalances.compute(
            listOf(dompet),
            listOf(tx("INCOME", -5.0, 1), tx("EXPENSE", 0.0, 1)),
            listOf(Transfer(fromAccountId = 1, toAccountId = 1, amount = -1.0))
        )
        assertEquals(100_000.0, result[1]!!, 0.0)
    }
}
