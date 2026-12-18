package com.example.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.PendingEvent
import com.example.domain.MoneyFormat
import com.example.ui.design.ProvideLedger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReviewScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val money = MoneyFormat("IDR", 16250.0)

    @Test
    fun emptyStateShowsHonestReviewedMessage() {
        rule.setContent {
            ProvideLedger(darkTheme = false) {
                ReviewContent(
                    language = "id",
                    unconfirmedAccounts = emptyList(),
                    openEvents = emptyList(),
                    money = money,
                    snackbar = SnackbarHostState(),
                    resolveSourceName = { "BCA" },
                    onBack = {},
                    onConfirmAccount = {},
                    onEditAccountOpening = {},
                    onIgnoreAccount = {},
                    onConfirmEvent = {},
                    onEditEvent = {},
                    onMoveToAccount = {},
                    onDismissEvent = {},
                )
            }
        }
        rule.onNodeWithTag("review_empty_state").assertExists()
        rule.onNodeWithText("Semuanya sudah dicek.").assertExists()
    }

    @Test
    fun accountConfirmationAndPendingEventActionsInvokeCallbacks() {
        val unconfirmed = Account(
            id = 5,
            name = "BCA",
            type = AccountType.BANK,
            providerKey = "bca",
            initialBalance = 0.0,
            isConfirmed = false,
        )
        val expenseEvent = PendingEvent(
            id = 11,
            packageName = "com.gojek.gopay",
            title = "Transaksi GoPay",
            body = "Debet Rp25.000",
            postTime = 1_700_000_000_000L,
            suggestedKind = "EXPENSE",
            suggestedAmount = 25_000.0,
        )
        val transferEvent = PendingEvent(
            id = 12,
            packageName = "com.shopeepay.id",
            title = "Transfer keluar",
            body = "Transfer ke rekening lain Rp500.000",
            postTime = 1_700_000_060_000L,
            suggestedKind = "TRANSFER",
            suggestedAmount = 500_000.0,
        )

        var confirmedAccountId = -1
        var ignoredAccountId = -1
        var confirmedEventId = -1
        var dismissedEventId = -1
        var movedEventId = -1

        rule.setContent {
            ProvideLedger(darkTheme = false) {
                ReviewContent(
                    language = "id",
                    unconfirmedAccounts = listOf(unconfirmed),
                    openEvents = listOf(expenseEvent, transferEvent),
                    money = money,
                    snackbar = SnackbarHostState(),
                    resolveSourceName = { pkg -> if (pkg.contains("shopee")) "ShopeePay" else "GoPay" },
                    onBack = {},
                    onConfirmAccount = { confirmedAccountId = it.id },
                    onEditAccountOpening = {},
                    onIgnoreAccount = { ignoredAccountId = it.id },
                    onConfirmEvent = { confirmedEventId = it.id },
                    onEditEvent = {},
                    onMoveToAccount = { movedEventId = it.id },
                    onDismissEvent = { dismissedEventId = it.id },
                )
            }
        }

        rule.onNodeWithTag("review_account_confirm_5").performClick()
        assertEquals(5, confirmedAccountId)
        rule.onNodeWithTag("review_account_ignore_5").performClick()
        assertEquals(5, ignoredAccountId)

        rule.onNodeWithTag("review_lazy_list").performScrollToNode(hasTestTag("review_event_confirm_11"))
        rule.onNodeWithTag("review_event_confirm_11").performClick()
        assertEquals(11, confirmedEventId)

        rule.onNodeWithTag("review_lazy_list").performScrollToNode(hasTestTag("review_event_dismiss_11"))
        rule.onNodeWithTag("review_event_dismiss_11").performClick()
        assertEquals(11, dismissedEventId)

        rule.onNodeWithTag("review_lazy_list").performScrollToNode(hasTestTag("review_event_transfer_12"))
        rule.onNodeWithTag("review_event_transfer_12").performClick()
        assertEquals(12, movedEventId)
    }
}
