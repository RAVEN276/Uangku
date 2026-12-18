package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import com.example.ui.design.LedgerIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountType
import com.example.ui.OnboardingAccountPreset
import com.example.ui.OnboardingAccountSelection
import com.example.ui.OnboardingViewModel
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerType
import com.example.ui.util.V3Strings

@Composable
internal fun OnboardingStepKenalan(
    language: String,
    userName: String,
    onUserNameChange: (String) -> Unit,
    pinEnabled: Boolean,
    onPinEnabledChange: (Boolean) -> Unit,
    pinValue: String,
    onPinValueChange: (String) -> Unit,
    biometricEnabled: Boolean,
    onBiometricEnabledChange: (Boolean) -> Unit,
    biometricHardwareAvailable: Boolean,
    showNameError: Boolean,
    showPinError: Boolean,
    onNext: () -> Unit,
) {
    val colors = Ledger.colors
    val pinReady = pinValue.length == 4

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
            Text(
                text = V3Strings.onboardingStep1Title(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = V3Strings.onboardingStep1Subtitle(language),
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
            )
        }

        OutlinedTextField(
            value = userName,
            onValueChange = { onUserNameChange(it.take(40)) },
            label = { Text(V3Strings.onboardingNicknameLabel(language)) },
            placeholder = { Text(V3Strings.onboardingNicknamePlaceholder(language)) },
            singleLine = true,
            isError = showNameError && userName.isBlank(),
            supportingText = if (showNameError && userName.isBlank()) {
                { Text(V3Strings.onboardingNicknameRequired(language), color = colors.stamp) }
            } else {
                null
            },
            shape = LedgerShapes.field,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_username_input"),
        )

        Surface(
            shape = LedgerShapes.card,
            color = colors.card,
            border = BorderStroke(1.dp, colors.rule),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LedgerSpace.lg),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                Text(
                    text = V3Strings.onboardingLockSectionTitle(language),
                    style = LedgerType.groupHeader,
                    color = colors.inkMuted,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = LedgerSpace.touchTarget)
                        .toggleable(
                            value = pinEnabled,
                            role = Role.Switch,
                            onValueChange = onPinEnabledChange,
                        )
                        .testTag("onboarding_pin_switch"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = V3Strings.onboardingPinToggleTitle(language),
                        style = LedgerType.rowTitle,
                        color = colors.ink,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = LedgerSpace.md),
                    )
                    Switch(
                        checked = pinEnabled,
                        onCheckedChange = null,
                    )
                }

                Text(
                    text = V3Strings.onboardingPinHonestNote(language),
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
                    modifier = Modifier.testTag("onboarding_pin_honest_note"),
                )

                AnimatedVisibility(visible = pinEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.md)) {
                        OutlinedTextField(
                            value = pinValue,
                            onValueChange = { input ->
                                val clean = input.filter(Char::isDigit).take(4)
                                onPinValueChange(clean)
                            },
                            label = { Text(V3Strings.onboardingPinFieldLabel(language)) },
                            placeholder = { Text(V3Strings.onboardingPinFieldPlaceholder(language)) },
                            singleLine = true,
                            isError = (showPinError || pinValue.isNotEmpty()) && !pinReady,
                            supportingText = if ((showPinError || pinValue.isNotEmpty()) && !pinReady) {
                                { Text(V3Strings.onboardingPinError(language), color = colors.stamp) }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = LedgerShapes.field,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_pin_input"),
                        )

                        if (biometricHardwareAvailable) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = LedgerSpace.touchTarget)
                                    .toggleable(
                                        value = biometricEnabled && pinReady,
                                        enabled = pinReady,
                                        role = Role.Switch,
                                        onValueChange = onBiometricEnabledChange,
                                    )
                                    .testTag("onboarding_biometric_switch"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = LedgerSpace.md),
                                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.hairline),
                                ) {
                                    Text(
                                        text = V3Strings.onboardingBiometricToggle(language),
                                        style = LedgerType.rowTitle,
                                        color = if (pinReady) colors.ink else colors.inkMuted,
                                    )
                                    if (!pinReady) {
                                        Text(
                                            text = V3Strings.onboardingBiometricHint(language),
                                            style = LedgerType.rowMeta,
                                            color = colors.inkMuted,
                                        )
                                    }
                                }
                                Switch(
                                    checked = biometricEnabled && pinReady,
                                    onCheckedChange = null,
                                    enabled = pinReady,
                                )
                            }
                        } else {
                            Text(
                                text = V3Strings.onboardingBiometricUnavailable(language),
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onNext,
            shape = LedgerShapes.button,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.green,
                contentColor = colors.onGreen,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LedgerSpace.touchTarget)
                .testTag("onboarding_step1_next"),
        ) {
            Text(
                text = V3Strings.onboardingStep1Action(language),
                style = LedgerType.rowTitle,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingStepRekening(
    language: String,
    currency: String,
    selections: List<OnboardingAccountSelection>,
    onTogglePreset: (OnboardingAccountPreset) -> Unit,
    onAddCustomAccount: (name: String, type: String) -> Unit,
    onRemoveSelection: (key: String) -> Unit,
    onUpdateOpeningDigits: (key: String, digits: String) -> Unit,
    onSaveAccounts: () -> Unit,
    onSkipStep: () -> Unit,
) {
    val colors = Ledger.colors
    var showCustomForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customType by remember { mutableStateOf(AccountType.BANK) }
    var customNameError by remember { mutableStateOf(false) }

    val selectedKeys = remember(selections) { selections.map { it.key }.toSet() }
    val customSelections = remember(selections) {
        val presetKeys = OnboardingViewModel.DEFAULT_PRESETS.map { it.key }.toSet()
        selections.filter { it.key !in presetKeys }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
            Text(
                text = V3Strings.onboardingStep2Title(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = V3Strings.onboardingStep2Subtitle(language),
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OnboardingViewModel.DEFAULT_PRESETS.forEach { preset ->
                val label = if (preset.isCashDefault) V3Strings.onboardingAccountTunai(language) else preset.name
                val selected = preset.key in selectedKeys
                FilterChip(
                    selected = selected,
                    onClick = { onTogglePreset(preset) },
                    label = { Text(label, style = LedgerType.navLabel) },
                    shape = LedgerShapes.chip,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.card,
                        labelColor = colors.ink,
                        selectedContainerColor = colors.greenContainer,
                        selectedLabelColor = colors.onGreenContainer,
                    ),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("onboarding_chip_${preset.key}"),
                )
            }

            customSelections.forEach { custom ->
                FilterChip(
                    selected = true,
                    onClick = { onRemoveSelection(custom.key) },
                    label = { Text(custom.name, style = LedgerType.navLabel) },
                    shape = LedgerShapes.chip,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.greenContainer,
                        selectedLabelColor = colors.onGreenContainer,
                    ),
                    modifier = Modifier
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("onboarding_chip_${custom.key}"),
                )
            }

            FilterChip(
                selected = showCustomForm,
                onClick = { showCustomForm = !showCustomForm },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text(V3Strings.onboardingAccountOther(language), style = LedgerType.navLabel) },
                shape = LedgerShapes.chip,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.card,
                    labelColor = colors.ink,
                    selectedContainerColor = colors.greenContainer,
                    selectedLabelColor = colors.onGreenContainer,
                ),
                modifier = Modifier
                    .heightIn(min = LedgerSpace.touchTarget)
                    .testTag("onboarding_account_other_chip"),
            )
        }

        AnimatedVisibility(visible = showCustomForm) {
            Surface(
                shape = LedgerShapes.card,
                color = colors.card,
                border = BorderStroke(1.dp, colors.rule),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(LedgerSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                ) {
                    Text(
                        text = V3Strings.onboardingCustomSectionTitle(language),
                        style = LedgerType.groupHeader,
                        color = colors.ink,
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = {
                            customName = it.take(40)
                            customNameError = false
                        },
                        label = { Text(V3Strings.onboardingCustomNameLabel(language)) },
                        placeholder = { Text(V3Strings.onboardingCustomNameHint(language)) },
                        singleLine = true,
                        isError = customNameError,
                        supportingText = if (customNameError) {
                            { Text(V3Strings.nameRequired(language), color = colors.stamp) }
                        } else {
                            null
                        },
                        shape = LedgerShapes.field,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_custom_account_name"),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                    ) {
                        listOf(AccountType.BANK, AccountType.EWALLET, AccountType.CASH).forEach { typeOption ->
                            FilterChip(
                                selected = customType == typeOption,
                                onClick = { customType = typeOption },
                                label = { Text(V3Strings.accountTypeLabel(language, typeOption)) },
                                shape = LedgerShapes.chip,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = colors.paper,
                                    labelColor = colors.ink,
                                    selectedContainerColor = colors.greenContainer,
                                    selectedLabelColor = colors.onGreenContainer,
                                ),
                                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val trimmed = customName.trim()
                            if (trimmed.isEmpty()) {
                                customNameError = true
                            } else {
                                onAddCustomAccount(trimmed, customType)
                                customName = ""
                                customNameError = false
                                showCustomForm = false
                            }
                        },
                        shape = LedgerShapes.button,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.green,
                            contentColor = colors.onGreen,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("onboarding_custom_account_add"),
                    ) {
                        Text(V3Strings.onboardingCustomAddAction(language), style = LedgerType.rowTitle)
                    }
                }
            }
        }

        if (selections.isEmpty()) {
            Surface(
                shape = LedgerShapes.card,
                color = colors.card,
                border = BorderStroke(1.dp, colors.rule),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = V3Strings.onboardingNoAccountNote(language),
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(LedgerSpace.lg),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm)) {
                selections.forEach { sel ->
                    val displayName = if (sel.isCashDefault) V3Strings.onboardingAccountTunai(language) else sel.name
                    Surface(
                        shape = LedgerShapes.card,
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.rule),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(LedgerSpace.lg),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = LedgerType.rowTitle,
                                        color = colors.ink,
                                    )
                                    Text(
                                        text = V3Strings.accountTypeLabel(language, sel.type),
                                        style = LedgerType.rowMeta,
                                        color = colors.inkMuted,
                                    )
                                }
                                if (sel.openingDigits.isNotEmpty()) {
                                    TextButton(
                                        onClick = { onUpdateOpeningDigits(sel.key, "") },
                                        modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                                    ) {
                                        Text(
                                            text = V3Strings.onboardingFillLaterChip(language),
                                            color = colors.inkMuted,
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = sel.openingDigits,
                                onValueChange = { raw ->
                                    onUpdateOpeningDigits(sel.key, raw.filter(Char::isDigit).take(13))
                                },
                                label = { Text(V3Strings.fieldOpening(language)) },
                                prefix = if (currency == "IDR") ({ Text("Rp") }) else null,
                                placeholder = { Text("0") },
                                supportingText = { Text(V3Strings.onboardingOpeningOptionalHint(language)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                visualTransformation = RupiahVisualTransformation(),
                                shape = LedgerShapes.field,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_balance_${sel.key}"),
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm)) {
            Button(
                onClick = onSaveAccounts,
                shape = LedgerShapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.green,
                    contentColor = colors.onGreen,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LedgerSpace.touchTarget)
                    .testTag("onboarding_step2_next"),
            ) {
                Text(
                    text = V3Strings.onboardingStep2PrimaryAction(language),
                    style = LedgerType.rowTitle,
                )
            }

            OutlinedButton(
                onClick = onSkipStep,
                shape = LedgerShapes.button,
                border = BorderStroke(1.dp, colors.rule),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LedgerSpace.touchTarget)
                    .testTag("onboarding_step2_skip"),
            ) {
                Text(
                    text = V3Strings.onboardingStep2SkipAction(language),
                    style = LedgerType.rowTitle,
                )
            }
        }
    }
}

@Composable
internal fun OnboardingStepNotifikasi(
    language: String,
    hasNotificationAccess: Boolean,
    isSaving: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onFinishWithNotificationAccess: () -> Unit,
    onFinishManualOnly: () -> Unit,
) {
    val colors = Ledger.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
            Text(
                text = V3Strings.onboardingStep3Title(language),
                style = LedgerType.screenTitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = V3Strings.onboardingStep3Subtitle(language),
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
            )
        }

        Surface(
            shape = LedgerShapes.card,
            color = colors.card,
            border = BorderStroke(1.dp, colors.rule),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LedgerSpace.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = V3Strings.onboardingNotifStatusLabel(language),
                    style = LedgerType.rowTitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (hasNotificationAccess) {
                        V3Strings.onboardingNotifStatusOn(language)
                    } else {
                        V3Strings.onboardingNotifStatusOff(language)
                    },
                    style = LedgerType.groupHeader,
                    color = if (hasNotificationAccess) colors.green else colors.inkMuted,
                    modifier = Modifier.testTag("onboarding_notif_status"),
                )
            }
        }

        Surface(
            shape = LedgerShapes.card,
            color = colors.card,
            border = BorderStroke(1.dp, colors.rule),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LedgerSpace.lg),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = LedgerIcons.NotificationsActiveOutlined,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                        Text(
                            text = V3Strings.onboardingNotifReadTitle(language),
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                        )
                        Text(
                            text = V3Strings.onboardingNotifReadBody(language),
                            style = LedgerType.rowMeta,
                            color = colors.inkMuted,
                        )
                    }
                }

                HorizontalDivider(color = colors.rule)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = LedgerIcons.VisibilityOffOutlined,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                        Text(
                            text = V3Strings.onboardingNotifSkipTitle(language),
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                        )
                        Text(
                            text = V3Strings.onboardingNotifSkipBody(language),
                            style = LedgerType.rowMeta,
                            color = colors.inkMuted,
                        )
                    }
                }
            }
        }

        Text(
            text = V3Strings.onboardingNotifHonestNote(language),
            style = LedgerType.rowMeta,
            color = colors.inkMuted,
        )

        Spacer(Modifier.height(LedgerSpace.xs))

        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm)) {
            if (hasNotificationAccess) {
                Button(
                    onClick = onFinishWithNotificationAccess,
                    enabled = !isSaving,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.green,
                        contentColor = colors.onGreen,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("onboarding_finish_notif_button"),
                ) {
                    Text(
                        text = if (isSaving) V3Strings.onboardingSavingSetup(language) else V3Strings.onboardingEnterApp(language),
                        style = LedgerType.rowTitle,
                    )
                }
            } else {
                Button(
                    onClick = onOpenNotificationSettings,
                    enabled = !isSaving,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.green,
                        contentColor = colors.onGreen,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("onboarding_open_notif_settings"),
                ) {
                    Text(
                        text = V3Strings.onboardingOpenNotifSettings(language),
                        style = LedgerType.rowTitle,
                    )
                }
            }

            OutlinedButton(
                onClick = onFinishManualOnly,
                enabled = !isSaving,
                shape = LedgerShapes.button,
                border = BorderStroke(1.dp, colors.rule),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LedgerSpace.touchTarget)
                    .testTag("onboarding_manual_only_button"),
            ) {
                Text(
                    text = if (isSaving) V3Strings.onboardingSavingSetup(language) else V3Strings.onboardingManualOnly(language),
                    style = LedgerType.rowTitle,
                )
            }
        }
    }
}
