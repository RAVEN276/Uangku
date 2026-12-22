package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Account
import com.example.data.model.PendingEvent
import com.example.domain.MoneyFormat
import com.example.domain.NotificationDecisionEngine
import com.example.domain.RecordCategories
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.ui.FinanceViewModel
import com.example.ui.ReviewLoad
import com.example.ui.ReviewViewModel
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerPrimaryButton
import com.example.ui.design.LedgerSecondaryButton
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.design.RecordSheet
import com.example.ui.design.ledgerStampConfirm
import com.example.ui.util.V3Strings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReviewScreen(
    financeViewModel: FinanceViewModel,
    onBack: () -> Unit,
    reviewViewModel: ReviewViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val language by financeViewModel.appLanguage.collectAsStateWithLifecycle()
    val currency by financeViewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by financeViewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val loadState by reviewViewModel.state.collectAsStateWithLifecycle()
    val ready = loadState as? ReviewLoad.Ready
    val accounts = ready?.accounts.orEmpty()
    val openEvents = ready?.openEvents.orEmpty()
    val unconfirmedAccounts = ready?.unconfirmedAccounts.orEmpty()

    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingEvent by remember { mutableStateOf<PendingEvent?>(null) }
    var transferEvent by remember { mutableStateOf<PendingEvent?>(null) }
    var editingOpeningAccount by remember { mutableStateOf<Account?>(null) }

    fun showUndoable(msg: String, onUndo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = msg,
                actionLabel = V3Strings.undo(language),
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    ReviewContent(
        language = language,
        unconfirmedAccounts = unconfirmedAccounts,
        openEvents = openEvents,
        money = money,
        snackbar = snackbar,
        resolveSourceName = reviewViewModel::resolveSourceName,
        onBack = onBack,
        onConfirmAccount = { acc ->
            reviewViewModel.confirmAccount(acc)
            showMessage(V3Strings.reviewAccountConfirmedMessage(language, acc.name))
        },
        onEditAccountOpening = { editingOpeningAccount = it },
        onIgnoreAccount = { acc ->
            reviewViewModel.ignoreUnconfirmedAccount(acc)
            showUndoable(V3Strings.reviewAccountIgnoredMessage(language, acc.name)) {
                reviewViewModel.restoreIgnoredAccount(acc)
            }
        },
        onConfirmEvent = { event ->
            val amount = event.suggestedAmount ?: return@ReviewContent
            val rawKind = event.suggestedKind
            val type = if (rawKind == "INCOME") "INCOME" else "EXPENSE"
            val accountId = reviewViewModel.resolveAccountId(event, accounts)
            val sourceName = reviewViewModel.resolveSourceName(event.packageName)
            val lower = "${event.title} ${event.body}".lowercase(Locale.ROOT)
            val isIncome = type == "INCOME"
            val category = NotificationDecisionEngine.inferCategory(lower, isIncome)
            val displayTitle = NotificationDecisionEngine.inferTitle(lower, sourceName, isIncome)
            reviewViewModel.confirmAsTransaction(
                event = event,
                accountId = accountId,
                type = type,
                amount = amount,
                title = displayTitle,
                category = category,
            ) { inserted ->
                showUndoable(V3Strings.reviewRecordedMessage(language)) {
                    reviewViewModel.undoConfirmTransaction(event, inserted)
                }
            }
        },
        onEditEvent = { editingEvent = it },
        onMoveToAccount = { transferEvent = it },
        onDismissEvent = { event ->
            reviewViewModel.dismissEvent(event) {
                showUndoable(V3Strings.reviewDismissedMessage(language)) {
                    reviewViewModel.restoreEvent(event)
                }
            }
        },
        isLoading = loadState is ReviewLoad.Loading,
        errorCause = (loadState as? ReviewLoad.Failed)?.cause,
        onRetry = reviewViewModel::retryLoad,
        modifier = modifier,
    )

    editingOpeningAccount?.let { account ->
        EditOpeningBalanceDialog(
            language = language,
            account = account,
            onDismiss = { editingOpeningAccount = null },
            onSave = { opening ->
                reviewViewModel.confirmAccount(account, openingBalance = opening)
                editingOpeningAccount = null
                showMessage(V3Strings.reviewAccountConfirmedMessage(language, account.name))
            },
        )
    }

    transferEvent?.let { event ->
        val fromId = reviewViewModel.resolveAccountId(event, accounts)
        val sourceName = reviewViewModel.resolveSourceName(event.packageName)
        ConfirmTransferDialog(
            language = language,
            sourceName = sourceName,
            fromAccountId = fromId,
            accounts = accounts,
            defaultAmount = event.suggestedAmount ?: 0.0,
            onDismiss = { transferEvent = null },
            onConfirm = { toAccountId, amount, fee ->
                val toName = accounts.firstOrNull { it.id == toAccountId }?.name ?: ""
                reviewViewModel.confirmAsTransfer(
                    event = event,
                    fromAccountId = fromId,
                    toAccountId = toAccountId,
                    amount = amount,
                    fee = fee,
                    note = V3Strings.transferTitle(language, sourceName, toName),
                ) { inserted ->
                    showUndoable(V3Strings.reviewRecordedMessage(language)) {
                        reviewViewModel.undoConfirmTransfer(event, inserted)
                    }
                }
                transferEvent = null
            },
        )
    }

    editingEvent?.let { event ->
        val fromId = reviewViewModel.resolveAccountId(event, accounts)
        val sourceName = reviewViewModel.resolveSourceName(event.packageName)
        val lower = "${event.title} ${event.body}".lowercase(Locale.ROOT)
        val kind = when (event.suggestedKind) {
            "INCOME" -> RecordKind.INCOME
            "TRANSFER" -> RecordKind.TRANSFER
            else -> RecordKind.EXPENSE
        }
        val category = NotificationDecisionEngine.inferCategory(lower, kind == RecordKind.INCOME)
        val title = NotificationDecisionEngine.inferTitle(lower, sourceName, kind == RecordKind.INCOME)
        val draft = RecordDraft(
            kind = kind,
            amount = event.suggestedAmount ?: 0.0,
            fromAccountId = fromId,
            toAccountId = accounts.firstOrNull { !it.isArchived && it.id != fromId }?.id,
            category = if (kind == RecordKind.TRANSFER) RecordCategories.defaultFor(kind) else category,
            title = title,
            timestamp = event.postTime,
        )
        RecordSheet(
            language = language,
            accounts = accounts,
            editing = draft,
            onDismiss = { editingEvent = null },
            onSave = { saved ->
                if (saved.kind == RecordKind.TRANSFER) {
                    val toId = saved.toAccountId ?: return@RecordSheet
                    reviewViewModel.confirmAsTransfer(
                        event = event,
                        fromAccountId = saved.fromAccountId,
                        toAccountId = toId,
                        amount = saved.amount,
                        fee = saved.fee,
                        note = saved.title,
                    ) { inserted ->
                        showUndoable(V3Strings.reviewRecordedMessage(language)) {
                            reviewViewModel.undoConfirmTransfer(event, inserted)
                        }
                    }
                } else {
                    reviewViewModel.confirmAsTransaction(
                        event = event,
                        accountId = saved.fromAccountId,
                        type = if (saved.kind == RecordKind.INCOME) "INCOME" else "EXPENSE",
                        amount = saved.amount,
                        title = saved.effectiveTitle(),
                        category = saved.category,
                        timestamp = saved.timestamp ?: event.postTime,
                    ) { inserted ->
                        showUndoable(V3Strings.reviewRecordedMessage(language)) {
                            reviewViewModel.undoConfirmTransaction(event, inserted)
                        }
                    }
                }
                editingEvent = null
            },
        )
    }
}

@Composable
private fun reviewFieldColors() = Ledger.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        focusedBorderColor = colors.cobalt,
        unfocusedBorderColor = colors.ink,
        focusedLabelColor = colors.cobalt,
        unfocusedLabelColor = colors.inkMuted,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        cursorColor = colors.cobalt,
    )
}

@Composable
fun ReviewContent(
    language: String,
    unconfirmedAccounts: List<Account>,
    openEvents: List<PendingEvent>,
    money: MoneyFormat,
    snackbar: SnackbarHostState,
    resolveSourceName: (String) -> String,
    onBack: () -> Unit,
    onConfirmAccount: (Account) -> Unit,
    onEditAccountOpening: (Account) -> Unit,
    onIgnoreAccount: (Account) -> Unit,
    onConfirmEvent: (PendingEvent) -> Unit,
    onEditEvent: (PendingEvent) -> Unit,
    onMoveToAccount: (PendingEvent) -> Unit,
    onDismissEvent: (PendingEvent) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorCause: String? = null,
    onRetry: () -> Unit = {},
) {
    val colors = Ledger.colors
    val isEmpty = unconfirmedAccounts.isEmpty() && openEvents.isEmpty()
    val pendingTotal = unconfirmedAccounts.size + openEvents.size
    var confirmStampKey by remember { mutableIntStateOf(0) }
    val snackbarBg = if (colors.isDark) colors.cobaltSoft else colors.ink
    val snackbarFg = if (colors.isDark) colors.ink else colors.paper

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paper,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = LedgerShapes.button,
                    containerColor = snackbarBg,
                    contentColor = snackbarFg,
                    actionColor = colors.yellow,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = LedgerSpace.contentMaxWidth)
                    .testTag("review_lazy_list"),
                contentPadding = PaddingValues(bottom = LedgerSpace.xl),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                item {
                    LedgerHeaderBand(
                        containerColor = colors.headerBg,
                        contentColor = colors.onHeaderBg,
                        contentPadding = PaddingValues(
                            start = LedgerSpace.xs,
                            end = LedgerSpace.lg,
                            top = LedgerSpace.md,
                            bottom = LedgerSpace.md,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(LedgerSpace.touchTarget)
                                    .testTag("review_back_button"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = V3Strings.cancel(language),
                                    tint = colors.onHeaderBg,
                                )
                            }
                            Text(
                                text = V3Strings.navReview(language),
                                style = LedgerType.screenTitle,
                                color = colors.onHeaderBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { heading() },
                            )
                            if (!isLoading && errorCause == null && pendingTotal > 0) {
                                Surface(
                                    shape = LedgerShapes.chip,
                                    color = colors.yellow,
                                    contentColor = colors.onYellow,
                                    border = BorderStroke(LedgerStroke.border, colors.ink),
                                    modifier = Modifier.ledgerStampConfirm(confirmStampKey),
                                ) {
                                    Text(
                                        text = pendingTotal.toString(),
                                        style = LedgerType.rowTitle,
                                        color = colors.onYellow,
                                        modifier = Modifier.padding(
                                            horizontal = LedgerSpace.sm,
                                            vertical = LedgerSpace.xs,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        LedgerStatusCard(
                            title = V3Strings.reviewLoading(language),
                            cardTag = "review_loading_state",
                        )
                    }
                } else if (errorCause != null) {
                    item {
                        LedgerStatusCard(
                            title = V3Strings.reviewFailed(language),
                            body = V3Strings.bookFailedBody(language, errorCause),
                            actionLabel = V3Strings.retry(language),
                            onAction = onRetry,
                            cardTag = "review_error_state",
                            actionTag = "review_retry_btn",
                        )
                    }
                } else if (isEmpty) {
                    item {
                        LedgerCard(
                            elevated = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LedgerSpace.lg)
                                .ledgerStampConfirm(confirmStampKey)
                                .testTag("review_empty_state"),
                        ) {
                            Text(
                                text = V3Strings.reviewEmptyTitle(language),
                                style = LedgerType.rowTitle,
                                color = colors.ink,
                            )
                            Text(
                                text = V3Strings.reviewEmptyBody(language),
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                            )
                        }
                    }
                } else {
                    if (unconfirmedAccounts.isNotEmpty()) {
                        item {
                            Text(
                                text = V3Strings.reviewConfirmAccountsSection(language),
                                style = LedgerType.groupHeader,
                                color = colors.ink,
                                modifier = Modifier
                                    .padding(horizontal = LedgerSpace.lg)
                                    .semantics { heading() },
                            )
                        }
                        itemsIndexed(unconfirmedAccounts, key = { _, it -> "acc_${it.id}" }) { index, account ->
                            UnconfirmedAccountCard(
                                language = language,
                                account = account,
                                money = money,
                                elevated = index == 0,
                                onCreate = {
                                    confirmStampKey += 1
                                    onConfirmAccount(account)
                                },
                                onEditOpening = { onEditAccountOpening(account) },
                                onIgnore = { onIgnoreAccount(account) },
                            )
                        }
                    }

                    if (openEvents.isNotEmpty()) {
                        item {
                            Text(
                                text = V3Strings.reviewNotificationsSection(language),
                                style = LedgerType.groupHeader,
                                color = colors.ink,
                                modifier = Modifier
                                    .padding(horizontal = LedgerSpace.lg)
                                    .semantics { heading() },
                            )
                        }
                        itemsIndexed(openEvents, key = { _, it -> "ev_${it.id}" }) { index, event ->
                            ReviewEventCard(
                                language = language,
                                event = event,
                                sourceName = resolveSourceName(event.packageName),
                                money = money,
                                elevated = unconfirmedAccounts.isEmpty() && index == 0,
                                onConfirm = {
                                    confirmStampKey += 1
                                    onConfirmEvent(event)
                                },
                                onEdit = { onEditEvent(event) },
                                onMoveToAccount = { onMoveToAccount(event) },
                                onDismiss = { onDismissEvent(event) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnconfirmedAccountCard(
    language: String,
    account: Account,
    money: MoneyFormat,
    elevated: Boolean,
    onCreate: () -> Unit,
    onEditOpening: () -> Unit,
    onIgnore: () -> Unit,
) {
    val colors = Ledger.colors
    LedgerCard(
        elevated = elevated,
        headerColor = colors.yellow,
        headerContentColor = colors.onYellow,
        header = {
            Text(
                text = account.name,
                style = LedgerType.groupHeader,
                fontWeight = FontWeight.Bold,
                color = colors.onYellow,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = V3Strings.walletUnconfirmedLabel(language),
                style = LedgerType.rowMeta,
                color = colors.onYellow,
            )
        },
        bodyPadding = PaddingValues(LedgerSpace.lg),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("review_account_card_${account.id}"),
    ) {
        Text(
            text = V3Strings.reviewAccountPrompt(language, account.name, money.magnitude(account.initialBalance)),
            style = LedgerType.rowTitle,
            color = colors.ink,
        )
        LedgerPrimaryButton(
            text = V3Strings.reviewAccountCreate(language),
            onClick = onCreate,
            elevated = false,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("review_account_confirm_${account.id}"),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            LedgerSecondaryButton(
                text = V3Strings.reviewAccountEditOpening(language),
                onClick = onEditOpening,
                modifier = Modifier.testTag("review_account_edit_${account.id}"),
            )
            LedgerSecondaryButton(
                text = V3Strings.reviewAccountIgnoreApp(language),
                onClick = onIgnore,
                contentColor = colors.inkMuted,
                modifier = Modifier.testTag("review_account_ignore_${account.id}"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewEventCard(
    language: String,
    event: PendingEvent,
    sourceName: String,
    money: MoneyFormat,
    elevated: Boolean,
    onConfirm: () -> Unit,
    onEdit: () -> Unit,
    onMoveToAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Ledger.colors
    val timeLabel = remember(event.postTime, language) {
        val locale = if (language == "en") Locale.US else Locale.forLanguageTag("id-ID")
        SimpleDateFormat("d MMM, HH:mm", locale).format(Date(event.postTime))
    }
    val amountText = event.suggestedAmount?.let { money.magnitude(it) }
    val suggestion = when {
        event.suggestedKind == "TRANSFER" && amountText != null ->
            V3Strings.reviewSuggestionTransfer(language, amountText, sourceName)
        event.suggestedKind == "INCOME" && amountText != null ->
            V3Strings.reviewSuggestionIncome(language, amountText, sourceName)
        event.suggestedKind == "EXPENSE" && amountText != null ->
            V3Strings.reviewSuggestionExpense(language, amountText, sourceName)
        else -> V3Strings.reviewSuggestionUnknown(language, sourceName)
    }
    val isTransferPrompt = event.suggestedKind == "TRANSFER" && event.suggestedAmount != null
    val canQuickConfirm = event.suggestedAmount != null &&
        (event.suggestedKind == "INCOME" || event.suggestedKind == "EXPENSE" || isTransferPrompt)

    LedgerCard(
        elevated = elevated,
        headerColor = colors.yellow,
        headerContentColor = colors.onYellow,
        header = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sourceName,
                    style = LedgerType.groupHeader,
                    fontWeight = FontWeight.Bold,
                    color = colors.onYellow,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = timeLabel,
                    style = LedgerType.rowMeta,
                    color = colors.onYellow,
                )
            }
        },
        bodyPadding = PaddingValues(LedgerSpace.lg),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("review_event_card_${event.id}"),
    ) {
        Text(
            text = listOf(event.title, event.body).filter { it.isNotBlank() }.joinToString(" - "),
            style = LedgerType.rowMeta,
            color = colors.inkMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        HorizontalDivider(thickness = LedgerStroke.rule, color = colors.rule)
        Text(
            text = suggestion,
            style = LedgerType.rowTitle,
            color = colors.ink,
        )
        if (isTransferPrompt) {
            LedgerPrimaryButton(
                text = V3Strings.reviewActionExpense(language),
                onClick = onConfirm,
                elevated = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_event_spending_${event.id}"),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                LedgerSecondaryButton(
                    text = V3Strings.reviewActionMoveToAccount(language),
                    onClick = onMoveToAccount,
                    modifier = Modifier.testTag("review_event_transfer_${event.id}"),
                )
                LedgerSecondaryButton(
                    text = V3Strings.reviewActionNotTx(language),
                    onClick = onDismiss,
                    contentColor = colors.stamp,
                    modifier = Modifier.testTag("review_event_dismiss_${event.id}"),
                )
            }
        } else {
            if (canQuickConfirm) {
                LedgerPrimaryButton(
                    text = V3Strings.reviewActionCorrect(language),
                    onClick = onConfirm,
                    elevated = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_event_confirm_${event.id}"),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                LedgerSecondaryButton(
                    text = V3Strings.reviewActionEdit(language),
                    onClick = onEdit,
                    modifier = Modifier.testTag("review_event_edit_${event.id}"),
                )
                LedgerSecondaryButton(
                    text = V3Strings.reviewActionNotTx(language),
                    onClick = onDismiss,
                    contentColor = colors.stamp,
                    modifier = Modifier.testTag("review_event_dismiss_${event.id}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditOpeningBalanceDialog(
    language: String,
    account: Account,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    val colors = Ledger.colors
    var raw by remember(account.id) {
        mutableStateOf(account.initialBalance.toLong().takeIf { it > 0L }?.toString().orEmpty())
    }
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .padding(horizontal = LedgerSpace.lg),
    ) {
        LedgerCard(
            elevated = false,
            headerColor = colors.headerBg,
            headerContentColor = colors.onHeaderBg,
            header = {
                Text(
                    text = V3Strings.reviewOpeningBalanceDialogTitle(language, account.name),
                    style = LedgerType.rowTitle,
                    color = colors.onHeaderBg,
                    modifier = Modifier.semantics { heading() },
                )
            },
            bodyPadding = PaddingValues(LedgerSpace.lg),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it.filter(Char::isDigit).take(13) },
                    label = { Text(V3Strings.fieldOpening(language)) },
                    placeholder = { Text(V3Strings.fieldOpeningHint(language)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahVisualTransformation(),
                    shape = LedgerShapes.field,
                    colors = reviewFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_opening_balance_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                ) {
                    LedgerSecondaryButton(
                        text = V3Strings.cancel(language),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    LedgerPrimaryButton(
                        text = V3Strings.reviewAccountCreate(language),
                        onClick = { onSave(raw.toDoubleOrNull() ?: 0.0) },
                        elevated = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmTransferDialog(
    language: String,
    sourceName: String,
    fromAccountId: Int,
    accounts: List<Account>,
    defaultAmount: Double,
    onDismiss: () -> Unit,
    onConfirm: (toAccountId: Int, amount: Double, fee: Double) -> Unit,
) {
    val colors = Ledger.colors
    val targets = remember(accounts, fromAccountId) {
        accounts.filter { !it.isArchived && it.id != fromAccountId }
    }
    var selectedToId by remember(targets) { mutableStateOf(targets.firstOrNull()?.id) }
    var feeText by remember { mutableStateOf("") }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .padding(horizontal = LedgerSpace.lg),
    ) {
        LedgerCard(
            elevated = false,
            headerColor = colors.headerBg,
            headerContentColor = colors.onHeaderBg,
            header = {
                Text(
                    text = V3Strings.reviewTransferDialogTitle(language, sourceName),
                    style = LedgerType.rowTitle,
                    color = colors.onHeaderBg,
                    modifier = Modifier.semantics { heading() },
                )
            },
            bodyPadding = PaddingValues(LedgerSpace.lg),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                Text(
                    text = V3Strings.fieldTo(language),
                    style = LedgerType.groupHeader,
                    color = colors.inkMuted,
                )
                if (targets.isEmpty()) {
                    Text(
                        text = V3Strings.problemText(language, com.example.domain.RecordProblem.NEED_TWO_ACCOUNTS),
                        style = LedgerType.rowMeta,
                        color = colors.stamp,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                    ) {
                        targets.forEach { acc ->
                            val selected = acc.id == selectedToId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedToId = acc.id },
                                label = { Text(acc.name, style = LedgerType.rowTitle) },
                                shape = LedgerShapes.chip,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.ink,
                                    selectedBorderColor = colors.ink,
                                    borderWidth = LedgerStroke.border,
                                    selectedBorderWidth = LedgerStroke.border,
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.card,
                                    labelColor = colors.ink,
                                    selectedContainerColor = colors.cobaltSoft,
                                    selectedLabelColor = colors.ink,
                                ),
                                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter(Char::isDigit).take(10) },
                        label = { Text(V3Strings.fieldFee(language)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = RupiahVisualTransformation(),
                        shape = LedgerShapes.field,
                        colors = reviewFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                ) {
                    LedgerSecondaryButton(
                        text = V3Strings.cancel(language),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    LedgerPrimaryButton(
                        text = V3Strings.reviewTransferSave(language),
                        onClick = {
                            val toId = selectedToId ?: return@LedgerPrimaryButton
                            onConfirm(toId, defaultAmount, feeText.toDoubleOrNull() ?: 0.0)
                        },
                        enabled = selectedToId != null && defaultAmount > 0.0,
                        elevated = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
