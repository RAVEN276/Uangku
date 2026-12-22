package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Budget
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.ui.FinanceViewModel
import com.example.ui.PlanBudgetItem
import com.example.ui.PlanLoad
import com.example.ui.PlanRecurringBillItem
import com.example.ui.PlanSavingGoalItem
import com.example.ui.PlanViewModel
import com.example.ui.design.AmountText
import com.example.ui.design.LeaderLine
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerDatePickerUtils
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerIcons
import com.example.ui.design.LedgerPrimaryButton
import com.example.ui.design.LedgerSecondaryButton
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.design.MotionPreset
import com.example.ui.design.ledgerSpec
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings
import kotlinx.coroutines.launch

enum class PlanSectionFilter { ALL, BUDGETS, GOALS, BILLS }

private const val BILL_DUE_SOON_MILLIS = 3L * 86_400_000L

/**
 * Rencana v3 tema kobalt-kuning-tinta: tiap anggaran, target, dan tagihan berupa kartu
 * berkepala warna sesuai keadaan (biru normal, kuning hampir lewat/perlu perhatian,
 * merah lewat batas, hijau lunas/tercapai), badan putih/permukaan, dan kaki warna lembut
 * untuk catatan. Keadaan selalu ditulis dalam teks juga.
 */
@Composable
fun BudgetScreen(
    viewModel: FinanceViewModel,
    planViewModel: PlanViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by viewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val state by planViewModel.state.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showBudgetSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<Budget?>(null) }

    var showGoalSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingGoal?>(null) }
    var goalTransferTarget by remember { mutableStateOf<Pair<PlanSavingGoalItem, Boolean>?>(null) }

    var showBillSheet by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<RecurringBill?>(null) }
    var billToPay by remember { mutableStateOf<RecurringBill?>(null) }

    fun showUndoSnackbar(message: String, onUndo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val res = snackbar.showSnackbar(
                message = message,
                actionLabel = V3Strings.undo(language),
                duration = SnackbarDuration.Long,
            )
            if (res == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    PlanContent(
        language = language,
        state = state,
        money = money,
        snackbar = snackbar,
        onRetry = planViewModel::retryLoad,
        onAddBudget = { editingBudget = null; showBudgetSheet = true },
        onEditBudget = { editingBudget = it; showBudgetSheet = true },
        onDeleteBudget = { budget ->
            planViewModel.deleteBudget(budget)
            showUndoSnackbar(V3Strings.planBudgetDeleted(language)) {
                planViewModel.restoreBudget(budget)
            }
        },
        onAddGoal = { editingGoal = null; showGoalSheet = true },
        onEditGoal = { editingGoal = it; showGoalSheet = true },
        onDeleteGoal = { item ->
            val linkedId = item.linkedAccount?.id
            planViewModel.deleteSavingGoal(item.goal)
            showUndoSnackbar(V3Strings.planGoalDeleted(language)) {
                planViewModel.restoreSavingGoal(item.goal, linkedId)
            }
        },
        onCreateGoalAccount = { goal -> planViewModel.createSavingsAccountForLegacyGoal(goal) },
        onDepositGoal = { item -> goalTransferTarget = item to true },
        onWithdrawGoal = { item -> goalTransferTarget = item to false },
        onAddBill = { editingBill = null; showBillSheet = true },
        onEditBill = { editingBill = it; showBillSheet = true },
        onDeleteBill = { bill ->
            planViewModel.deleteRecurringBill(bill)
            showUndoSnackbar(V3Strings.planBillDeleted(language)) {
                planViewModel.restoreRecurringBill(bill)
            }
        },
        onPayBill = { bill ->
            val ready = state as? PlanLoad.Ready
            val activeAccounts = ready?.activeAccounts.orEmpty()
            if (activeAccounts.size <= 1) {
                val accountId = activeAccounts.firstOrNull()?.id ?: DEFAULT_ACCOUNT_ID
                planViewModel.markBillPaid(bill, accountId) { tx, prevClaimed ->
                    showUndoSnackbar(V3Strings.planBillPaidMessage(language, bill.title)) {
                        planViewModel.undoBillPayment(bill, prevClaimed, tx)
                    }
                }
            } else {
                billToPay = bill
            }
        },
        modifier = modifier,
    )

    val ready = state as? PlanLoad.Ready
    if (showBudgetSheet && ready != null) {
        BudgetEditSheet(
            language = language,
            currency = currency,
            money = money,
            existingBudgets = ready.budgets.map { it.budget },
            editing = editingBudget,
            onDismiss = { showBudgetSheet = false },
            onSave = { cat, limit, threshold ->
                planViewModel.saveBudget(cat, limit, threshold)
                showBudgetSheet = false
            },
        )
    }

    if (showGoalSheet && ready != null) {
        SavingGoalEditSheet(
            language = language,
            currency = currency,
            money = money,
            accounts = ready.activeAccounts,
            editing = editingGoal,
            initialTargetDateMillis = editingGoal?.let { planViewModel.goalTargetMillisFor(it.id) },
            initialReminderEnabled = editingGoal?.let { planViewModel.isGoalReminderEnabled(it.id) } ?: false,
            onDismiss = { showGoalSheet = false },
            onCreate = { title, target, date, cat, existingAccId, targetMillis, notify ->
                planViewModel.createSavingGoal(title, target, date, cat, existingAccId, targetMillis, notify)
                showGoalSheet = false
            },
            onUpdate = { updated, targetMillis, notify ->
                planViewModel.updateSavingGoal(updated, targetMillis, notify)
                showGoalSheet = false
            },
        )
    }

    val activeGoalTransfer = goalTransferTarget
    if (activeGoalTransfer != null && ready != null) {
        val (item, isDeposit) = activeGoalTransfer
        val goalAccId = item.linkedAccount?.id
        if (goalAccId != null) {
            GoalTransferSheet(
                language = language,
                currency = currency,
                money = money,
                item = item,
                isDeposit = isDeposit,
                accounts = ready.activeAccounts,
                balances = ready.accountBalances,
                onDismiss = { goalTransferTarget = null },
                onSubmit = { otherAccId, amountIdr ->
                    val prevGoal = item.goal
                    planViewModel.transferForSavingGoal(
                        goal = prevGoal,
                        goalAccountId = goalAccId,
                        counterpartAccountId = otherAccId,
                        amount = amountIdr,
                        isDeposit = isDeposit,
                    ) { transfer ->
                        showUndoSnackbar(V3Strings.planGoalTransferRecorded(language, isDeposit)) {
                            planViewModel.undoGoalTransfer(transfer, prevGoal)
                        }
                    }
                    goalTransferTarget = null
                },
            )
        }
    }

    if (showBillSheet) {
        RecurringBillEditSheet(
            language = language,
            currency = currency,
            money = money,
            editing = editingBill,
            initialReminderEnabled = editingBill?.let { planViewModel.isBillReminderEnabled(it.id) } ?: true,
            onDismiss = { showBillSheet = false },
            onCreate = { title, amount, cat, cycle, due, notify ->
                planViewModel.addRecurringBill(title, amount, cat, cycle, due, notify)
                showBillSheet = false
            },
            onUpdate = { updated, notify ->
                planViewModel.updateRecurringBill(updated, notify)
                showBillSheet = false
            },
        )
    }

    val payingBill = billToPay
    if (payingBill != null && ready != null) {
        BillPayAccountSheet(
            language = language,
            money = money,
            bill = payingBill,
            accounts = ready.activeAccounts,
            balances = ready.accountBalances,
            onDismiss = { billToPay = null },
            onConfirm = { accId ->
                planViewModel.markBillPaid(payingBill, accId) { tx, prevClaimed ->
                    showUndoSnackbar(V3Strings.planBillPaidMessage(language, payingBill.title)) {
                        planViewModel.undoBillPayment(payingBill, prevClaimed, tx)
                    }
                }
                billToPay = null
            },
        )
    }
}

@Composable
fun PlanContent(
    language: String,
    state: PlanLoad,
    money: MoneyFormat,
    snackbar: SnackbarHostState,
    onRetry: () -> Unit,
    onAddBudget: () -> Unit,
    onEditBudget: (Budget) -> Unit,
    onDeleteBudget: (Budget) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingGoal) -> Unit,
    onDeleteGoal: (PlanSavingGoalItem) -> Unit,
    onCreateGoalAccount: (SavingGoal) -> Unit,
    onDepositGoal: (PlanSavingGoalItem) -> Unit,
    onWithdrawGoal: (PlanSavingGoalItem) -> Unit,
    onAddBill: () -> Unit,
    onEditBill: (RecurringBill) -> Unit,
    onDeleteBill: (RecurringBill) -> Unit,
    onPayBill: (RecurringBill) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    var filter by remember { mutableStateOf(PlanSectionFilter.ALL) }

    Scaffold(
        containerColor = colors.paper,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .testTag("plan_screen"),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = LedgerSpace.contentMaxWidth)
                    .testTag("plan_lazy_list"),
                contentPadding = PaddingValues(bottom = LedgerSpace.xl),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                item {
                    LedgerHeaderBand(
                        containerColor = colors.headerBg,
                        contentColor = colors.onHeaderBg,
                        contentPadding = PaddingValues(
                            horizontal = LedgerSpace.lg,
                            vertical = LedgerSpace.md,
                        ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding(),
                        ) {
                            Text(
                                text = V3Strings.planTitle(language),
                                style = LedgerType.screenTitle,
                                color = colors.onHeaderBg,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = LedgerSpace.lg),
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    ) {
                        listOf(
                            PlanSectionFilter.ALL to V3Strings.planFilterAll(language),
                            PlanSectionFilter.BUDGETS to V3Strings.planSectionBudgets(language),
                            PlanSectionFilter.GOALS to V3Strings.planSectionGoals(language),
                            PlanSectionFilter.BILLS to V3Strings.planSectionBills(language),
                        ).forEach { (key, label) ->
                            val selected = filter == key
                            FilterChip(
                                selected = selected,
                                onClick = { filter = key },
                                label = { Text(label, style = LedgerType.rowMeta, maxLines = 1) },
                                shape = LedgerShapes.chip,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.card,
                                    labelColor = colors.ink,
                                    selectedContainerColor = colors.cobaltSoft,
                                    selectedLabelColor = colors.ink,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = colors.ink,
                                    selectedBorderColor = colors.ink,
                                    borderWidth = LedgerStroke.border,
                                    selectedBorderWidth = LedgerStroke.border,
                                ),
                                modifier = Modifier
                                    .heightIn(min = LedgerSpace.touchTarget)
                                    .testTag("plan_filter_${key.name.lowercase()}"),
                            )
                        }
                    }
                }

                when (state) {
                    PlanLoad.Loading -> {
                        item {
                            LedgerStatusCard(title = V3Strings.planLoading(language))
                        }
                    }

                    is PlanLoad.Failed -> {
                        item {
                            LedgerStatusCard(
                                title = V3Strings.planFailed(language),
                                body = V3Strings.bookFailedBody(language, state.cause),
                                actionLabel = V3Strings.retry(language),
                                onAction = onRetry,
                            )
                        }
                    }

                    is PlanLoad.Ready -> {
                        if (filter == PlanSectionFilter.ALL || filter == PlanSectionFilter.BUDGETS) {
                            item {
                                PlanSectionHeader(
                                    title = V3Strings.planSectionBudgets(language),
                                    actionLabel = V3Strings.planAddBudget(language),
                                    actionTag = "plan_add_budget_button",
                                    onAction = onAddBudget,
                                )
                            }
                            if (state.budgets.isEmpty()) {
                                item {
                                    PlanEmptySectionCard(
                                        message = V3Strings.planBudgetEmpty(language),
                                        actionLabel = V3Strings.planAddBudget(language),
                                        onAction = onAddBudget,
                                        tag = "plan_empty_budgets",
                                    )
                                }
                            } else {
                                items(state.budgets, key = { "budget_${it.budget.category}" }) { item ->
                                    PlanBudgetCard(
                                        language = language,
                                        item = item,
                                        money = money,
                                        onEdit = { onEditBudget(item.budget) },
                                        onDelete = { onDeleteBudget(item.budget) },
                                    )
                                }
                            }
                        }

                        if (filter == PlanSectionFilter.ALL || filter == PlanSectionFilter.GOALS) {
                            item {
                                PlanSectionHeader(
                                    title = V3Strings.planSectionGoals(language),
                                    actionLabel = V3Strings.planAddGoal(language),
                                    actionTag = "plan_add_goal_button",
                                    onAction = onAddGoal,
                                )
                            }
                            if (state.savingGoals.isEmpty()) {
                                item {
                                    PlanEmptySectionCard(
                                        message = V3Strings.planGoalEmpty(language),
                                        actionLabel = V3Strings.planAddGoal(language),
                                        onAction = onAddGoal,
                                        tag = "plan_empty_goals",
                                    )
                                }
                            } else {
                                items(state.savingGoals, key = { "goal_${it.goal.id}" }) { item ->
                                    PlanSavingGoalCard(
                                        language = language,
                                        item = item,
                                        money = money,
                                        onEdit = { onEditGoal(item.goal) },
                                        onDelete = { onDeleteGoal(item) },
                                        onCreateAccount = { onCreateGoalAccount(item.goal) },
                                        onDeposit = { onDepositGoal(item) },
                                        onWithdraw = { onWithdrawGoal(item) },
                                    )
                                }
                            }
                        }

                        if (filter == PlanSectionFilter.ALL || filter == PlanSectionFilter.BILLS) {
                            item {
                                PlanSectionHeader(
                                    title = V3Strings.planSectionBills(language),
                                    actionLabel = V3Strings.planAddBill(language),
                                    actionTag = "plan_add_bill_button",
                                    onAction = onAddBill,
                                )
                            }
                            if (state.recurringBills.isEmpty()) {
                                item {
                                    PlanEmptySectionCard(
                                        message = V3Strings.planBillEmpty(language),
                                        actionLabel = V3Strings.planAddBill(language),
                                        onAction = onAddBill,
                                        tag = "plan_empty_bills",
                                    )
                                }
                            } else {
                                items(state.recurringBills, key = { "bill_${it.bill.id}" }) { item ->
                                    PlanRecurringBillCard(
                                        language = language,
                                        item = item,
                                        money = money,
                                        onEdit = { onEditBill(item.bill) },
                                        onDelete = { onDeleteBill(item.bill) },
                                        onPay = { onPayBill(item.bill) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanSectionHeader(
    title: String,
    actionLabel: String,
    actionTag: String,
    onAction: () -> Unit,
) {
    val colors = Ledger.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .padding(top = LedgerSpace.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = LedgerType.groupHeader,
            color = colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier
                .heightIn(min = LedgerSpace.touchTarget)
                .testTag(actionTag),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.cobalt)
            Spacer(Modifier.width(LedgerSpace.xs))
            Text(
                text = actionLabel,
                style = LedgerType.rowTitle,
                color = colors.cobalt,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlanEmptySectionCard(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    tag: String,
) {
    val colors = Ledger.colors
    LedgerCard(
        elevated = false,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag(tag),
    ) {
        Text(message, style = LedgerType.rowMeta, color = colors.inkMuted)
        LedgerSecondaryButton(
            text = actionLabel,
            onClick = onAction,
        )
    }
}

@Composable
private fun PlanBudgetCard(
    language: String,
    item: PlanBudgetItem,
    money: MoneyFormat,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = Ledger.colors
    val label = when (item.budget.category) {
        "ALL" -> V3Strings.planBudgetMonthlyLabel(language)
        "DAILY" -> V3Strings.planBudgetDailyLabel(language)
        else -> AppStrings.translateCategory(item.budget.category, language)
    }
    val targetFraction = if (item.budget.limitAmount > 0.0) {
        (item.spent / item.budget.limitAmount).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val progress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = ledgerSpec(MotionPreset.Data),
        label = "plan_budget_progress",
    )
    val nearlyReached = !item.exceeded && item.percent >= item.budget.alertThresholdPercent
    val (headerBg, headerFg, footerBg, barColor, stateLabel) = when {
        item.exceeded -> PlanCardPalette(
            headerBg = colors.stamp,
            headerFg = colors.onStamp,
            footerBg = colors.stampContainer,
            barColor = colors.stamp,
            stateLabel = if (language == "en") "Exceeded" else "Lewat batas",
        )
        nearlyReached -> PlanCardPalette(
            headerBg = colors.yellow,
            headerFg = colors.onYellow,
            footerBg = colors.yellowSoft,
            barColor = colors.yellow,
            stateLabel = if (language == "en") "Nearly reached" else "Hampir lewat",
        )
        else -> PlanCardPalette(
            headerBg = colors.headerBg,
            headerFg = colors.onHeaderBg,
            footerBg = colors.cobaltSoft,
            barColor = colors.cobalt,
            stateLabel = if (language == "en") "Normal" else "Normal",
        )
    }
    val statusText = if (item.exceeded) {
        V3Strings.planBudgetOverText(
            lang = language,
            overBy = money.magnitude(item.spent - item.budget.limitAmount),
            limit = money.magnitude(item.budget.limitAmount),
            percent = item.percent,
        )
    } else {
        V3Strings.planBudgetWithinText(
            lang = language,
            remaining = money.magnitude(item.remaining.coerceAtLeast(0.0)),
            limit = money.magnitude(item.budget.limitAmount),
            percent = item.percent,
        )
    }

    LedgerCard(
        elevated = false,
        headerColor = headerBg,
        headerContentColor = headerFg,
        header = {
            Text(
                text = label,
                style = LedgerType.groupHeader,
                color = headerFg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(LedgerSpace.sm))
            Text(
                text = stateLabel,
                style = LedgerType.rowMeta,
                color = headerFg,
                fontWeight = FontWeight.Bold,
            )
        },
        footerColor = footerBg,
        footerContentColor = colors.ink,
        footer = {
            Text(
                text = statusText,
                style = LedgerType.rowMeta,
                color = colors.ink,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("plan_budget_card_${item.budget.category}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeaderLine(
                modifier = Modifier.weight(1f),
                leaderColor = colors.leader,
                title = {
                    Text(
                        text = if (language == "en") "Spent" else "Terpakai",
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                },
                amount = {
                    AmountText(
                        amount = item.spent,
                        kind = AmountKind.EXPENSE,
                        money = money,
                        style = LedgerType.amount,
                    )
                },
            )
            IconButton(onClick = onEdit, modifier = Modifier.testTag("plan_edit_budget_${item.budget.category}")) {
                Icon(Icons.Filled.Edit, contentDescription = AppStrings.edit(language), tint = colors.ink, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("plan_delete_budget_${item.budget.category}")) {
                Icon(LedgerIcons.DeleteOutline, contentDescription = AppStrings.delete(language), tint = colors.stamp, modifier = Modifier.size(18.dp))
            }
        }
        PlanDataProgressBar(fraction = progress, fillColor = barColor, trackColor = colors.cardPressed, borderColor = colors.ink)
    }
}

@Composable
private fun PlanSavingGoalCard(
    language: String,
    item: PlanSavingGoalItem,
    money: MoneyFormat,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCreateAccount: () -> Unit,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val colors = Ledger.colors
    val targetFraction = if (item.goal.targetAmount > 0.0) {
        (item.collectedAmount / item.goal.targetAmount).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val progress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = ledgerSpec(MotionPreset.Data),
        label = "plan_goal_progress",
    )
    val palette = when {
        item.percent >= 100 -> PlanCardPalette(
            headerBg = colors.green,
            headerFg = colors.onGreen,
            footerBg = colors.greenContainer,
            barColor = colors.green,
            stateLabel = if (language == "en") "Reached" else "Tercapai",
        )
        item.linkedAccount == null -> PlanCardPalette(
            headerBg = colors.yellow,
            headerFg = colors.onYellow,
            footerBg = colors.yellowSoft,
            barColor = colors.cobalt,
            stateLabel = if (language == "en") "Needs account" else "Perlu rekening",
        )
        else -> PlanCardPalette(
            headerBg = colors.headerBg,
            headerFg = colors.onHeaderBg,
            footerBg = colors.cobaltSoft,
            barColor = colors.cobalt,
            stateLabel = if (language == "en") "In progress" else "Berjalan",
        )
    }
    val accountNote = if (item.linkedAccount != null) {
        V3Strings.planGoalLinkedAccount(language, item.linkedAccount.name)
    } else {
        V3Strings.planGoalLegacyNote(language)
    }
    val dateSuffix = item.goal.targetDate.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()

    LedgerCard(
        elevated = false,
        headerColor = palette.headerBg,
        headerContentColor = palette.headerFg,
        header = {
            Text(
                text = item.goal.title,
                style = LedgerType.groupHeader,
                color = palette.headerFg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(LedgerSpace.sm))
            Text(
                text = palette.stateLabel,
                style = LedgerType.rowMeta,
                color = palette.headerFg,
                fontWeight = FontWeight.Bold,
            )
        },
        footerColor = palette.footerBg,
        footerContentColor = colors.ink,
        footer = {
            Text(
                text = "$accountNote$dateSuffix",
                style = LedgerType.rowMeta,
                color = colors.ink,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("plan_goal_card_${item.goal.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeaderLine(
                modifier = Modifier.weight(1f),
                leaderColor = colors.leader,
                title = {
                    Text(
                        text = if (language == "en") "Saved" else "Terkumpul",
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                },
                amount = {
                    AmountText(
                        amount = item.collectedAmount,
                        kind = AmountKind.BALANCE,
                        money = money,
                        style = LedgerType.amount,
                    )
                },
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = AppStrings.edit(language), tint = colors.ink, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("plan_delete_goal_${item.goal.id}")) {
                Icon(LedgerIcons.DeleteOutline, contentDescription = AppStrings.delete(language), tint = colors.stamp, modifier = Modifier.size(18.dp))
            }
        }

        PlanDataProgressBar(fraction = progress, fillColor = palette.barColor, trackColor = colors.cardPressed, borderColor = colors.ink)

        Text(
            text = V3Strings.planGoalProgress(
                lang = language,
                saved = money.magnitude(item.collectedAmount),
                target = money.magnitude(item.goal.targetAmount),
                percent = item.percent,
            ),
            style = LedgerType.rowMeta,
            color = colors.ink,
        )

        if (item.linkedAccount == null) {
            LedgerSecondaryButton(
                text = V3Strings.planGoalCreateAccount(language),
                onClick = onCreateAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_goal_create_account_${item.goal.id}"),
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                LedgerPrimaryButton(
                    text = V3Strings.planGoalDeposit(language),
                    onClick = onDeposit,
                    elevated = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plan_goal_deposit_${item.goal.id}"),
                )
                LedgerSecondaryButton(
                    text = V3Strings.planGoalWithdraw(language),
                    onClick = onWithdraw,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plan_goal_withdraw_${item.goal.id}"),
                )
            }
        }
    }
}

@Composable
private fun PlanRecurringBillCard(
    language: String,
    item: PlanRecurringBillItem,
    money: MoneyFormat,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPay: () -> Unit,
) {
    val colors = Ledger.colors
    val cycleLabel = when {
        item.bill.billingCycle.contains("minggu", ignoreCase = true) -> V3Strings.planBillCycleWeekly(language)
        item.bill.billingCycle.contains("tahun", ignoreCase = true) -> V3Strings.planBillCycleYearly(language)
        else -> V3Strings.planBillCycleMonthly(language)
    }
    val resolvedDueDate = LedgerDatePickerUtils.resolveBillDisplayDate(
        rawDueDate = item.bill.dueDate,
        cycle = item.bill.billingCycle,
        isPaidThisCycle = item.isPaidThisCycle,
        language = language,
    )
    val todayMillis = remember { LedgerDatePickerUtils.todayUtcMidnight() }
    val dueMillis = remember(item.bill.dueDate) {
        LedgerDatePickerUtils.parseExistingDateMillis(item.bill.dueDate)
    }
    val overdue = !item.isPaidThisCycle && dueMillis != null && dueMillis < todayMillis
    val dueSoon = !item.isPaidThisCycle && dueMillis != null && !overdue && (dueMillis - todayMillis) <= BILL_DUE_SOON_MILLIS

    val palette = when {
        item.isPaidThisCycle -> PlanCardPalette(
            headerBg = colors.green,
            headerFg = colors.onGreen,
            footerBg = colors.greenContainer,
            barColor = colors.green,
            stateLabel = V3Strings.planBillPaidStatus(language),
        )
        overdue -> PlanCardPalette(
            headerBg = colors.stamp,
            headerFg = colors.onStamp,
            footerBg = colors.stampContainer,
            barColor = colors.stamp,
            stateLabel = if (language == "en") "Overdue" else "Lewat jatuh tempo",
        )
        dueSoon -> PlanCardPalette(
            headerBg = colors.yellow,
            headerFg = colors.onYellow,
            footerBg = colors.yellowSoft,
            barColor = colors.yellow,
            stateLabel = if (language == "en") "Due soon" else "Segera jatuh tempo",
        )
        else -> PlanCardPalette(
            headerBg = colors.headerBg,
            headerFg = colors.onHeaderBg,
            footerBg = colors.cobaltSoft,
            barColor = colors.cobalt,
            stateLabel = if (language == "en") "Unpaid" else "Belum dibayar",
        )
    }

    LedgerCard(
        elevated = false,
        headerColor = palette.headerBg,
        headerContentColor = palette.headerFg,
        header = {
            Text(
                text = item.bill.title,
                style = LedgerType.groupHeader,
                color = palette.headerFg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(LedgerSpace.sm))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                if (item.isPaidThisCycle) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = palette.headerFg,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = palette.stateLabel,
                    style = LedgerType.rowMeta,
                    color = palette.headerFg,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        footerColor = palette.footerBg,
        footerContentColor = colors.ink,
        footer = {
            Text(
                text = "$resolvedDueDate | $cycleLabel | ${AppStrings.translateCategory(item.bill.category, language)}",
                style = LedgerType.rowMeta,
                color = colors.ink,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("plan_bill_card_${item.bill.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeaderLine(
                modifier = Modifier.weight(1f),
                leaderColor = colors.leader,
                title = {
                    Text(
                        text = if (language == "en") "Amount" else "Nominal",
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                },
                amount = {
                    AmountText(
                        amount = item.bill.amount,
                        kind = AmountKind.EXPENSE,
                        money = money,
                        style = LedgerType.amount,
                    )
                },
            )
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = AppStrings.edit(language), tint = colors.ink, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("plan_delete_bill_${item.bill.id}")) {
                Icon(LedgerIcons.DeleteOutline, contentDescription = AppStrings.delete(language), tint = colors.stamp, modifier = Modifier.size(18.dp))
            }
        }

        if (item.isPaidThisCycle) {
            LedgerSecondaryButton(
                text = V3Strings.planBillPayAgain(language),
                onClick = onPay,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_bill_pay_${item.bill.id}"),
            )
        } else {
            LedgerPrimaryButton(
                text = V3Strings.planBillMarkPaid(language),
                onClick = onPay,
                elevated = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_bill_pay_${item.bill.id}"),
            )
        }
    }
}

private data class PlanCardPalette(
    val headerBg: Color,
    val headerFg: Color,
    val footerBg: Color,
    val barColor: Color,
    val stateLabel: String,
)

@Composable
private fun PlanDataProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    borderColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(LedgerShapes.chip)
            .background(trackColor)
            .border(BorderStroke(LedgerStroke.rule, borderColor), LedgerShapes.chip),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(10.dp)
                    .background(fillColor),
            )
        }
    }
}
