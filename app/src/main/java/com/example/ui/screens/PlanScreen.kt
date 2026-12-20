package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.AmountKind
import com.example.domain.BillStatus
import com.example.domain.BudgetStatus
import com.example.domain.GoalStatus
import com.example.domain.MoneyFormat
import com.example.domain.PlanRules
import com.example.ui.FinanceViewModel
import com.example.ui.PlanLoad
import com.example.ui.PlanViewModel
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerRow
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerType
import com.example.ui.design.MotionPreset
import com.example.ui.design.ledgerSpec
import com.example.ui.util.V3Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Yang bisa dilakukan dari daftar Rencana. */
sealed interface PlanAction {
    data class EditBudget(val budget: Budget?) : PlanAction
    data class EditGoal(val goal: SavingGoal?) : PlanAction
    data class MoveGoal(val goal: SavingGoal, val deposit: Boolean) : PlanAction
    data class AttachGoal(val goal: SavingGoal) : PlanAction
    data class EditBill(val bill: RecurringBill?) : PlanAction
    data class PayBill(val bill: RecurringBill) : PlanAction
}

/** Rencana: hal yang terjadi ke depan. Anggaran, target menabung, dan tagihan rutin. */
@Composable
fun PlanScreen(
    financeViewModel: FinanceViewModel,
    planViewModel: PlanViewModel = viewModel(),
) {
    val language by financeViewModel.appLanguage.collectAsStateWithLifecycle()
    val currency by financeViewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by financeViewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val state by planViewModel.state.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf<PlanAction?>(null) }
    val ready = state as? PlanLoad.Ready
    val active = ready?.accounts.orEmpty().filter { !it.isArchived }

    fun offerUndo(message: String, undo: () -> Unit) = showUndo(scope, snackbar, language, message, undo)

    fun pay(bill: RecurringBill, accountId: Int) {
        planViewModel.payBill(bill, accountId, V3Strings.billPayNote(language, bill.title)) { payment ->
            offerUndo(V3Strings.billRecorded(language)) { planViewModel.undoPayment(payment) }
        }
    }

    PlanContent(
        language = language,
        state = state,
        money = money,
        now = System.currentTimeMillis(),
        snackbar = snackbar,
        onAction = { action ->
            // Satu rekening saja: tidak ada yang perlu dipilih.
            if (action is PlanAction.PayBill && active.size == 1) pay(action.bill, active.first().id)
            else open = action
        },
        onRetry = planViewModel::retryLoad,
    )

    if (ready == null) return
    val close = { open = null }
    when (val action = open) {
        null -> Unit
        is PlanAction.EditBudget -> BudgetSheet(
            language = language,
            existing = action.budget,
            takenCategories = ready.budgets.map { it.category }.toSet(),
            onDismiss = close,
            onSave = { planViewModel.saveBudget(it); close() },
            onDelete = {
                action.budget?.let { budget ->
                    close()
                    planViewModel.deleteBudget(budget)
                    offerUndo(V3Strings.budgetDeleted(language)) { planViewModel.saveBudget(budget) }
                }
            },
        )
        is PlanAction.EditGoal -> GoalSheet(
            language = language,
            existing = action.goal,
            onDismiss = close,
            onCreate = { title, target, date, saved -> planViewModel.createGoal(title, target, date, saved); close() },
            onUpdate = { planViewModel.updateGoal(it); close() },
            onDelete = {
                action.goal?.let { goal ->
                    close()
                    planViewModel.deleteGoal(goal)
                    offerUndo(V3Strings.goalDeleted(language)) { planViewModel.restoreGoal(goal) }
                }
            },
        )
        is PlanAction.MoveGoal -> GoalMoveSheet(
            language = language,
            goal = action.goal,
            deposit = action.deposit,
            others = active.filter { it.id != action.goal.accountId },
            onDismiss = close,
            onMove = { other, amount ->
                val name = action.goal.title
                if (action.deposit) {
                    planViewModel.deposit(action.goal, other, amount, V3Strings.goalDepositNote(language, name))
                } else {
                    planViewModel.withdraw(action.goal, other, amount, V3Strings.goalWithdrawNote(language, name))
                }
                close()
            },
        )
        is PlanAction.AttachGoal -> GoalAttachSheet(
            language = language,
            goal = action.goal,
            onDismiss = close,
            onAttach = { planViewModel.attachAccount(action.goal, it); close() },
        )
        is PlanAction.EditBill -> BillSheet(
            language = language,
            existing = action.bill,
            onDismiss = close,
            onSave = { planViewModel.saveBill(it); close() },
            onDelete = {
                action.bill?.let { bill ->
                    close()
                    planViewModel.deleteBill(bill)
                    offerUndo(V3Strings.billDeleted(language)) { planViewModel.saveBill(bill) }
                }
            },
        )
        is PlanAction.PayBill -> if (active.isNotEmpty()) PayBillSheet(
            language = language,
            bill = action.bill,
            accounts = active,
            onDismiss = close,
            onPay = { pay(action.bill, it); close() },
        )
    }
}

private fun showUndo(
    scope: CoroutineScope,
    snackbar: SnackbarHostState,
    language: String,
    message: String,
    undo: () -> Unit,
) {
    scope.launch {
        snackbar.currentSnackbarData?.dismiss()
        val result = snackbar.showSnackbar(
            message = message,
            actionLabel = V3Strings.undo(language),
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) undo()
    }
}

@Composable
fun PlanContent(
    language: String,
    state: PlanLoad,
    money: MoneyFormat,
    now: Long,
    snackbar: SnackbarHostState,
    onAction: (PlanAction) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).statusBarsPadding(),
                contentPadding = PaddingValues(bottom = LedgerSpace.xl),
            ) {
                item {
                    Text(
                        V3Strings.planTitle(language),
                        style = LedgerType.screenTitle,
                        color = colors.ink,
                        modifier = Modifier
                            .padding(horizontal = LedgerSpace.lg)
                            .padding(top = LedgerSpace.md)
                            .semantics { heading() },
                    )
                }
                when (state) {
                    PlanLoad.Loading -> item { Note(V3Strings.planLoading(language)) }
                    is PlanLoad.Failed -> item {
                        Column {
                            Note(V3Strings.planFailed(language))
                            Note(V3Strings.bookFailedBody(language, state.cause))
                            Button(
                                onClick = onRetry,
                                shape = LedgerShapes.button,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                                modifier = Modifier.padding(LedgerSpace.lg).heightIn(min = LedgerSpace.touchTarget),
                            ) { Text(V3Strings.retry(language), style = LedgerType.rowTitle) }
                        }
                    }
                    is PlanLoad.Ready -> {
                        item {
                            SectionHeader(V3Strings.budgetSection(language), V3Strings.budgetAdd(language)) {
                                onAction(PlanAction.EditBudget(null))
                            }
                        }
                        if (state.budgets.isEmpty()) item { Note(V3Strings.budgetEmpty(language)) }
                        items(state.budgets, key = { "budget-${it.category}" }) { budget ->
                            BudgetItem(language, PlanRules.budgetStatus(budget, state.transactions, now), money) {
                                onAction(PlanAction.EditBudget(budget))
                            }
                        }
                        item {
                            SectionHeader(V3Strings.goalSection(language), V3Strings.goalAdd(language)) {
                                onAction(PlanAction.EditGoal(null))
                            }
                        }
                        if (state.goals.isEmpty()) item { Note(V3Strings.goalEmpty(language)) }
                        items(state.goals, key = { "goal-${it.id}" }) { goal ->
                            GoalItem(language, PlanRules.goalStatus(goal, state.balances), money, onAction)
                        }
                        item {
                            SectionHeader(V3Strings.billSection(language), V3Strings.billAdd(language)) {
                                onAction(PlanAction.EditBill(null))
                            }
                        }
                        if (state.bills.isEmpty()) item { Note(V3Strings.billEmpty(language)) }
                        items(state.bills, key = { "bill-${it.id}" }) { bill ->
                            BillItem(language, PlanRules.billStatus(bill, now), money, onAction)
                        }
                    }
                }
            }
        }
    }
}

/** Judul bagian dan tombol tambah. FlowRow: pada huruf besar tombol pindah ke baris berikutnya. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionHeader(title: String, action: String, onClick: () -> Unit) {
    val colors = Ledger.colors
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg).padding(top = LedgerSpace.xl),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            style = LedgerType.groupHeader,
            color = colors.ink,
            modifier = Modifier.align(Alignment.CenterVertically).semantics { heading() },
        )
        TextButton(
            onClick = onClick,
            shape = LedgerShapes.chip, // bentuk pil memotong huruf tepi saat padding nol
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
        ) { Text(action, color = colors.green, style = LedgerType.rowTitle) }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = LedgerType.rowMeta,
        color = Ledger.colors.inkMuted,
        modifier = Modifier.padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.sm),
    )
}

@Composable
private fun Warning(text: String, color: Color = Ledger.colors.stamp) {
    Text(
        text,
        style = LedgerType.rowMeta,
        color = color,
        modifier = Modifier.padding(horizontal = LedgerSpace.lg).padding(bottom = LedgerSpace.xs),
    )
}

/** Bilah kemajuan. Angkanya sudah ada di teks, jadi bilah tidak dibacakan. Tanpa pantulan. */
@Composable
private fun ProgressLine(fraction: Float, warn: Boolean) {
    val colors = Ledger.colors
    val shown by animateFloatAsState(fraction, ledgerSpec(MotionPreset.Data), label = "progress")
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .height(6.dp)
            .background(colors.rule, RoundedCornerShape(3.dp)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(shown.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(if (warn) colors.stamp else colors.green, RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
private fun BudgetItem(language: String, status: BudgetStatus, money: MoneyFormat, onEdit: () -> Unit) {
    val limit = money.magnitude(status.budget.limitAmount)
    Column {
        LedgerRow(
            title = V3Strings.budgetName(language, status.budget.category),
            amount = status.spent,
            kind = AmountKind.BALANCE,
            money = money,
            subtitle = if (status.over) V3Strings.budgetLimitIs(language, limit)
            else V3Strings.budgetLeft(language, money.magnitude(status.left), limit),
            showRule = false,
            onClick = onEdit,
        )
        if (status.over) Warning(V3Strings.budgetOver(language, money.magnitude(-status.left)))
        // Belum lewat batas: teks biasa. Merah cap hanya untuk yang sudah lewat (DESIGN.md).
        if (status.near) Warning(V3Strings.budgetNear(language, status.budget.alertThresholdPercent), Ledger.colors.ink)
        ProgressLine(status.fraction, warn = status.over)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalItem(language: String, status: GoalStatus, money: MoneyFormat, onAction: (PlanAction) -> Unit) {
    val goal = status.goal
    val progress = V3Strings.goalProgress(language, money.magnitude(status.saved), money.magnitude(goal.targetAmount))
    val rest = if (status.reached) V3Strings.goalReached(language)
    else V3Strings.goalRemaining(language, money.magnitude(status.left))
    Column {
        LedgerRow(
            title = goal.title,
            amount = status.saved,
            kind = AmountKind.BALANCE,
            money = money,
            subtitle = listOfNotNull(
                "$progress. $rest",
                goal.targetDate.takeIf { it.isNotBlank() }?.let { V3Strings.goalDeadline(language, it) },
            ).joinToString(" "),
            showRule = false,
            onClick = { onAction(PlanAction.EditGoal(goal)) },
        )
        ProgressLine(status.fraction, warn = false)
        if (!status.hasAccount) Note(V3Strings.goalLegacy(language, money.magnitude(status.saved)))
        FlowRow(
            modifier = Modifier.padding(horizontal = LedgerSpace.lg).padding(top = LedgerSpace.xs),
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            if (status.hasAccount) {
                SmallButton(V3Strings.goalDeposit(language), V3Strings.goalDepositTo(language, goal.title)) {
                    onAction(PlanAction.MoveGoal(goal, deposit = true))
                }
                SmallButton(V3Strings.goalWithdraw(language), V3Strings.goalWithdrawFrom(language, goal.title)) {
                    onAction(PlanAction.MoveGoal(goal, deposit = false))
                }
            } else {
                SmallButton(V3Strings.goalAttach(language), V3Strings.goalAttach(language) + ", " + goal.title) {
                    onAction(PlanAction.AttachGoal(goal))
                }
            }
        }
    }
}

@Composable
private fun BillItem(language: String, status: BillStatus, money: MoneyFormat, onAction: (PlanAction) -> Unit) {
    val bill = status.bill
    val paidText = if (status.paid) V3Strings.billPaid(language, bill.billingCycle)
    else V3Strings.billUnpaid(language, bill.billingCycle)
    Column {
        LedgerRow(
            title = bill.title,
            amount = bill.amount,
            kind = AmountKind.BALANCE,
            money = money,
            subtitle = listOf(V3Strings.billCycle(language, bill.billingCycle), bill.dueDate)
                .filter { it.isNotBlank() }.joinToString(", ") + ". " + paidText,
            showRule = false,
            onClick = { onAction(PlanAction.EditBill(bill)) },
        )
        if (status.overdue) Warning(V3Strings.billOverdue(language))
        if (!status.paid) {
            Box(Modifier.padding(horizontal = LedgerSpace.lg)) {
                SmallButton(V3Strings.billPay(language), V3Strings.billPayNamed(language, bill.title)) {
                    onAction(PlanAction.PayBill(bill))
                }
            }
        }
    }
}

/** Tombol baris. Nama aksesibel menyebut sasarannya karena label yang sama berulang. */
@Composable
private fun SmallButton(label: String, spoken: String, onClick: () -> Unit) {
    val colors = Ledger.colors
    OutlinedButton(
        onClick = onClick,
        shape = LedgerShapes.button,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.green),
        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget).semantics { contentDescription = spoken },
    ) { Text(label, style = LedgerType.rowTitle) }
}
