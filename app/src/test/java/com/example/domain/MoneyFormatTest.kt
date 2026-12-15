package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {
    private val idr = MoneyFormat("IDR")
    private val minus = MoneyFormat.MINUS

    @Test fun groupsThousandsWithDots() {
        assertEquals("Rp0", idr.magnitude(0.0))
        assertEquals("Rp999", idr.magnitude(999.0))
        assertEquals("Rp25.000", idr.magnitude(25_000.0))
        assertEquals("Rp1.250.000", idr.magnitude(1_250_000.0))
    }

    @Test fun roundsToWholeRupiah() {
        assertEquals("Rp1.001", idr.magnitude(1000.6))
        assertEquals("Rp1.000", idr.magnitude(1000.4))
    }

    @Test fun incomeAndExpenseCarrySigns() {
        assertEquals("+Rp25.000", idr.signed(25_000.0, AmountKind.INCOME))
        assertEquals("${minus}Rp25.000", idr.signed(25_000.0, AmountKind.EXPENSE))
    }

    @Test fun signIgnoresInputSignForIncomeAndExpense() {
        assertEquals("${minus}Rp500", idr.signed(-500.0, AmountKind.EXPENSE))
        assertEquals("+Rp500", idr.signed(-500.0, AmountKind.INCOME))
    }

    @Test fun transferHasNoSign() {
        assertEquals("Rp500.000", idr.signed(500_000.0, AmountKind.TRANSFER))
    }

    @Test fun balanceShowsMinusOnlyWhenNegative() {
        assertEquals("Rp50.000", idr.signed(50_000.0, AmountKind.BALANCE))
        assertEquals("${minus}Rp50.000", idr.signed(-50_000.0, AmountKind.BALANCE))
        assertEquals("Rp0", idr.signed(0.0, AmountKind.BALANCE))
    }

    @Test fun zeroGetsNoSign() {
        assertEquals("Rp0", idr.signed(0.0, AmountKind.INCOME))
        assertEquals("Rp0", idr.signed(0.0, AmountKind.EXPENSE))
        assertEquals("Rp0", idr.signed(0.4, AmountKind.EXPENSE))
    }

    @Test fun usdUsesBenchmarkRate() {
        val usd = MoneyFormat("USD", 16_000.0)
        assertEquals("$1.00", usd.magnitude(16_000.0))
        assertEquals("$1,562.50", usd.magnitude(25_000_000.0))
        assertEquals("+$1.00", usd.signed(16_000.0, AmountKind.INCOME))
    }

    @Test fun invalidRateFallsBackToRupiah() {
        assertEquals("Rp25.000", MoneyFormat("USD", 0.0).magnitude(25_000.0))
    }

    @Test fun minusIsMathematicalMinusNotHyphen() {
        assertEquals('−', MoneyFormat.MINUS[0])
    }
}
