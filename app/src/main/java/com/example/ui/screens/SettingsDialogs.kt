package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.model.PendingEvent
import com.example.domain.LedgerEntries
import com.example.domain.PdfExportResult
import com.example.service.MyNotificationListenerService.OfficialFinancialApp
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerPrimaryButton
import com.example.ui.design.LedgerSecondaryButton
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings

@Composable
internal fun settingsFieldColors() = Ledger.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        errorContainerColor = colors.card,
        focusedBorderColor = colors.cobalt,
        unfocusedBorderColor = colors.ink,
        errorBorderColor = colors.stamp,
        focusedLabelColor = colors.cobalt,
        unfocusedLabelColor = colors.inkMuted,
        errorLabelColor = colors.stamp,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        cursorColor = colors.cobalt,
    )
}

@Composable
internal fun settingsChipColors() = Ledger.colors.let { colors ->
    FilterChipDefaults.filterChipColors(
        containerColor = colors.card,
        labelColor = colors.ink,
        selectedContainerColor = colors.cobaltSoft,
        selectedLabelColor = colors.ink,
    )
}

@Composable
internal fun settingsChipBorder(selected: Boolean) = Ledger.colors.let { colors ->
    FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = colors.ink,
        selectedBorderColor = colors.ink,
        borderWidth = LedgerStroke.border,
        selectedBorderWidth = LedgerStroke.border,
    )
}

@Composable
internal fun settingsSwitchColors() = Ledger.colors.let { colors ->
    SwitchDefaults.colors(
        checkedThumbColor = colors.onCobalt,
        checkedTrackColor = colors.cobalt,
        checkedBorderColor = colors.ink,
        uncheckedThumbColor = colors.ink,
        uncheckedTrackColor = colors.card,
        uncheckedBorderColor = colors.ink,
        disabledCheckedThumbColor = colors.inkMuted,
        disabledCheckedTrackColor = colors.cardPressed,
        disabledCheckedBorderColor = colors.rule,
        disabledUncheckedThumbColor = colors.inkMuted,
        disabledUncheckedTrackColor = colors.cardPressed,
        disabledUncheckedBorderColor = colors.rule,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NameEditDialog(
    language: String,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = Ledger.colors
    var value by remember(initialName) { mutableStateOf(initialName) }
    var error by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                V3Strings.settingsEditNameTitle(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(40); error = false },
                label = { Text(V3Strings.settingsDisplayName(language)) },
                singleLine = true,
                isError = error,
                supportingText = if (error) {
                    { Text(V3Strings.settingsNameEmpty(language), color = colors.stamp) }
                } else null,
                shape = LedgerShapes.field,
                colors = settingsFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_username_input"),
            )
            SheetActionRow(
                cancelLabel = V3Strings.cancel(language),
                confirmLabel = V3Strings.settingsSaveAction(language),
                confirmTestTag = "save_username_button",
                onCancel = onDismiss,
                onConfirm = {
                    val trimmed = value.trim()
                    if (trimmed.isBlank()) error = true else onSave(trimmed)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PinSetupDialog(
    language: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = Ledger.colors
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                V3Strings.settingsPinDialogTitle(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                V3Strings.settingsPinHonestNote(language),
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { next ->
                    if (next.length <= 4 && next.all { it in '0'..'9' }) {
                        pin = next
                        error = false
                    }
                },
                label = { Text(V3Strings.settingsPinFieldLabel(language)) },
                singleLine = true,
                isError = error,
                supportingText = if (error) {
                    { Text(V3Strings.settingsPinInvalid(language), color = colors.stamp) }
                } else null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = LedgerShapes.field,
                colors = settingsFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_security_pin_input"),
            )
            SheetActionRow(
                cancelLabel = V3Strings.cancel(language),
                confirmLabel = V3Strings.settingsSaveAction(language),
                confirmTestTag = "save_pin_button",
                onCancel = onDismiss,
                onConfirm = {
                    if (pin.length != 4) error = true else onSave(pin)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UsdRateDialog(
    language: String,
    initialRate: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    val colors = Ledger.colors
    var input by remember(initialRate) { mutableStateOf(initialRate.toInt().toString()) }
    var error by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                V3Strings.settingsEditRateTitle(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(V3Strings.settingsRateHint(language), style = LedgerType.rowMeta, color = colors.inkMuted)
            OutlinedTextField(
                value = input,
                onValueChange = { next ->
                    input = next.filter(Char::isDigit).take(9)
                    error = false
                },
                prefix = { Text("Rp") },
                singleLine = true,
                isError = error,
                supportingText = if (error) {
                    { Text(V3Strings.settingsRateInvalid(language), color = colors.stamp) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahVisualTransformation(),
                shape = LedgerShapes.field,
                colors = settingsFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("usd_rate_input"),
            )
            SheetActionRow(
                cancelLabel = V3Strings.cancel(language),
                confirmLabel = V3Strings.settingsSaveAction(language),
                confirmTestTag = "save_usd_rate_button",
                onCancel = onDismiss,
                onConfirm = {
                    val value = input.toDoubleOrNull()
                    if (value == null || value <= 0.0) error = true else onSave(value)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun AccountManageDialog(
    language: String,
    existing: Account?,
    onDismiss: () -> Unit,
    onSaveNew: (name: String, type: String, openingBalance: Double) -> Unit,
    onUpdate: (Account) -> Unit,
    onSetArchived: (Account, Boolean) -> Unit,
) {
    val colors = Ledger.colors
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember(existing) { mutableStateOf(existing?.type ?: AccountType.BANK) }
    var opening by remember(existing) {
        mutableStateOf(
            if (existing == null || existing.initialBalance == 0.0) ""
            else existing.initialBalance.toLong().toString(),
        )
    }
    var nameError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = LedgerSpace.lg)
                .padding(bottom = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Text(
                if (existing == null) V3Strings.addAccountTitle(language)
                else V3Strings.settingsEditAccountTitle(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40); nameError = false },
                label = { Text(V3Strings.fieldName(language)) },
                placeholder = { Text(V3Strings.fieldNameHint(language)) },
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text(V3Strings.nameRequired(language), color = colors.stamp) }
                } else null,
                shape = LedgerShapes.field,
                colors = settingsFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_account_name_input"),
            )
            Text(V3Strings.fieldType(language), style = LedgerType.groupHeader, color = colors.inkMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                listOf(AccountType.CASH, AccountType.BANK, AccountType.EWALLET).forEach { option ->
                    val selected = type == option
                    FilterChip(
                        selected = selected,
                        onClick = { type = option },
                        label = { Text(V3Strings.accountTypeLabel(language, option)) },
                        shape = LedgerShapes.chip,
                        colors = settingsChipColors(),
                        border = settingsChipBorder(selected),
                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                    )
                }
            }
            OutlinedTextField(
                value = opening,
                onValueChange = { opening = it.filter(Char::isDigit).take(13) },
                label = { Text(V3Strings.fieldOpening(language)) },
                prefix = { Text("Rp") },
                supportingText = { Text(V3Strings.fieldOpeningHint(language)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = RupiahVisualTransformation(),
                shape = LedgerShapes.field,
                colors = settingsFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (existing != null) {
                if (existing.id == DEFAULT_ACCOUNT_ID) {
                    Text(
                        V3Strings.settingsDefaultAccountLockedNote(language),
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                } else {
                    LedgerSecondaryButton(
                        text = if (existing.isArchived) V3Strings.settingsUnarchiveAccount(language)
                        else V3Strings.settingsArchiveAccount(language),
                        onClick = { onSetArchived(existing, !existing.isArchived) },
                        containerColor = colors.card,
                        contentColor = if (existing.isArchived) colors.cobalt else colors.stamp,
                        borderColor = if (existing.isArchived) colors.ink else colors.stamp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_account_archive_btn"),
                    )
                }
            }
            SheetActionRow(
                cancelLabel = V3Strings.cancel(language),
                confirmLabel = if (existing == null) V3Strings.save(language) else V3Strings.settingsSaveAction(language),
                confirmTestTag = "settings_account_save_btn",
                onCancel = onDismiss,
                onConfirm = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        nameError = true
                    } else {
                        val openingVal = opening.toDoubleOrNull() ?: 0.0
                        if (existing == null) {
                            onSaveNew(trimmed, type, openingVal)
                        } else {
                            onUpdate(existing.copy(name = trimmed, type = type, initialBalance = openingVal))
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    cancelLabel: String,
    confirmLabel: String,
    confirmTestTag: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
    ) {
        LedgerSecondaryButton(
            text = cancelLabel,
            onClick = onCancel,
            modifier = Modifier.weight(1f),
        )
        LedgerPrimaryButton(
            text = confirmLabel,
            onClick = onConfirm,
            elevated = false,
            modifier = Modifier
                .weight(1f)
                .testTag(confirmTestTag),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonitoredAppsSheet(
    language: String,
    apps: List<OfficialFinancialApp>,
    mutedPackages: Set<String>,
    onToggleApp: (OfficialFinancialApp, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Ledger.colors
    val banks = remember(apps) { apps.filter { !it.isWallet } }
    val wallets = remember(apps) { apps.filter { it.isWallet } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            item {
                Text(
                    V3Strings.settingsNotifAppsTitle(language),
                    style = LedgerType.screenTitle,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
            item {
                Text(
                    V3Strings.settingsNotifAppsSheetNote(language),
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
                )
            }
            item {
                Text(
                    V3Strings.settingsAppGroupBank(language),
                    style = LedgerType.groupHeader,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = LedgerSpace.xs),
                )
            }
            itemsIndexed(banks, key = { _, app -> "bank_${app.name}" }) { index, app ->
                val enabled = app.packages.any { it !in mutedPackages }
                AppToggleRow(
                    app = app,
                    enabled = enabled,
                    showRule = index < banks.lastIndex,
                    onToggle = { onToggleApp(app, it) },
                )
            }
            item {
                Text(
                    V3Strings.settingsAppGroupWallet(language),
                    style = LedgerType.groupHeader,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(top = LedgerSpace.sm),
                )
            }
            itemsIndexed(wallets, key = { _, app -> "wallet_${app.name}" }) { index, app ->
                val enabled = app.packages.any { it !in mutedPackages }
                AppToggleRow(
                    app = app,
                    enabled = enabled,
                    showRule = index < wallets.lastIndex,
                    onToggle = { onToggleApp(app, it) },
                )
            }
            item { Spacer(Modifier.heightIn(min = LedgerSpace.lg)) }
        }
    }
}

@Composable
private fun AppToggleRow(
    app: OfficialFinancialApp,
    enabled: Boolean,
    showRule: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = Ledger.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LedgerSpace.touchTarget)
                .padding(vertical = LedgerSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(app.name, style = LedgerType.rowTitle, color = colors.ink)
                Text(
                    app.packages.joinToString(", "),
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(LedgerSpace.sm))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = settingsSwitchColors(),
                modifier = Modifier.testTag("notif_app_switch_${app.name.lowercase().replace(" ", "_")}"),
            )
        }
        if (showRule) HorizontalDivider(thickness = 1.dp, color = colors.rule)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DismissedNotificationsSheet(
    language: String,
    events: List<PendingEvent>,
    packageLabels: Map<String, String>,
    now: Long,
    onRestore: (PendingEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Ledger.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            item {
                Text(
                    V3Strings.settingsDismissedTitle(language),
                    style = LedgerType.screenTitle,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (events.isEmpty()) {
                item {
                    LedgerCard(
                        elevated = false,
                        containerColor = colors.paper,
                        bodyPadding = PaddingValues(LedgerSpace.lg),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            V3Strings.settingsDismissedEmptyTitle(language),
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                        )
                        Text(
                            V3Strings.settingsDismissedEmptyBody(language),
                            style = LedgerType.rowMeta,
                            color = colors.inkMuted,
                        )
                    }
                }
            } else {
                itemsIndexed(events, key = { _, e -> e.id }) { _, event ->
                    val appName = packageLabels[event.packageName.lowercase()] ?: event.packageName
                    val timeText = LedgerEntries.whenLabel(event.postTime, now)
                    LedgerCard(
                        elevated = false,
                        containerColor = colors.paper,
                        bodyPadding = PaddingValues(LedgerSpace.md),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(appName, style = LedgerType.groupHeader, color = colors.ink)
                            Text(timeText, style = LedgerType.rowMeta, color = colors.inkMuted)
                        }
                        if (event.title.isNotBlank()) {
                            Text(event.title, style = LedgerType.rowTitle, color = colors.ink)
                        }
                        if (event.body.isNotBlank()) {
                            Text(
                                event.body,
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            LedgerSecondaryButton(
                                text = V3Strings.settingsRestoreAction(language),
                                onClick = { onRestore(event) },
                                containerColor = colors.card,
                                contentColor = colors.cobalt,
                                borderColor = colors.ink,
                                modifier = Modifier.testTag("restore_dismissed_${event.id}"),
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.heightIn(min = LedgerSpace.lg)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RestoreBackupConfirmDialog(
    language: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = Ledger.colors
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = LedgerSpace.lg),
    ) {
        LedgerCard(
            elevated = false,
            headerColor = colors.stamp,
            headerContentColor = colors.onStamp,
            header = {
                Text(
                    AppStrings.restoreConfirmTitle(language),
                    style = LedgerType.rowTitle,
                    fontWeight = FontWeight.Bold,
                    color = colors.onStamp,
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
                    AppStrings.restoreConfirmBody(language),
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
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
                        text = AppStrings.restoreConfirmAction(language),
                        onClick = onConfirm,
                        elevated = false,
                        containerColor = colors.stamp,
                        contentColor = colors.onStamp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfPreviewSheet(
    language: String,
    result: PdfExportResult,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = Ledger.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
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
                V3Strings.settingsPdfPreviewTitle(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                V3Strings.settingsPdfSaved(language, result.savedLocation),
                style = LedgerType.rowMeta,
                color = colors.green,
            )
            LedgerCard(
                elevated = false,
                containerColor = colors.paper,
                bodyPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
            ) {
                Text(
                    text = result.previewText,
                    style = LedgerType.rowMeta,
                    color = colors.ink,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(LedgerSpace.md),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                LedgerSecondaryButton(
                    text = V3Strings.settingsCloseAction(language),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                if (result.shareUri != null) {
                    LedgerPrimaryButton(
                        text = V3Strings.settingsPdfShareAction(language),
                        onClick = onShare,
                        elevated = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pdf_share_button"),
                    )
                }
            }
        }
    }
}
