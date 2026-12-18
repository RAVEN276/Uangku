package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordDraftTest {
    private fun draft(kind: RecordKind = RecordKind.EXPENSE, amount: Double = 25_000.0, to: Int? = null, from: Int = 1) =
        RecordDraft(kind = kind, amount = amount, fromAccountId = from, toAccountId = to)

    @Test fun validExpenseHasNoProblem() = assertNull(draft().problem(accountCount = 1))

    @Test fun zeroOrInvalidAmountIsRejected() {
        assertEquals(RecordProblem.AMOUNT_MISSING, draft(amount = 0.0).problem(1))
        assertEquals(RecordProblem.AMOUNT_MISSING, draft(amount = -5.0).problem(1))
        assertEquals(RecordProblem.AMOUNT_MISSING, draft(amount = Double.NaN).problem(1))
    }

    @Test fun transferNeedsTwoAccounts() {
        assertEquals(RecordProblem.NEED_TWO_ACCOUNTS, draft(RecordKind.TRANSFER, to = 2).problem(accountCount = 1))
    }

    @Test fun transferNeedsDistinctDestination() {
        assertEquals(RecordProblem.SAME_ACCOUNT, draft(RecordKind.TRANSFER, to = null).problem(2))
        assertEquals(RecordProblem.SAME_ACCOUNT, draft(RecordKind.TRANSFER, to = 1, from = 1).problem(2))
        assertNull(draft(RecordKind.TRANSFER, to = 2, from = 1).problem(2))
    }

    @Test fun blankTitleFallsBackToCategory() {
        val d = RecordDraft(RecordKind.EXPENSE, 1_000.0, 1, category = "Makanan", title = "   ")
        assertEquals("Makanan", d.effectiveTitle())
        assertEquals("Nasi uduk", d.copy(title = " Nasi uduk ").effectiveTitle())
    }

    @Test fun categoriesFollowKind() {
        assertEquals("Makanan", RecordCategories.defaultFor(RecordKind.EXPENSE))
        assertEquals("Gaji", RecordCategories.defaultFor(RecordKind.INCOME))
    }
}
