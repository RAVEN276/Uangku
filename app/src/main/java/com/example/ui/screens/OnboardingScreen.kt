package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FinanceViewModel
import com.example.ui.OnboardingAccountPreset
import com.example.ui.OnboardingAccountSelection
import com.example.ui.OnboardingViewModel
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.design.MotionPreset
import com.example.ui.design.ledgerSpec
import com.example.ui.util.V3Strings
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier,
    onboardingViewModel: OnboardingViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val biometricAvailable = remember(context) { onboardingViewModel.canUseStrongBiometric(context) }

    var hasNotificationAccess by remember {
        mutableStateOf(onboardingViewModel.isNotificationAccessGranted(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = onboardingViewModel.isNotificationAccessGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isSaving by remember { mutableStateOf(false) }

    OnboardingContent(
        language = appLanguage,
        currency = currency,
        biometricHardwareAvailable = biometricAvailable,
        hasNotificationAccess = hasNotificationAccess,
        isSaving = isSaving,
        snackbar = snackbar,
        onSelectLanguage = { viewModel.setLanguage(it) },
        onOpenNotificationSettings = {
            runCatching {
                context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }.onFailure {
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(
                        message = V3Strings.settingsNotifSystemOpenFailed(appLanguage),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        },
        onCompleteOnboarding = { name, pinEnabled, pin, bioEnabled, selections, enableBankNotif ->
            if (isSaving) return@OnboardingContent
            isSaving = true
            onboardingViewModel.saveAccountsAndFinish(selections) {
                viewModel.setBankNotificationEnabled(enableBankNotif)
                viewModel.setOnboardingCompleted(
                    name = name,
                    pinEnabled = pinEnabled,
                    pin = pin,
                    biomEnabled = pinEnabled && bioEnabled,
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
fun OnboardingContent(
    language: String,
    currency: String,
    biometricHardwareAvailable: Boolean,
    hasNotificationAccess: Boolean,
    isSaving: Boolean = false,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onSelectLanguage: (String) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onCompleteOnboarding: (
        name: String,
        pinEnabled: Boolean,
        pin: String,
        bioEnabled: Boolean,
        selections: List<OnboardingAccountSelection>,
        enableBankNotif: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    var step by rememberSaveable { mutableIntStateOf(0) }

    // Langkah 1: Kenalan + kunci layar opsional
    var userName by rememberSaveable { mutableStateOf("") }
    var pinEnabled by rememberSaveable { mutableStateOf(false) }
    var pinValue by rememberSaveable { mutableStateOf("") }
    var biometricEnabled by rememberSaveable { mutableStateOf(false) }
    var showNameError by rememberSaveable { mutableStateOf(false) }
    var showPinError by rememberSaveable { mutableStateOf(false) }

    // Langkah 2: Pilih rekening
    var selections by remember {
        mutableStateOf(
            listOf(
                OnboardingAccountSelection(
                    key = "tunai",
                    name = "Tunai",
                    type = com.example.data.model.AccountType.CASH,
                    providerKey = null,
                    isCashDefault = true,
                )
            )
        )
    }

    val snackbarBg = if (colors.isDark) colors.cobaltSoft else colors.ink
    val snackbarFg = if (colors.isDark) colors.ink else colors.paper

    val stepTitle = when (step) {
        0 -> V3Strings.onboardingStep1Title(language)
        1 -> V3Strings.onboardingStep2Title(language)
        else -> V3Strings.onboardingStep3Title(language)
    }
    val stepSubtitle = when (step) {
        0 -> V3Strings.onboardingStep1Subtitle(language)
        1 -> V3Strings.onboardingStep2Subtitle(language)
        else -> V3Strings.onboardingStep3Subtitle(language)
    }
    val stepNumber = "0${step + 1}"

    BackHandler(enabled = step > 0 && !isSaving) {
        step -= 1
    }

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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val horizontalPad = if (maxWidth >= LedgerSpace.wideBreakpoint) LedgerSpace.xxl else LedgerSpace.lg

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                // Bilah atas biru kobalt ringkas (tetap): kembali, penanda langkah, dan bahasa
                LedgerHeaderBand(
                    containerColor = colors.headerBg,
                    contentColor = colors.onHeaderBg,
                    showBottomBorder = false,
                    contentPadding = PaddingValues(
                        horizontal = horizontalPad,
                        vertical = LedgerSpace.xs,
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (step > 0) {
                                IconButton(
                                    onClick = { if (!isSaving) step -= 1 },
                                    modifier = Modifier.testTag("onboarding_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = V3Strings.backLabel(language),
                                        tint = colors.onHeaderBg,
                                    )
                                }
                            }
                            Text(
                                text = V3Strings.onboardingStepLabel(language, step + 1, 3),
                                style = LedgerType.groupHeader,
                                color = colors.onHeaderBg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("onboarding_step_indicator"),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                            listOf("id" to "ID", "en" to "EN").forEach { (code, label) ->
                                val selected = if (code == "en") language.equals("en", ignoreCase = true) else !language.equals("en", ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectLanguage(code) },
                                    label = {
                                        Text(
                                            text = label,
                                            style = LedgerType.navLabel,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    },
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
                                        selectedContainerColor = colors.yellow,
                                        selectedLabelColor = colors.onYellow,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = LedgerSpace.touchTarget)
                                        .testTag("onboarding_lang_$code"),
                                )
                            }
                        }
                    }
                }

                val stepScrollState = rememberScrollState()
                androidx.compose.runtime.LaunchedEffect(step) {
                    stepScrollState.scrollTo(0)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(stepScrollState),
                ) {
                    // Lanjutan pita kepala biru kobalt (ikut tergulir): angka langkah besar, judul, dan indikator 3 segmen
                    LedgerHeaderBand(
                        containerColor = colors.headerBg,
                        contentColor = colors.onHeaderBg,
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            top = LedgerSpace.xs,
                            bottom = LedgerSpace.md,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = stepNumber,
                                    style = LedgerType.amountHero.copy(
                                        fontSize = 44.sp,
                                        lineHeight = 52.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = colors.yellow,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                                ) {
                                    Text(
                                        text = stepTitle,
                                        style = LedgerType.screenTitle,
                                        color = colors.onHeaderBg,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(
                                        text = stepSubtitle,
                                        style = LedgerType.rowMeta,
                                        color = colors.onHeaderBg,
                                    )
                                }
                            }

                            // Indikator kemajuan 3 segmen rata berbingkai tinta 2dp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                            ) {
                                for (idx in 0..2) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .background(if (idx <= step) colors.yellow else colors.card)
                                            .border(LedgerStroke.border, colors.ink),
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = LedgerSpace.lg),
                    ) {
                    val softSpec = ledgerSpec<Float>(MotionPreset.Soft)
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            fadeIn(softSpec) togetherWith fadeOut(softSpec)
                        },
                        label = "onboarding_step_transition",
                    ) { currentStep ->
                    when (currentStep) {
                        0 -> OnboardingStepKenalan(
                            language = language,
                            userName = userName,
                            onUserNameChange = {
                                userName = it
                                if (it.isNotBlank()) showNameError = false
                            },
                            pinEnabled = pinEnabled,
                            onPinEnabledChange = { enabled ->
                                pinEnabled = enabled
                                if (!enabled) {
                                    pinValue = ""
                                    biometricEnabled = false
                                    showPinError = false
                                }
                            },
                            pinValue = pinValue,
                            onPinValueChange = {
                                pinValue = it
                                if (it.length == 4) showPinError = false
                            },
                            biometricEnabled = biometricEnabled,
                            onBiometricEnabledChange = { biometricEnabled = it },
                            biometricHardwareAvailable = biometricHardwareAvailable,
                            showNameError = showNameError,
                            showPinError = showPinError,
                            onNext = {
                                val nameOk = userName.isNotBlank()
                                val pinOk = !pinEnabled || pinValue.length == 4
                                showNameError = !nameOk
                                showPinError = !pinOk
                                if (nameOk && pinOk) {
                                    step = 1
                                }
                            },
                        )

                        1 -> OnboardingStepRekening(
                            language = language,
                            currency = currency,
                            selections = selections,
                            onTogglePreset = { preset: OnboardingAccountPreset ->
                                selections = if (selections.any { it.key == preset.key }) {
                                    selections.filterNot { it.key == preset.key }
                                } else {
                                    selections + OnboardingAccountSelection(
                                        key = preset.key,
                                        name = preset.name,
                                        type = preset.type,
                                        providerKey = preset.providerKey,
                                        isCashDefault = preset.isCashDefault,
                                    )
                                }
                            },
                            onAddCustomAccount = { name, type ->
                                val key = "custom_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
                                if (selections.none { it.name.equals(name, ignoreCase = true) }) {
                                    selections = selections + OnboardingAccountSelection(
                                        key = key,
                                        name = name,
                                        type = type,
                                        providerKey = null,
                                    )
                                }
                            },
                            onRemoveSelection = { key ->
                                selections = selections.filterNot { it.key == key }
                            },
                            onUpdateOpeningDigits = { key, digits ->
                                selections = selections.map { item ->
                                    if (item.key == key) item.copy(openingDigits = digits) else item
                                }
                            },
                            onSaveAccounts = { step = 2 },
                            onSkipStep = {
                                selections = emptyList()
                                step = 2
                            },
                        )

                        else -> OnboardingStepNotifikasi(
                            language = language,
                            hasNotificationAccess = hasNotificationAccess,
                            isSaving = isSaving,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onFinishWithNotificationAccess = {
                                onCompleteOnboarding(
                                    userName.trim(),
                                    pinEnabled,
                                    pinValue,
                                    biometricEnabled,
                                    selections,
                                    true,
                                )
                            },
                            onFinishManualOnly = {
                                onCompleteOnboarding(
                                    userName.trim(),
                                    pinEnabled,
                                    pinValue,
                                    biometricEnabled,
                                    selections,
                                    false,
                                )
                            },
                        )
                        }
                    }
                    }
                    Spacer(Modifier.height(LedgerSpace.md))
                }
            }
        }
    }
}
