package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.model.Account
import com.example.data.model.Budget
import com.example.data.model.RecurringBill
import com.example.data.model.SavingGoal
import com.example.domain.PlanRules
import com.example.domain.RecordCategories
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerType
import com.example.ui.util.V3Strings

/** Kerangka lembar Rencana: judul, isi yang bisa digulir, dan aman dari keyboard. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanSheetFrame(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = Ledger.colors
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
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(title, style = LedgerType.screenTitle, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@Composable
private fun AmountField(label: String, value: String, onChange: (String) -> Unit, isError: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(13)) },
        label = { Text(label) },
        prefix = { Text("Rp") },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = RupiahVisualTransformation(),
        shape = LedgerShapes.field,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TextInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    isError: Boolean = false,
    numeric: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(if (numeric) it.filter(Char::isDigit).take(2) else it.take(40)) },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
        shape = LedgerShapes.field,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(label: String, options: List<Pair<String, T>>, selected: T?, onSelect: (T) -> Unit) {
    val colors = Ledger.colors
    Text(label, style = LedgerType.groupHeader, color = colors.inkMuted)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
    ) {
        options.forEach { (name, value) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(name) },
                shape = LedgerShapes.chip,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.greenContainer,
                    selectedLabelColor = colors.onGreenContainer,
                ),
            )
        }
    }
}

/** Pesan galat berupa teks, tombol utama, dan (saat mengubah) tombol hapus. */
@Composable
private fun SheetActions(
    error: String?,
    primary: String,
    onPrimary: () -> Unit,
    delete: String? = null,
    onDelete: () -> Unit = {},
) {
    val colors = Ledger.colors
    if (error != null) Text(error, style = LedgerType.rowMeta, color = colors.stamp)
    Button(
        onClick = onPrimary,
        shape = LedgerShapes.button,
        colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
        modifier = Modifier.fillMaxWidth().heightIn(min = LedgerSpace.touchTarget),
    ) { Text(primary, style = LedgerType.rowTitle) }
    if (delete != null) {
        TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth().heightIn(min = LedgerSpace.touchTarget)) {
            Text(delete, color = colors.stamp, style = LedgerType.rowTitle)
        }
    }
}

private fun digits(value: Double?) = value?.takeIf { it > 0 }?.toLong()?.toString() ?: ""

/** Nilai asli dipertahankan bila kolom tidak diketik ulang (angka di belakang koma tidak terbuang). */
private fun amountOf(text: String, original: Double?): Double =
    original?.takeIf { text == digits(it) } ?: text.toDoubleOrNull() ?: 0.0

@Composable
fun BudgetSheet(
    language: String,
    existing: Budget?,
    takenCategories: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Budget) -> Unit,
    onDelete: () -> Unit,
) {
    // Kategori yang sudah punya anggaran tidak ditawarkan: menyimpannya lagi akan menimpa diam-diam.
    val options = (listOf("ALL", "DAILY") + RecordCategories.expense).filter { it !in takenCategories }
    var category by remember { mutableStateOf(existing?.category ?: options.firstOrNull()) }
    var limit by remember { mutableStateOf(digits(existing?.limitAmount)) }
    var error by remember { mutableStateOf<String?>(null) }

    PlanSheetFrame(
        if (existing == null) V3Strings.budgetAdd(language) else V3Strings.budgetEdit(language), onDismiss,
    ) {
        if (existing == null) {
            Choices(
                V3Strings.budgetScope(language),
                options.map { V3Strings.budgetName(language, it) to it },
                category,
            ) { category = it }
        } else {
            Text(V3Strings.budgetName(language, existing.category), style = LedgerType.rowTitle)
        }
        AmountField(V3Strings.budgetLimit(language), limit, { limit = it; error = null }, isError = error != null)
        SheetActions(
            error = error,
            primary = V3Strings.saveChanges(language),
            onPrimary = {
                val amount = amountOf(limit, existing?.limitAmount)
                val chosen = category
                if (chosen == null) error = V3Strings.budgetAllTaken(language)
                else if (amount <= 0) error = V3Strings.needAmount(language)
                else onSave(existing?.copy(limitAmount = amount) ?: Budget(category = chosen, limitAmount = amount))
            },
            delete = existing?.let { V3Strings.deleteBudget(language) },
            onDelete = onDelete,
        )
    }
}

@Composable
fun GoalSheet(
    language: String,
    existing: SavingGoal?,
    onDismiss: () -> Unit,
    onCreate: (title: String, target: Double, date: String, alreadySaved: Double) -> Unit,
    onUpdate: (SavingGoal) -> Unit,
    onDelete: () -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var target by remember { mutableStateOf(digits(existing?.targetAmount)) }
    var date by remember { mutableStateOf(existing?.targetDate ?: "") }
    var saved by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    PlanSheetFrame(
        if (existing == null) V3Strings.goalAdd(language) else V3Strings.editNamed(language, existing.title), onDismiss,
    ) {
        TextInput(V3Strings.goalName(language), title, { title = it; error = null })
        AmountField(V3Strings.goalAmount(language), target, { target = it; error = null })
        TextInput(V3Strings.goalDate(language), date, { date = it })
        if (existing == null) {
            AmountField(V3Strings.goalOpening(language), saved, { saved = it })
            Text(V3Strings.goalOpeningHint(language), style = LedgerType.rowMeta, color = Ledger.colors.inkMuted)
        } else {
            Text(V3Strings.deleteGoalHint(language), style = LedgerType.rowMeta, color = Ledger.colors.inkMuted)
        }
        SheetActions(
            error = error,
            primary = V3Strings.saveChanges(language),
            onPrimary = {
                val amount = amountOf(target, existing?.targetAmount)
                when {
                    title.isBlank() -> error = V3Strings.needName(language)
                    amount <= 0 -> error = V3Strings.needAmount(language)
                    existing == null -> onCreate(title, amount, date, saved.toDoubleOrNull() ?: 0.0)
                    else -> onUpdate(existing.copy(title = title.trim(), targetAmount = amount, targetDate = date.trim()))
                }
            },
            delete = existing?.let { V3Strings.deleteGoal(language) },
            onDelete = onDelete,
        )
    }
}

/** Setor atau tarik: pilih rekening lawan dan nominal. Hasilnya sebuah transfer. */
@Composable
fun GoalMoveSheet(
    language: String,
    goal: SavingGoal,
    deposit: Boolean,
    others: List<Account>,
    onDismiss: () -> Unit,
    onMove: (otherAccountId: Int, amount: Double) -> Unit,
) {
    var other by remember { mutableStateOf(others.firstOrNull()?.id) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    PlanSheetFrame(
        if (deposit) V3Strings.goalDepositTo(language, goal.title) else V3Strings.goalWithdrawFrom(language, goal.title),
        onDismiss,
    ) {
        if (others.isEmpty()) {
            Text(V3Strings.goalNoSource(language), style = LedgerType.rowMeta, color = Ledger.colors.ink)
        } else {
            AmountField(V3Strings.fieldAmount(language), amount, { amount = it; error = null }, isError = error != null)
            Choices(
                if (deposit) V3Strings.fieldFrom(language) else V3Strings.fieldTo(language),
                others.map { it.name to it.id },
                other,
            ) { other = it }
            SheetActions(
                error = error,
                primary = if (deposit) V3Strings.goalDeposit(language) else V3Strings.goalWithdraw(language),
                onPrimary = {
                    val value = amount.toDoubleOrNull() ?: 0.0
                    val chosen = other
                    if (value <= 0 || chosen == null) error = V3Strings.needAmount(language)
                    else onMove(chosen, value)
                },
            )
        }
    }
}

/** Target dari versi lama: pengguna menentukan saldo awal rekening barunya. */
@Composable
fun GoalAttachSheet(
    language: String,
    goal: SavingGoal,
    onDismiss: () -> Unit,
    onAttach: (openingBalance: Double) -> Unit,
) {
    var opening by remember { mutableStateOf(digits(goal.currentAmount)) }
    PlanSheetFrame(V3Strings.goalAttach(language), onDismiss) {
        Text(goal.title, style = LedgerType.rowTitle)
        Text(V3Strings.goalAttachBody(language), style = LedgerType.rowMeta, color = Ledger.colors.inkMuted)
        AmountField(V3Strings.openingBalance(language), opening, { opening = it })
        SheetActions(
            error = null,
            primary = V3Strings.goalAttach(language),
            onPrimary = { onAttach(amountOf(opening, goal.currentAmount)) },
        )
    }
}

@Composable
fun BillSheet(
    language: String,
    existing: RecurringBill?,
    onDismiss: () -> Unit,
    onSave: (RecurringBill) -> Unit,
    onDelete: () -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amount by remember { mutableStateOf(digits(existing?.amount)) }
    var category by remember { mutableStateOf(existing?.category ?: "Tagihan") }
    var cycle by remember { mutableStateOf(existing?.billingCycle ?: PlanRules.MONTHLY) }
    var day by remember { mutableStateOf(existing?.let { PlanRules.dueDay(it.dueDate)?.toString() } ?: "") }
    var dueText by remember { mutableStateOf(existing?.dueDate ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    PlanSheetFrame(
        if (existing == null) V3Strings.billAdd(language) else V3Strings.billEdit(language), onDismiss,
    ) {
        TextInput(V3Strings.billName(language), title, { title = it; error = null })
        AmountField(V3Strings.fieldAmount(language), amount, { amount = it; error = null })
        Choices(V3Strings.fieldCategory(language), RecordCategories.expense.map { it to it }, category) { category = it }
        Choices(
            V3Strings.billCycleLabel(language),
            listOf(PlanRules.MONTHLY, PlanRules.WEEKLY, PlanRules.YEARLY).map { V3Strings.billCycle(language, it) to it },
            cycle,
        ) { cycle = it; error = null }
        if (cycle == PlanRules.MONTHLY) {
            TextInput(V3Strings.billDueDay(language), day, { day = it; error = null }, numeric = true)
        } else {
            TextInput(V3Strings.billDueText(language), dueText, { dueText = it })
        }
        SheetActions(
            error = error,
            primary = V3Strings.saveChanges(language),
            onPrimary = {
                val value = amountOf(amount, existing?.amount)
                val dayNumber = day.toIntOrNull()
                when {
                    title.isBlank() -> error = V3Strings.needName(language)
                    value <= 0 -> error = V3Strings.needAmount(language)
                    cycle == PlanRules.MONTHLY && (dayNumber == null || dayNumber !in 1..31) ->
                        error = V3Strings.needDay(language)
                    else -> onSave(
                        RecurringBill(
                            id = existing?.id ?: 0,
                            title = title.trim(),
                            amount = value,
                            category = category,
                            billingCycle = cycle,
                            dueDate = if (cycle == PlanRules.MONTHLY) "Tanggal $dayNumber" else dueText.trim(),
                            lastClaimedTimestamp = existing?.lastClaimedTimestamp ?: 0,
                        )
                    )
                }
            },
            delete = existing?.let { V3Strings.deleteBill(language) },
            onDelete = onDelete,
        )
    }
}

/** Dipakai bila ada lebih dari satu rekening untuk membayar. */
@Composable
fun PayBillSheet(
    language: String,
    bill: RecurringBill,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onPay: (accountId: Int) -> Unit,
) {
    var chosen by remember { mutableStateOf(accounts.first().id) }
    PlanSheetFrame(bill.title, onDismiss) {
        Choices(V3Strings.billPayFrom(language), accounts.map { it.name to it.id }, chosen) { chosen = it }
        SheetActions(error = null, primary = V3Strings.billPay(language), onPrimary = { onPay(chosen) })
    }
}
