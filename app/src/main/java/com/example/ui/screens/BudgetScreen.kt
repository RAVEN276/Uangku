package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import com.example.ui.design.LedgerIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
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
import com.example.ui.design.LedgerDatePickerUtils
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerType
import com.example.ui.design.MotionPreset
import com.example.ui.design.ledgerSpec
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings
import kotlinx.coroutines.launch

enum class PlanSectionFilter { ALL, BUDGETS, GOALS, BILLS }

/**
 * Rencana v3 dalam gaya Buku Kas: anggaran, target menabung berbasis rekening & transfer,
 * dan tagihan rutin dengan pencatatan pembayaran yang bisa dibatalkan.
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
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = modifier
            .fillMaxSize()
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
                    .statusBarsPadding()
                    .testTag("plan_lazy_list"),
                contentPadding = PaddingValues(bottom = LedgerSpace.xl),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg)
                            .padding(top = LedgerSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    ) {
                        Text(
                            text = V3Strings.planTitle(language),
                            style = LedgerType.screenTitle,
                            color = colors.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            listOf(
                                PlanSectionFilter.ALL to V3Strings.planFilterAll(language),
                                PlanSectionFilter.BUDGETS to V3Strings.planSectionBudgets(language),
                                PlanSectionFilter.GOALS to V3Strings.planSectionGoals(language),
                                PlanSectionFilter.BILLS to V3Strings.planSectionBills(language),
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = filter == key,
                                    onClick = { filter = key },
                                    label = { Text(label, style = LedgerType.rowMeta, maxLines = 1) },
                                    shape = LedgerShapes.chip,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.card,
                                        labelColor = colors.ink,
                                        selectedContainerColor = colors.greenContainer,
                                        selectedLabelColor = colors.onGreenContainer,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = LedgerSpace.touchTarget)
                                        .testTag("plan_filter_${key.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                when (state) {
                    PlanLoad.Loading -> {
                        item {
                            PlanMessageCard(
                                title = V3Strings.planLoading(language),
                                body = null,
                            )
                        }
                    }

                    is PlanLoad.Failed -> {
                        item {
                            PlanMessageCard(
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
            color = colors.inkMuted,
            modifier = Modifier.semantics { heading() },
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier
                .heightIn(min = LedgerSpace.touchTarget)
                .testTag(actionTag),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.green)
            Spacer(Modifier.width(LedgerSpace.xs))
            Text(actionLabel, style = LedgerType.rowTitle, color = colors.green, maxLines = 1)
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
    Surface(
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            Text(message, style = LedgerType.rowMeta, color = colors.inkMuted)
            OutlinedButton(
                onClick = onAction,
                shape = LedgerShapes.button,
                border = BorderStroke(1.dp, colors.rule),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card, contentColor = colors.green),
                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
            ) {
                Text(actionLabel, style = LedgerType.rowTitle)
            }
        }
    }
}

@Composable
private fun PlanMessageCard(
    title: String,
    body: String?,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = Ledger.colors
    Surface(
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg),
    ) {
        Column(
            modifier = Modifier.padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            Text(title, style = LedgerType.rowTitle, color = colors.ink)
            if (!body.isNullOrBlank()) {
                Text(body, style = LedgerType.rowMeta, color = colors.inkMuted)
            }
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(actionLabel, style = LedgerType.rowTitle)
                }
            }
        }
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
    val barColor = if (item.exceeded) colors.stamp else colors.green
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

    Surface(
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("plan_budget_card_${item.budget.category}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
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
                            text = label,
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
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
                    Icon(Icons.Filled.Edit, contentDescription = AppStrings.edit(language), tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("plan_delete_budget_${item.budget.category}")) {
                    Icon(LedgerIcons.DeleteOutline, contentDescription = AppStrings.delete(language), tint = colors.stamp, modifier = Modifier.size(18.dp))
                }
            }

            PlanDataProgressBar(fraction = progress, fillColor = barColor, trackColor = colors.cardPressed)

            Text(
                text = statusText,
                style = LedgerType.rowMeta,
                color = if (item.exceeded) colors.stamp else colors.inkMuted,
            )
        }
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

    Surface(
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("plan_goal_card_${item.goal.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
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
                            text = item.goal.title,
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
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
                    Icon(Icons.Filled.Edit, contentDescription = AppStrings.edit(language), tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("plan_delete_goal_${item.goal.id}")) {
                    Icon(LedgerIcons.DeleteOutline, contentDescription = AppStrings.delete(language), tint = colors.stamp, modifier = Modifier.size(18.dp))
                }
            }

            PlanDataProgressBar(fraction = progress, fillColor = colors.green, trackColor = colors.cardPressed)

            val accountNote = if (item.linkedAccount != null) {
                V3Strings.planGoalLinkedAccount(language, item.linkedAccount.name)
            } else {
                V3Strings.planGoalLegacyNote(language)
            }
            val dateSuffix = item.goal.targetDate.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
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
            Text(
                text = "$accountNote$dateSuffix",
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
            )

            if (item.linkedAccount == null) {
                OutlinedButton(
                    onClick = onCreateAccount,
                    shape = LedgerShapes.button,
                    border = BorderStroke(1.dp, colors.rule),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card, contentColor = colors.green),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("plan_goal_create_account_${item.goal.id}"),
                ) {
                    Text(V3Strings.planGoalCreateAccount(language), style = LedgerType.rowTitle)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                ) {
                    Button(
                        onClick = onDeposit,
                        shape = LedgerShapes.button,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("plan_goal_deposit_${item.goal.id}"),
                    ) {
                        Text(V3Strings.planGoalDeposit(language), style = LedgerType.rowTitle)
                    }
                    OutlinedButton(
                        onClick = onWithdraw,
                        shape = LedgerShapes.button,
                        border = BorderStroke(1.dp, colors.rule),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card, contentColor = colors.ink),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("plan_goal_withdraw_${item.goal.id}"),
                    ) {
                        Text(V3Strings.planGoalWithdraw(language), style = LedgerType.rowTitle)
                    }
                }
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

    Surface(
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .testTag("plan_bill_card_${item.bill.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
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
                            text = item.bill.title,
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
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
                    Icon(Icons.Filled.Edit, contentDescription = AppStrings.edit(language), tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("plan_delete_bill_${item.bill.id}")) {
                    Icon(LedgerIcons.DeleteOutline, contentDescription = AppStrings.delete(language), tint = colors.stamp, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val resolvedDueDate = LedgerDatePickerUtils.resolveBillDisplayDate(
                        rawDueDate = item.bill.dueDate,
                        cycle = item.bill.billingCycle,
                        isPaidThisCycle = item.isPaidThisCycle,
                        language = language,
                    )
                    Text(
                        text = "$resolvedDueDate · $cycleLabel · ${AppStrings.translateCategory(item.bill.category, language)}",
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                    if (item.isPaidThisCycle) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                            Text(
                                text = V3Strings.planBillPaidStatus(language),
                                style = LedgerType.rowMeta,
                                color = colors.green,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(LedgerSpace.sm))
                if (item.isPaidThisCycle) {
                    OutlinedButton(
                        onClick = onPay,
                        shape = LedgerShapes.button,
                        border = BorderStroke(1.dp, colors.rule),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.card, contentColor = colors.ink),
                        modifier = Modifier
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("plan_bill_pay_${item.bill.id}"),
                    ) {
                        Text(V3Strings.planBillPayAgain(language), style = LedgerType.rowMeta)
                    }
                } else {
                    Button(
                        onClick = onPay,
                        shape = LedgerShapes.button,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                        modifier = Modifier
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("plan_bill_pay_${item.bill.id}"),
                    ) {
                        Text(V3Strings.planBillMarkPaid(language), style = LedgerType.rowTitle)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanDataProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(trackColor),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(fillColor),
            )
        }
    }
}
