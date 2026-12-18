package com.example.domain

import com.example.data.model.PendingEvent
import com.example.data.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationDecisionTest {

    @Test
    fun clearExpenseAndIncomeRecordAutomatically() {
        val expense = NotificationDecisionEngine.classify(
            packageName = "com.gojek.gopay",
            title = "Pembayaran QRIS berhasil",
            text = "Pembayaran Rp25.000 ke Warung Makan sukses.",
        )
        assertEquals(NotificationOutcome.RECORD_AUTO, expense.outcome)
        assertEquals("EXPENSE", expense.suggestedKind)
        assertEquals(25_000.0, expense.amount!!, 0.0)
        assertEquals("GoPay", expense.bankSource)

        val income = NotificationDecisionEngine.classify(
            packageName = "com.bca",
            title = "Dana masuk",
            text = "Transfer masuk sebesar Rp1.500.000 telah diterima.",
        )
        assertEquals(NotificationOutcome.RECORD_AUTO, income.outcome)
        assertEquals("INCOME", income.suggestedKind)
        assertEquals(1_500_000.0, income.amount!!, 0.0)
    }

    @Test
    fun outgoingTransferGoesToNeedsReview() {
        val decision = NotificationDecisionEngine.classify(
            packageName = "com.shopeepay.id",
            title = "Transfer berhasil",
            text = "Transfer ke rekening lain Rp500.000 berhasil.",
        )
        assertEquals(NotificationOutcome.NEEDS_REVIEW, decision.outcome)
        assertEquals("TRANSFER", decision.suggestedKind)
        assertEquals(500_000.0, decision.amount!!, 0.0)
    }

    @Test
    fun conflictingSignalsGoToNeedsReview() {
        val decision = NotificationDecisionEngine.classify(
            packageName = "id.co.bankmandiri.livin",
            title = "Transaksi berhasil",
            text = "Pembayaran diterima dan debet Rp100.000 selesai.",
        )
        assertEquals(NotificationOutcome.NEEDS_REVIEW, decision.outcome)
        assertEquals(100_000.0, decision.amount!!, 0.0)
    }

    @Test
    fun promoOtpBalanceInfoAndUnknownPackageAreDismissed() {
        val promo = NotificationDecisionEngine.classify(
            packageName = "id.dana",
            title = "Promo spesial!",
            text = "Cashback diskon Rp50.000 yuk klaim sekarang.",
        )
        assertEquals(NotificationOutcome.DISMISS, promo.outcome)

        val otp = NotificationDecisionEngine.classify(
            packageName = "com.bca",
            title = "Kode OTP",
            text = "Jangan bagikan kode OTP transaksi Rp100.000 ini.",
        )
        assertEquals(NotificationOutcome.DISMISS, otp.outcome)

        val balance = NotificationDecisionEngine.classify(
            packageName = "com.bca",
            title = "Info saldo",
            text = "Sisa saldo Anda Rp2.000.000.",
        )
        assertEquals(NotificationOutcome.DISMISS, balance.outcome)

        val unknown = NotificationDecisionEngine.classify(
            packageName = "com.random.chat",
            title = "Transfer",
            text = "Transfer Rp50.000 berhasil.",
        )
        assertEquals(NotificationOutcome.DISMISS, unknown.outcome)
    }

    @Test
    fun transferMatcherPairsOppositeNotificationsWithinWindowAndCapturesFee() {
        val now = 1_700_000_000_000L
        val pendingOut = PendingEvent(
            id = 10,
            packageName = "com.shopeepay.id",
            title = "Transfer keluar",
            body = "Transfer keluar Rp502.500",
            postTime = now - 60_000L,
            suggestedKind = "TRANSFER",
            suggestedAmount = 502_500.0,
        )
        val match = TransferMatcher.findMatch(
            accountId = 2, // BCA
            direction = "INCOME",
            amount = 500_000.0,
            postTime = now,
            openPendingEvents = listOf(pendingOut),
            recentTransactions = emptyList(),
            resolveAccountIdForPackage = { pkg -> if (pkg == "com.shopeepay.id") 3 else null },
        )
        assertNotNull(match)
        assertEquals(3, match!!.fromAccountId)
        assertEquals(2, match.toAccountId)
        assertEquals(500_000.0, match.amount, 0.0)
        assertEquals(2_500.0, match.fee, 0.0)
        assertEquals(10, match.matchedPendingEvent?.id)
    }

    @Test
    fun transferMatcherIgnoresSameAccountOrExpiredWindowOrLargeFeeDiff() {
        val now = 1_700_000_000_000L
        val expiredTx = Transaction(
            id = 1,
            title = "Dana Masuk BCA",
            amount = 500_000.0,
            type = "INCOME",
            category = "Lainnya",
            timestamp = now - 10 * 60 * 1000L,
            bankSource = "BCA",
            accountId = 2,
        )
        assertNull(
            TransferMatcher.findMatch(
                accountId = 3,
                direction = "EXPENSE",
                amount = 500_000.0,
                postTime = now,
                openPendingEvents = emptyList(),
                recentTransactions = listOf(expiredTx),
                resolveAccountIdForPackage = { null },
            )
        )

        val sameAccountTx = expiredTx.copy(timestamp = now - 30_000L, accountId = 3)
        assertNull(
            TransferMatcher.findMatch(
                accountId = 3,
                direction = "EXPENSE",
                amount = 500_000.0,
                postTime = now,
                openPendingEvents = emptyList(),
                recentTransactions = listOf(sameAccountTx),
                resolveAccountIdForPackage = { null },
            )
        )

        val tooLargeFeeTx = expiredTx.copy(timestamp = now - 30_000L, amount = 400_000.0)
        assertNull(
            TransferMatcher.findMatch(
                accountId = 3,
                direction = "EXPENSE",
                amount = 500_000.0,
                postTime = now,
                openPendingEvents = emptyList(),
                recentTransactions = listOf(tooLargeFeeTx),
                resolveAccountIdForPackage = { null },
            )
        )
    }
}
