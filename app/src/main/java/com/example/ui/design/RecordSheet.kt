package com.example.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.domain.RecordCategories
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.domain.RecordProblem
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.util.V3Strings

/**
 * Lembar Catat: keluar, masuk, atau pindah antar-rekening.
 * Satu jalur untuk semua catatan manual; kategori dan rekening dipilih dengan chip,
 * jadi pengguna cukup mengetik nominal lalu mengetuk Catat.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordSheet(
    language: String,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (RecordDraft) -> Unit,
    initialKind: RecordKind = RecordKind.EXPENSE,
    /** Bila diisi, lembar berubah jadi mode ubah: jenis terkunci pada keluarga jenisnya, dan tombol Simpan dipakai. */
    editing: RecordDraft? = null,
    onDelete: (() -> Unit)? = null,
    /** Jika tersedia (pada catatan baru), pengguna dapat memindai struk dengan OCR lokal. */
    onScanReceipt: ((Int) -> Unit)? = null,
) {
    val colors = Ledger.colors
    val usable = accounts.filter { !it.isArchived }
    val firstId = usable.firstOrNull()?.id ?: com.example.data.model.DEFAULT_ACCOUNT_ID

    var kind by remember { mutableStateOf(editing?.kind ?: initialKind) }
    var amountText by remember { mutableStateOf(editing?.amount?.toLong()?.toString() ?: "") }
    var fromId by remember { mutableStateOf(editing?.fromAccountId ?: firstId) }
    var toId by remember { mutableStateOf(editing?.toAccountId) }
    var category by remember { mutableStateOf(editing?.category ?: RecordCategories.defaultFor(initialKind)) }
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var feeText by remember { mutableStateOf(editing?.fee?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var timestamp by remember(editing) { mutableStateOf(editing?.timestamp ?: System.currentTimeMillis()) }
    var problem by remember { mutableStateOf<RecordProblem?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                Text(
                    if (editing != null) V3Strings.editTitle(language) else V3Strings.recordTitle(language),
                    style = LedgerType.screenTitle,
                    modifier = Modifier.semantics { heading() },
                )
                if (editing == null && onScanReceipt != null) {
                    OutlinedButton(
                        onClick = { onScanReceipt(fromId) },
                        shape = LedgerShapes.button,
                        border = BorderStroke(LedgerStroke.border, colors.ink),
                        modifier = Modifier
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("record_scan_receipt_btn"),
                    ) {
                        Icon(
                            imageVector = LedgerIcons.DocumentScanner,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(LedgerSpace.xs))
                        Text(V3Strings.scanReceipt(language), style = LedgerType.rowMeta, color = colors.ink)
                    }
                }
            }

            // Saat mengubah, transfer tidak bisa jadi pengeluaran (dan sebaliknya): modelnya berbeda.
            val kinds = when {
                editing == null -> RecordKind.entries
                editing.kind == RecordKind.TRANSFER -> listOf(RecordKind.TRANSFER)
                else -> listOf(RecordKind.EXPENSE, RecordKind.INCOME)
            }
            if (kinds.size > 1) SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                kinds.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = kind == option,
                        onClick = {
                            kind = option
                            category = RecordCategories.defaultFor(option)
                            problem = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, kinds.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = colors.cobaltSoft,
                            activeContentColor = colors.ink,
                            activeBorderColor = colors.ink,
                            inactiveContainerColor = colors.card,
                            inactiveContentColor = colors.ink,
                            inactiveBorderColor = colors.ink,
                        ),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    ) { Text(V3Strings.kindLabel(language, option)) }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter(Char::isDigit).take(13); problem = null },
                label = { Text(V3Strings.fieldAmount(language)) },
                prefix = { Text("Rp") },
                textStyle = LedgerType.amountHero,
                singleLine = true,
                isError = problem == RecordProblem.AMOUNT_MISSING,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahVisualTransformation(),
                shape = LedgerShapes.field,
                modifier = Modifier.fillMaxWidth(),
            )

            AccountChips(
                label = if (kind == RecordKind.TRANSFER) V3Strings.fieldFrom(language) else V3Strings.fieldAccount(language),
                accounts = usable,
                selectedId = fromId,
                onSelect = { fromId = it; if (toId == it) toId = null; problem = null },
            )
            if (kind == RecordKind.TRANSFER) {
                AccountChips(
                    label = V3Strings.fieldTo(language),
                    accounts = usable.filter { it.id != fromId },
                    selectedId = toId,
                    onSelect = { toId = it; problem = null },
                )
            } else {
                Text(V3Strings.fieldCategory(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    RecordCategories.forKind(kind).forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option) },
                            shape = LedgerShapes.chip,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.cobaltSoft,
                                selectedLabelColor = colors.ink,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = category == option,
                                borderColor = colors.ink,
                                selectedBorderColor = colors.ink,
                                borderWidth = LedgerStroke.border,
                                selectedBorderWidth = LedgerStroke.border,
                            ),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(60) },
                label = {
                    Text(if (kind == RecordKind.TRANSFER) V3Strings.fieldNoteOptional(language) else V3Strings.fieldTitleOptional(language))
                },
                supportingText = if (kind != RecordKind.TRANSFER) {
                    { Text(V3Strings.titleHint(language)) }
                } else null,
                singleLine = true,
                shape = LedgerShapes.field,
                modifier = Modifier.fillMaxWidth(),
            )
            if (kind == RecordKind.TRANSFER) {
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter(Char::isDigit).take(9) },
                    label = { Text(V3Strings.fieldFee(language)) },
                    prefix = { Text("Rp") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = RupiahVisualTransformation(),
                    shape = LedgerShapes.field,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (editing != null) {
                val utcMillis = LedgerDatePickerUtils.localTimestampToUtcMidnight(timestamp)
                LedgerDatePickerField(
                    language = language,
                    label = V3Strings.dateRecordLabel(language),
                    displayValue = LedgerDatePickerUtils.formatPickedDate(utcMillis, language),
                    selectedUtcMillis = utcMillis,
                    onDatePicked = { pickedUtc ->
                        timestamp = LedgerDatePickerUtils.applyPickedDateToTimestamp(pickedUtc, timestamp)
                    },
                    reminderConfig = null,
                    fieldTag = "record_date_picker",
                )
            }

            problem?.let {
                // Pesan berupa teks, bukan hanya warna.
                Text(V3Strings.problemText(language, it), style = LedgerType.rowMeta, color = colors.stamp)
            }

            Spacer(Modifier.height(LedgerSpace.xs))
            LedgerPrimaryButton(
                text = if (editing != null) V3Strings.saveChanges(language) else V3Strings.recordSave(language),
                onClick = {
                    val draft = RecordDraft(
                        kind = kind,
                        // Kolom hanya menerima rupiah bulat. Nominal yang tidak diketik ulang dipertahankan utuh,
                        // supaya mengubah judul tidak membuang angka di belakang koma.
                        amount = unchanged(amountText, editing?.amount) ?: amountText.toDoubleOrNull() ?: 0.0,
                        fromAccountId = fromId,
                        toAccountId = toId,
                        category = category,
                        title = title,
                        fee = unchanged(feeText, editing?.fee) ?: feeText.toDoubleOrNull() ?: 0.0,
                        timestamp = if (editing != null) timestamp else null,
                    )
                    val found = draft.problem(usable.size)
                    if (found == null) onSave(draft) else problem = found
                },
                elevated = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth().heightIn(min = LedgerSpace.touchTarget),
                ) { Text(V3Strings.deleteEntry(language), color = colors.stamp, style = LedgerType.rowTitle) }
            }
        }
    }
}

/** Nilai asli, bila teks di kolom masih sama dengan yang diisikan saat lembar dibuka. */
private fun unchanged(text: String, original: Double?): Double? =
    original?.takeIf { it > 0 && text == it.toLong().toString() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountChips(
    label: String,
    accounts: List<Account>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
) {
    val colors = Ledger.colors
    Text(label, style = LedgerType.groupHeader, color = colors.inkMuted)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
    ) {
        accounts.forEach { account ->
            FilterChip(
                selected = selectedId == account.id,
                onClick = { onSelect(account.id) },
                label = { Text(account.name) },
                shape = LedgerShapes.chip,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.cobaltSoft,
                    selectedLabelColor = colors.ink,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedId == account.id,
                    borderColor = colors.ink,
                    selectedBorderColor = colors.ink,
                    borderWidth = LedgerStroke.border,
                    selectedBorderWidth = LedgerStroke.border,
                ),
            )
        }
    }
}
