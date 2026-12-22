package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.domain.RecordCategories
import com.example.ui.PlanSavingGoalItem
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.design.AmountText
import com.example.ui.design.DateReminderConfig
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerDatePickerField
import com.example.ui.design.LedgerDatePickerUtils
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings
import kotlin.math.roundToLong

@Composable
private fun planFieldColors() = Ledger.colors.let { colors ->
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
private fun planChipColors() = Ledger.colors.let { colors ->
    FilterChipDefaults.filterChipColors(
        containerColor = colors.card,
        labelColor = colors.ink,
        selectedContainerColor = colors.cobaltSoft,
        selectedLabelColor = colors.ink,
    )
}

@Composable
private fun planChipBorder(selected: Boolean) = Ledger.colors.let { colors ->
    FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = colors.ink,
        selectedBorderColor = colors.ink,
        borderWidth = LedgerStroke.border,
        selectedBorderWidth = LedgerStroke.border,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BudgetEditSheet(
    language: String,
    currency: String,
    money: MoneyFormat,
    existingBudgets: List<Budget>,
    editing: Budget?,
    onDismiss: () -> Unit,
    onSave: (category: String, limitAmount: Double, thresholdPercent: Int) -> Unit,
) {
    val colors = Ledger.colors
    val isUsd = currency == "USD"
    val existingCategories = remember(existingBudgets) { existingBudgets.map { it.category }.toSet() }
    val selectable = remember(editing, existingCategories) {
        val base = listOf("ALL", "DAILY") + RecordCategories.expense.filter { it != "Transfer" }
        if (editing != null) {
            listOf(editing.category)
        } else {
            val unused = base.filterNot { it in existingCategories }
            unused.ifEmpty { base }
        }
    }

    var category by remember(editing, selectable) { mutableStateOf(editing?.category ?: selectable.first()) }
    var limitInput by remember(editing) {
        mutableStateOf(
            if (editing != null && editing.limitAmount > 0.0) {
                val displayNum = if (isUsd && money.usdToIdr > 0) {
                    (editing.limitAmount / money.usdToIdr).roundToLong()
                } else {
                    editing.limitAmount.roundToLong()
                }
                displayNum.toString()
            } else {
                ""
            }
        )
    }
    var thresholdInput by remember(editing) { mutableStateOf((editing?.alertThresholdPercent ?: 80).toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                text = if (editing != null) V3Strings.planEditBudgetTitle(language) else V3Strings.planAddBudget(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )

            Text(V3Strings.fieldCategory(language), style = LedgerType.groupHeader, color = colors.inkMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                selectable.forEach { cat ->
                    val label = when (cat) {
                        "ALL" -> V3Strings.planBudgetMonthlyLabel(language)
                        "DAILY" -> V3Strings.planBudgetDailyLabel(language)
                        else -> AppStrings.translateCategory(cat, language)
                    }
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(label, style = LedgerType.rowMeta) },
                        shape = LedgerShapes.chip,
                        colors = planChipColors(),
                        border = planChipBorder(category == cat),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                }
            }

            OutlinedTextField(
                value = limitInput,
                onValueChange = { raw -> limitInput = raw.filter { it.isDigit() }.take(13) },
                label = { Text(AppStrings.budgetLimitLabel(language, currency)) },
                placeholder = { Text(AppStrings.budgetAmountPlaceholder(language, isUsd)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahVisualTransformation(isUsd = isUsd),
                shape = LedgerShapes.field,
                colors = planFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_budget_limit_input"),
            )

            OutlinedTextField(
                value = thresholdInput,
                onValueChange = { raw -> thresholdInput = raw.filter { it.isDigit() }.take(3) },
                label = { Text(V3Strings.planBudgetThresholdLabel(language)) },
                placeholder = { Text("80") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = LedgerShapes.field,
                colors = planFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            val parsedNumber = limitInput.toLongOrNull()?.toDouble() ?: 0.0
            val amountIdr = if (isUsd && money.usdToIdr > 0) parsedNumber * money.usdToIdr else parsedNumber
            val threshold = (thresholdInput.toIntOrNull() ?: 80).coerceIn(10, 100)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(V3Strings.cancel(language), color = colors.inkMuted)
                }
                Spacer(Modifier.width(LedgerSpace.sm))
                Button(
                    onClick = { if (amountIdr > 0.0) onSave(category, amountIdr, threshold) },
                    enabled = amountIdr > 0.0,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("plan_budget_save_button"),
                ) {
                    Text(V3Strings.settingsSaveAction(language), style = LedgerType.rowTitle)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SavingGoalEditSheet(
    language: String,
    currency: String,
    money: MoneyFormat,
    accounts: List<Account>,
    editing: SavingGoal?,
    initialTargetDateMillis: Long? = null,
    initialReminderEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (title: String, targetAmount: Double, targetDate: String, category: String, existingAccountId: Int?, targetDateMillis: Long?, reminderEnabled: Boolean) -> Unit,
    onUpdate: (SavingGoal, targetDateMillis: Long?, reminderEnabled: Boolean) -> Unit,
) {
    val colors = Ledger.colors
    val isUsd = currency == "USD"
    val categories = remember { listOf("Dana Darurat", "Liburan", "Gawai", "Kendaraan", "Lainnya") }

    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var targetInput by remember(editing) {
        mutableStateOf(
            if (editing != null && editing.targetAmount > 0.0) {
                val n = if (isUsd && money.usdToIdr > 0) (editing.targetAmount / money.usdToIdr).roundToLong() else editing.targetAmount.roundToLong()
                n.toString()
            } else {
                ""
            }
        )
    }
    var dateUtcMillis by remember(editing, initialTargetDateMillis) {
        mutableStateOf(
            initialTargetDateMillis ?: editing?.targetDate?.let { LedgerDatePickerUtils.parseExistingDateMillis(it) }
        )
    }
    var dateDisplay by remember(editing, initialTargetDateMillis) {
        mutableStateOf(
            editing?.targetDate?.takeIf { it.isNotBlank() }
                ?: initialTargetDateMillis?.let { LedgerDatePickerUtils.formatPickedDate(it, language) }
                ?: ""
        )
    }
    var reminderEnabled by remember(editing, initialReminderEnabled) {
        mutableStateOf(initialReminderEnabled)
    }
    var category by remember(editing) { mutableStateOf(editing?.category ?: categories.first()) }
    var selectedAccountId by remember(editing) { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                text = if (editing != null) AppStrings.editSavingGoalTitle(language) else V3Strings.planAddGoal(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(40) },
                label = { Text(V3Strings.planGoalTitleLabel(language)) },
                placeholder = { Text(V3Strings.planGoalTitleHint(language)) },
                singleLine = true,
                shape = LedgerShapes.field,
                colors = planFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_goal_title_input"),
            )

            OutlinedTextField(
                value = targetInput,
                onValueChange = { raw -> targetInput = raw.filter { it.isDigit() }.take(13) },
                label = { Text(V3Strings.planGoalTargetLabel(language)) },
                placeholder = { Text(AppStrings.savingTargetPlaceholder(language, isUsd)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahVisualTransformation(isUsd = isUsd),
                shape = LedgerShapes.field,
                colors = planFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_goal_target_input"),
            )

            LedgerDatePickerField(
                language = language,
                label = V3Strings.planGoalDateLabel(language),
                displayValue = dateDisplay,
                selectedUtcMillis = dateUtcMillis,
                optional = true,
                onDatePicked = { picked ->
                    val hadDate = dateUtcMillis != null
                    dateUtcMillis = picked
                    dateDisplay = LedgerDatePickerUtils.formatPickedDate(picked, language)
                    if (!hadDate && editing == null) {
                        reminderEnabled = true
                    }
                },
                onClearDate = {
                    dateUtcMillis = null
                    dateDisplay = ""
                    reminderEnabled = false
                },
                reminderConfig = DateReminderConfig(
                    enabled = reminderEnabled,
                    title = V3Strings.planGoalReminderTitle(language),
                    subtitle = V3Strings.planGoalReminderBody(language),
                    onToggle = { reminderEnabled = it },
                ),
                fieldTag = "plan_goal_date_picker",
                reminderTag = "plan_goal_reminder_switch",
            )

            Text(V3Strings.fieldCategory(language), style = LedgerType.groupHeader, color = colors.inkMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(AppStrings.translateCategory(cat, language), style = LedgerType.rowMeta) },
                        shape = LedgerShapes.chip,
                        colors = planChipColors(),
                        border = planChipBorder(category == cat),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                }
            }

            if (editing == null && accounts.isNotEmpty()) {
                Text(V3Strings.fieldAccount(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    FilterChip(
                        selected = selectedAccountId == null,
                        onClick = { selectedAccountId = null },
                        label = { Text(V3Strings.planGoalAccountOptionNew(language), style = LedgerType.rowMeta) },
                        shape = LedgerShapes.chip,
                        colors = planChipColors(),
                        border = planChipBorder(selectedAccountId == null),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = { selectedAccountId = acc.id },
                            label = { Text(acc.name, style = LedgerType.rowMeta) },
                            shape = LedgerShapes.chip,
                            colors = planChipColors(),
                            border = planChipBorder(selectedAccountId == acc.id),
                            modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                        )
                    }
                }
            }

            val parsedNumber = targetInput.toLongOrNull()?.toDouble() ?: 0.0
            val targetIdr = if (isUsd && money.usdToIdr > 0) parsedNumber * money.usdToIdr else parsedNumber
            val canSave = title.trim().isNotEmpty() && targetIdr > 0.0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(V3Strings.cancel(language), color = colors.inkMuted)
                }
                Spacer(Modifier.width(LedgerSpace.sm))
                Button(
                    onClick = {
                        if (canSave) {
                            val cleanDate = dateDisplay.trim()
                            val activeMillis = dateUtcMillis.takeIf { cleanDate.isNotEmpty() }
                            val activeReminder = reminderEnabled && activeMillis != null
                            if (editing != null) {
                                onUpdate(
                                    editing.copy(
                                        title = title.trim(),
                                        targetAmount = targetIdr,
                                        targetDate = cleanDate,
                                        category = category,
                                    ),
                                    activeMillis,
                                    activeReminder,
                                )
                            } else {
                                onCreate(
                                    title.trim(),
                                    targetIdr,
                                    cleanDate,
                                    category,
                                    selectedAccountId,
                                    activeMillis,
                                    activeReminder,
                                )
                            }
                        }
                    },
                    enabled = canSave,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("plan_goal_save_button"),
                ) {
                    Text(V3Strings.settingsSaveAction(language), style = LedgerType.rowTitle)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GoalTransferSheet(
    language: String,
    currency: String,
    money: MoneyFormat,
    item: PlanSavingGoalItem,
    isDeposit: Boolean,
    accounts: List<Account>,
    balances: Map<Int, Double>,
    onDismiss: () -> Unit,
    onSubmit: (counterpartAccountId: Int, amountIdr: Double) -> Unit,
) {
    val colors = Ledger.colors
    val isUsd = currency == "USD"
    val linked = item.linkedAccount ?: return
    val candidates = remember(accounts, linked.id) { accounts.filter { it.id != linked.id } }

    var counterpartId by remember(candidates) { mutableStateOf(candidates.firstOrNull()?.id) }
    var amountInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                text = V3Strings.planGoalTransferTitle(language, isDeposit, item.goal.title),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )

            if (candidates.isEmpty()) {
                Text(
                    text = V3Strings.planGoalNeedSourceAccount(language),
                    style = LedgerType.rowMeta,
                    color = colors.stamp,
                )
            } else {
                Text(
                    text = if (isDeposit) V3Strings.fieldFrom(language) else V3Strings.fieldTo(language),
                    style = LedgerType.groupHeader,
                    color = colors.inkMuted,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    candidates.forEach { acc ->
                        val bal = balances[acc.id] ?: acc.initialBalance
                        FilterChip(
                            selected = counterpartId == acc.id,
                            onClick = { counterpartId = acc.id },
                            label = {
                                Text("${acc.name} (${money.magnitude(bal)})", style = LedgerType.rowMeta)
                            },
                            shape = LedgerShapes.chip,
                            colors = planChipColors(),
                            border = planChipBorder(counterpartId == acc.id),
                            modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                        )
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(13) },
                    label = { Text(V3Strings.fieldAmount(language)) },
                    placeholder = { Text(if (isUsd) "0.00" else "0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahVisualTransformation(isUsd = isUsd),
                    shape = LedgerShapes.field,
                    colors = planFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_goal_transfer_amount_input"),
                )
            }

            val parsedNumber = amountInput.toLongOrNull()?.toDouble() ?: 0.0
            val amountIdr = if (isUsd && money.usdToIdr > 0) parsedNumber * money.usdToIdr else parsedNumber
            val selectedOther = counterpartId
            val canSubmit = selectedOther != null && amountIdr > 0.0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(V3Strings.cancel(language), color = colors.inkMuted)
                }
                Spacer(Modifier.width(LedgerSpace.sm))
                Button(
                    onClick = { if (selectedOther != null && amountIdr > 0.0) onSubmit(selectedOther, amountIdr) },
                    enabled = canSubmit,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("plan_goal_transfer_submit_button"),
                ) {
                    Text(V3Strings.planGoalTransferAction(language, isDeposit), style = LedgerType.rowTitle)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RecurringBillEditSheet(
    language: String,
    currency: String,
    money: MoneyFormat,
    editing: RecurringBill?,
    initialReminderEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onCreate: (title: String, amount: Double, category: String, cycle: String, dueDate: String, reminderEnabled: Boolean) -> Unit,
    onUpdate: (RecurringBill, reminderEnabled: Boolean) -> Unit,
) {
    val colors = Ledger.colors
    val isUsd = currency == "USD"
    val cycles = remember { listOf("Bulanan", "Mingguan", "Tahunan") }
    val categories = remember { RecordCategories.expense.filter { it != "Transfer" } }

    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var amountInput by remember(editing) {
        mutableStateOf(
            if (editing != null && editing.amount > 0.0) {
                val n = if (isUsd && money.usdToIdr > 0) (editing.amount / money.usdToIdr).roundToLong() else editing.amount.roundToLong()
                n.toString()
            } else {
                ""
            }
        )
    }
    var cycle by remember(editing) { mutableStateOf(editing?.billingCycle ?: cycles.first()) }
    var dueUtcMillis by remember(editing) {
        mutableStateOf(
            editing?.dueDate?.let { LedgerDatePickerUtils.parseExistingDateMillis(it) }
                ?: LedgerDatePickerUtils.todayUtcMidnight()
        )
    }
    var reminderEnabled by remember(editing, initialReminderEnabled) {
        mutableStateOf(initialReminderEnabled)
    }
    var category by remember(editing) { mutableStateOf(editing?.category ?: "Sewa") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                text = V3Strings.planAddBill(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(40) },
                label = { Text(V3Strings.planBillNameLabel(language)) },
                placeholder = { Text(V3Strings.planBillNameHint(language)) },
                singleLine = true,
                shape = LedgerShapes.field,
                colors = planFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_bill_title_input"),
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(13) },
                label = { Text(V3Strings.fieldAmount(language)) },
                placeholder = { Text(if (isUsd) "0.00" else "0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahVisualTransformation(isUsd = isUsd),
                shape = LedgerShapes.field,
                colors = planFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_bill_amount_input"),
            )

            val formattedDue = LedgerDatePickerUtils.formatBillDueDate(dueUtcMillis, cycle, language)
            LedgerDatePickerField(
                language = language,
                label = V3Strings.planBillDueLabel(language),
                displayValue = formattedDue,
                selectedUtcMillis = dueUtcMillis,
                optional = false,
                onDatePicked = { picked -> dueUtcMillis = picked },
                reminderConfig = DateReminderConfig(
                    enabled = reminderEnabled,
                    title = V3Strings.planBillReminderTitle(language),
                    subtitle = V3Strings.planBillReminderBody(language),
                    onToggle = { reminderEnabled = it },
                ),
                fieldTag = "plan_bill_due_picker",
                reminderTag = "plan_bill_reminder_switch",
            )

            Text(V3Strings.planBillCycleLabel(language), style = LedgerType.groupHeader, color = colors.inkMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                cycles.forEach { c ->
                    val label = when (c) {
                        "Mingguan" -> V3Strings.planBillCycleWeekly(language)
                        "Tahunan" -> V3Strings.planBillCycleYearly(language)
                        else -> V3Strings.planBillCycleMonthly(language)
                    }
                    FilterChip(
                        selected = cycle == c,
                        onClick = { cycle = c },
                        label = { Text(label, style = LedgerType.rowMeta) },
                        shape = LedgerShapes.chip,
                        colors = planChipColors(),
                        border = planChipBorder(cycle == c),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                }
            }

            Text(V3Strings.fieldCategory(language), style = LedgerType.groupHeader, color = colors.inkMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(AppStrings.translateCategory(cat, language), style = LedgerType.rowMeta) },
                        shape = LedgerShapes.chip,
                        colors = planChipColors(),
                        border = planChipBorder(category == cat),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                }
            }

            val parsedNumber = amountInput.toLongOrNull()?.toDouble() ?: 0.0
            val amountIdr = if (isUsd && money.usdToIdr > 0) parsedNumber * money.usdToIdr else parsedNumber
            val canSave = title.trim().isNotEmpty() && amountIdr > 0.0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(V3Strings.cancel(language), color = colors.inkMuted)
                }
                Spacer(Modifier.width(LedgerSpace.sm))
                Button(
                    onClick = {
                        if (canSave) {
                            val finalDue = LedgerDatePickerUtils.formatBillDueDate(dueUtcMillis, cycle, language)
                            if (editing != null) {
                                onUpdate(
                                    editing.copy(
                                        title = title.trim(),
                                        amount = amountIdr,
                                        category = category,
                                        billingCycle = cycle,
                                        dueDate = finalDue,
                                    ),
                                    reminderEnabled,
                                )
                            } else {
                                onCreate(title.trim(), amountIdr, category, cycle, finalDue, reminderEnabled)
                            }
                        }
                    },
                    enabled = canSave,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("plan_bill_save_button"),
                ) {
                    Text(V3Strings.settingsSaveAction(language), style = LedgerType.rowTitle)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun BillPayAccountSheet(
    language: String,
    money: MoneyFormat,
    bill: RecurringBill,
    accounts: List<Account>,
    balances: Map<Int, Double>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Int) -> Unit,
) {
    val colors = Ledger.colors
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                text = V3Strings.planBillPaidConfirmTitle(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Surface(
                shape = LedgerShapes.field,
                color = colors.paper,
                border = BorderStroke(LedgerStroke.border, colors.ink),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(LedgerSpace.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(bill.title, style = LedgerType.rowTitle, color = colors.ink)
                    AmountText(
                        amount = bill.amount,
                        kind = AmountKind.EXPENSE,
                        money = money,
                        style = LedgerType.amount,
                    )
                }
            }

            Text(V3Strings.fieldAccount(language), style = LedgerType.groupHeader, color = colors.inkMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                accounts.forEach { acc ->
                    val bal = balances[acc.id] ?: acc.initialBalance
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text("${acc.name} (${money.magnitude(bal)})", style = LedgerType.rowMeta) },
                        shape = LedgerShapes.chip,
                        colors = planChipColors(),
                        border = planChipBorder(selectedAccountId == acc.id),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Text(V3Strings.cancel(language), color = colors.inkMuted)
                }
                Spacer(Modifier.width(LedgerSpace.sm))
                Button(
                    onClick = { selectedAccountId?.let(onConfirm) },
                    enabled = selectedAccountId != null,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = colors.onCobalt),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("plan_bill_confirm_pay_button"),
                ) {
                    Text(V3Strings.planBillMarkPaid(language), style = LedgerType.rowTitle)
                }
            }
        }
    }
}
