package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import com.example.ui.design.LedgerIcons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.data.model.Account
import com.example.data.model.PendingEvent
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.domain.PdfExportResult
import com.example.service.MyNotificationListenerService
import com.example.service.MyNotificationListenerService.OfficialFinancialApp
import com.example.service.TransactionNotifier
import com.example.ui.FinanceViewModel
import com.example.ui.SettingsViewModel
import com.example.ui.design.AmountText
import com.example.ui.design.LeaderLine
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerSecondaryButton
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.util.AppLanguage
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit = {},
    settingsViewModel: SettingsViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val languageMode by viewModel.languageMode.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val isPinEnabled by viewModel.isPinEnabled.collectAsStateWithLifecycle()
    val biometricsEnabled by viewModel.biometricsEnabled.collectAsStateWithLifecycle()
    val bankNotificationEnabled by viewModel.bankNotificationEnabled.collectAsStateWithLifecycle()
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val usdToIdrRate by viewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val themeDark by viewModel.themeDark.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColor.collectAsStateWithLifecycle()

    val accounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val balances by viewModel.accountBalances.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val transfers by viewModel.allTransfers.collectAsStateWithLifecycle()
    val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()

    val dismissedEvents by settingsViewModel.dismissedEvents.collectAsStateWithLifecycle()
    val mutedPackages by settingsViewModel.mutedPackages.collectAsStateWithLifecycle()
    val autoRecordNotifEnabled by settingsViewModel.autoRecordNotificationEnabled.collectAsStateWithLifecycle()
    val reviewNotifEnabled by settingsViewModel.reviewNotificationEnabled.collectAsStateWithLifecycle()

    val money = remember(selectedCurrency, usdToIdrRate) { MoneyFormat(selectedCurrency, usdToIdrRate) }
    val officialApps = remember { MyNotificationListenerService.officialFinancialApps() }
    val biometricHardwareAvailable = remember(context) { settingsViewModel.canUseStrongBiometric(context) }

    var hasNotificationAccess by remember {
        mutableStateOf(MyNotificationListenerService.isNotificationServiceEnabled(context))
    }
    var hasPostNotifPermission by remember {
        mutableStateOf(TransactionNotifier.hasNotificationPermission(context))
    }
    val postNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotifPermission = granted || TransactionNotifier.hasNotificationPermission(context)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = MyNotificationListenerService.isNotificationServiceEnabled(context)
                hasPostNotifPermission = TransactionNotifier.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestPostNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !TransactionNotifier.hasNotificationPermission(context)
        ) {
            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }
    var pdfPreview by remember { mutableStateOf<PdfExportResult?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    fun showUndoableMessage(msg: String, onUndo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val res = snackbar.showSnackbar(
                message = msg,
                actionLabel = V3Strings.undo(language),
                duration = SnackbarDuration.Long,
            )
            if (res == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    SettingsContent(
        language = language,
        languageMode = languageMode,
        userName = userName,
        isPinEnabled = isPinEnabled,
        biometricsEnabled = biometricsEnabled,
        biometricHardwareAvailable = biometricHardwareAvailable,
        bankNotificationEnabled = bankNotificationEnabled,
        hasNotificationAccess = hasNotificationAccess,
        autoRecordNotificationEnabled = autoRecordNotifEnabled,
        reviewNotificationEnabled = reviewNotifEnabled,
        hasPostNotificationPermission = hasPostNotifPermission,
        officialApps = officialApps,
        mutedPackages = mutedPackages,
        dismissedEvents = dismissedEvents,
        accounts = accounts,
        balances = balances,
        selectedCurrency = selectedCurrency,
        usdToIdrRate = usdToIdrRate,
        themeDark = themeDark,
        dynamicColorEnabled = dynamicColorEnabled,
        supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        appVersion = BuildConfig.VERSION_NAME,
        money = money,
        snackbar = snackbar,
        onBack = onBack,
        onSaveUserName = { newName ->
            viewModel.setUserName(newName)
            showMessage(V3Strings.settingsNameSaved(language, newName))
        },
        onSetPin = { newPin ->
            if (viewModel.setPin(newPin)) showMessage(V3Strings.settingsPinSaved(language))
        },
        onDisablePin = { viewModel.togglePinEnabled(false) },
        onToggleBiometrics = { viewModel.toggleBiometrics(it) },
        onLockNow = { viewModel.lockApp() },
        onToggleBankNotification = { viewModel.setBankNotificationEnabled(it) },
        onToggleAutoRecordNotification = { enabled ->
            settingsViewModel.setAutoRecordNotificationEnabled(enabled)
            if (enabled) requestPostNotificationIfNeeded()
        },
        onToggleReviewNotification = { enabled ->
            settingsViewModel.setReviewNotificationEnabled(enabled)
            if (enabled) requestPostNotificationIfNeeded()
        },
        onOpenAppNotificationSettings = {
            runCatching {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                } else {
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                }
                context.startActivity(intent)
            }.onFailure {
                showMessage(V3Strings.settingsPostNotifOpenFailed(language))
            }
        },
        onOpenSystemNotificationSettings = {
            runCatching {
                context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }.onFailure {
                showMessage(V3Strings.settingsNotifSystemOpenFailed(language))
            }
        },
        onToggleMonitoredApp = { app, enabled ->
            settingsViewModel.setAppEnabled(app.packages, enabled)
        },
        onRestoreDismissedEvent = { event ->
            settingsViewModel.restoreDismissedEvent(event)
            showUndoableMessage(V3Strings.settingsRestoredMessage(language)) {
                settingsViewModel.reDismissEvent(event)
            }
        },
        onAddAccount = { name, type, opening ->
            viewModel.addAccount(name, type, null, opening)
        },
        onUpdateAccount = { updated -> viewModel.updateAccount(updated) },
        onSetAccountArchived = { account, archived ->
            viewModel.setAccountArchived(account, archived)
            val msg = if (archived) {
                V3Strings.settingsAccountArchivedMessage(language, account.name)
            } else {
                V3Strings.settingsAccountUnarchivedMessage(language, account.name)
            }
            showUndoableMessage(msg) { viewModel.setAccountArchived(account, !archived) }
        },
        onSelectLanguage = { viewModel.setLanguage(it) },
        onSelectCurrency = { viewModel.setCurrency(it) },
        onSaveUsdRate = { rate ->
            viewModel.setUsdRate(rate)
            val formatted = MoneyFormat("IDR").magnitude(rate)
            showMessage(V3Strings.settingsRateUpdated(language, formatted))
        },
        onBackupJson = {
            settingsViewModel.exportFullBackupJson(context) { path ->
                val msg = if (path != null) {
                    AppStrings.backupSaved(language, path)
                } else {
                    AppStrings.backupFailed(language)
                }
                showMessage(msg)
            }
        },
        onPickRestoreJson = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
        onExportCsv = {
            scope.launch {
                val res = settingsViewModel.exportCsv(context, transactions, transfers, accounts, language)
                res.onSuccess { path -> showMessage(V3Strings.settingsCsvSaved(language, path)) }
                    .onFailure { err -> showMessage(err.message ?: AppStrings.backupFailed(language)) }
            }
        },
        onExportPdf = {
            scope.launch {
                val res = settingsViewModel.exportPdf(
                    context = context,
                    userName = userName,
                    accounts = accounts,
                    balances = balances,
                    transactions = transactions,
                    transfers = transfers,
                    budgets = budgets,
                    money = money,
                    language = language,
                )
                res.onSuccess { pdfPreview = it }
                    .onFailure { err -> showMessage(err.message ?: AppStrings.backupFailed(language)) }
            }
        },
        onToggleDarkTheme = { viewModel.setTheme(it) },
        onToggleDynamicColor = { viewModel.setDynamicColor(it) },
        modifier = modifier,
    )

    pendingRestoreUri?.let { uri ->
        RestoreBackupConfirmDialog(
            language = language,
            onDismiss = { pendingRestoreUri = null },
            onConfirm = {
                pendingRestoreUri = null
                settingsViewModel.importFullBackupJson(uri) { result ->
                    val msg = result.fold(
                        onSuccess = { summary ->
                            summary.settings?.let { s ->
                                s.userName?.takeIf { it.isNotBlank() }?.let { viewModel.setUserName(it) }
                                s.themeDark?.let { viewModel.setTheme(it) }
                                s.dynamicColorEnabled?.let { viewModel.setDynamicColor(it) }
                                s.languageMode?.let { viewModel.setLanguage(it) }
                                s.selectedCurrency?.let { viewModel.setCurrency(it) }
                                s.usdToIdrRate?.takeIf { it > 0.0 }?.let { viewModel.setUsdRate(it) }
                                s.bankNotificationEnabled?.let { viewModel.setBankNotificationEnabled(it) }
                            }
                            val msgLang = summary.settings?.languageMode
                                ?.takeIf { it == "id" || it == "en" }
                                ?: language
                            V3Strings.settingsRestoreSummary(
                                lang = msgLang,
                                txCount = summary.transactions,
                                accountCount = summary.accounts,
                                withSettings = summary.settings != null,
                            )
                        },
                        onFailure = { error -> error.message ?: AppStrings.restoreFailed(language) },
                    )
                    showMessage(msg)
                }
            },
        )
    }

    pdfPreview?.let { result ->
        PdfPreviewSheet(
            language = language,
            result = result,
            onShare = {
                val shareUri = result.shareUri ?: return@PdfPreviewSheet
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, V3Strings.settingsPdfShareAction(language)))
                }.onFailure {
                    showMessage(V3Strings.settingsShareFailed(language))
                }
            },
            onDismiss = { pdfPreview = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    language: String,
    userName: String,
    isPinEnabled: Boolean,
    biometricsEnabled: Boolean,
    biometricHardwareAvailable: Boolean,
    bankNotificationEnabled: Boolean,
    hasNotificationAccess: Boolean,
    officialApps: List<OfficialFinancialApp>,
    mutedPackages: Set<String>,
    dismissedEvents: List<PendingEvent>,
    accounts: List<Account>,
    balances: Map<Int, Double>,
    selectedCurrency: String,
    usdToIdrRate: Double,
    themeDark: Boolean,
    dynamicColorEnabled: Boolean,
    supportsDynamicColor: Boolean,
    appVersion: String,
    money: MoneyFormat,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onSaveUserName: (String) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleBiometrics: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onToggleBankNotification: (Boolean) -> Unit,
    onOpenSystemNotificationSettings: () -> Unit,
    onToggleMonitoredApp: (OfficialFinancialApp, Boolean) -> Unit,
    onRestoreDismissedEvent: (PendingEvent) -> Unit,
    onAddAccount: (String, String, Double) -> Unit,
    onUpdateAccount: (Account) -> Unit,
    onSetAccountArchived: (Account, Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSaveUsdRate: (Double) -> Unit,
    onBackupJson: () -> Unit,
    onPickRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    languageMode: String = language,
    autoRecordNotificationEnabled: Boolean = true,
    reviewNotificationEnabled: Boolean = true,
    hasPostNotificationPermission: Boolean = true,
    onToggleAutoRecordNotification: (Boolean) -> Unit = {},
    onToggleReviewNotification: (Boolean) -> Unit = {},
    onOpenAppNotificationSettings: () -> Unit = {},
) {
    val colors = Ledger.colors
    var showNameDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var showMonitoredApps by remember { mutableStateOf(false) }
    var showDismissedSheet by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showNewAccountDialog by remember { mutableStateOf(false) }

    val enabledAppCount = remember(officialApps, mutedPackages) {
        officialApps.count { app -> app.packages.any { it !in mutedPackages } }
    }
    val packageLabels = remember { MyNotificationListenerService.OFFICIAL_FINANCIAL_PACKAGES }
    val idrFormat = remember { MoneyFormat("IDR") }
    val now = remember { System.currentTimeMillis() }

    val snackbarBg = if (colors.isDark) colors.cobaltSoft else colors.ink
    val snackbarFg = if (colors.isDark) colors.ink else colors.paper

    Scaffold(
        modifier = modifier,
        containerColor = colors.paper,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = snackbarBg,
                    contentColor = snackbarFg,
                    actionColor = colors.yellow,
                    shape = LedgerShapes.button,
                )
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = LedgerSpace.contentMaxWidth)
                    .testTag("settings_lazy_list"),
                contentPadding = PaddingValues(bottom = LedgerSpace.xxl),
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
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(LedgerSpace.touchTarget)
                                    .testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = V3Strings.backLabel(language),
                                    tint = colors.onHeaderBg,
                                )
                            }
                            Spacer(Modifier.width(LedgerSpace.xs))
                            Text(
                                text = V3Strings.navSettings(language),
                                style = LedgerType.screenTitle,
                                color = colors.onHeaderBg,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    }
                }

                // 1. Profil
                item {
                    SectionCard(title = V3Strings.settingsProfileSection(language)) {
                        SettingRow(
                            title = V3Strings.settingsDisplayName(language),
                            subtitle = userName.ifBlank { "-" },
                            showRule = false,
                            onClick = { showNameDialog = true },
                            testTag = "settings_profile_row",
                            trailing = {
                                Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                            },
                        )
                    }
                }

                // 2. Keamanan
                item {
                    SectionCard(title = V3Strings.settingsSecuritySection(language)) {
                        SettingRow(
                            title = V3Strings.settingsPinTitle(language),
                            subtitle = V3Strings.settingsPinSubtitle(language),
                            showRule = true,
                            trailing = {
                                Switch(
                                    checked = isPinEnabled,
                                    onCheckedChange = { turnOn ->
                                        if (turnOn) showPinDialog = true else onDisablePin()
                                    },
                                    colors = settingsSwitchColors(),
                                    modifier = Modifier.testTag("pin_lock_enabled_switch"),
                                )
                            },
                        )
                        val bioEnabled = isPinEnabled && biometricHardwareAvailable
                        val bioSubtitle = when {
                            !biometricHardwareAvailable -> V3Strings.settingsBiometricUnavailable(language)
                            !isPinEnabled -> V3Strings.settingsBiometricNeedPin(language)
                            else -> V3Strings.settingsBiometricReady(language)
                        }
                        SettingRow(
                            title = V3Strings.settingsBiometricTitle(language),
                            subtitle = bioSubtitle,
                            enabled = bioEnabled,
                            showRule = isPinEnabled,
                            trailing = {
                                Switch(
                                    checked = biometricsEnabled && bioEnabled,
                                    onCheckedChange = onToggleBiometrics,
                                    enabled = bioEnabled,
                                    colors = settingsSwitchColors(),
                                    modifier = Modifier.testTag("biometric_switch"),
                                )
                            },
                        )
                        if (isPinEnabled) {
                            SettingRow(
                                title = V3Strings.settingsChangePin(language),
                                subtitle = V3Strings.settingsPinHonestNote(language),
                                showRule = true,
                                onClick = { showPinDialog = true },
                                testTag = "settings_change_pin_row",
                                trailing = {
                                    Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                                },
                            )
                            SettingRow(
                                title = V3Strings.settingsLockNow(language),
                                subtitle = null,
                                showRule = false,
                                onClick = onLockNow,
                                testTag = "settings_lock_now_row",
                                trailing = {
                                    Text(
                                        V3Strings.settingsLockNowAction(language),
                                        style = LedgerType.rowTitle,
                                        color = colors.stamp,
                                    )
                                },
                            )
                        }
                    }
                }

                // 3. Notifikasi
                item {
                    val statusLabel = when {
                        !bankNotificationEnabled -> V3Strings.settingsNotifStatusPaused(language)
                        hasNotificationAccess -> V3Strings.settingsNotifStatusActive(language)
                        else -> V3Strings.settingsNotifStatusNeedsPermission(language)
                    }
                    val statusColor = when {
                        !bankNotificationEnabled -> colors.inkMuted
                        hasNotificationAccess -> colors.green
                        else -> colors.stamp
                    }
                    SectionCard(title = V3Strings.settingsNotifSection(language)) {
                        SettingRow(
                            title = V3Strings.settingsNotifToggleTitle(language),
                            subtitle = V3Strings.settingsNotifToggleSubtitle(language),
                            showRule = true,
                            trailing = {
                                Switch(
                                    checked = bankNotificationEnabled,
                                    onCheckedChange = onToggleBankNotification,
                                    colors = settingsSwitchColors(),
                                    modifier = Modifier.testTag("bank_notif_enabled_switch"),
                                )
                            },
                        )
                        SettingRow(
                            title = V3Strings.settingsAutoRecordNotifTitle(language),
                            subtitle = V3Strings.settingsAutoRecordNotifSubtitle(language),
                            showRule = true,
                            trailing = {
                                Switch(
                                    checked = autoRecordNotificationEnabled,
                                    onCheckedChange = onToggleAutoRecordNotification,
                                    colors = settingsSwitchColors(),
                                    modifier = Modifier.testTag("auto_record_notif_switch"),
                                )
                            },
                        )
                        SettingRow(
                            title = V3Strings.settingsReviewNotifTitle(language),
                            subtitle = V3Strings.settingsReviewNotifSubtitle(language),
                            showRule = true,
                            trailing = {
                                Switch(
                                    checked = reviewNotificationEnabled,
                                    onCheckedChange = onToggleReviewNotification,
                                    colors = settingsSwitchColors(),
                                    modifier = Modifier.testTag("review_notif_switch"),
                                )
                            },
                        )
                        if (!hasPostNotificationPermission && (autoRecordNotificationEnabled || reviewNotificationEnabled)) {
                            SettingRow(
                                title = V3Strings.settingsPostNotifOpenAction(language),
                                subtitle = V3Strings.settingsPostNotifDeniedNote(language),
                                subtitleColor = colors.stamp,
                                showRule = true,
                                onClick = onOpenAppNotificationSettings,
                                testTag = "settings_post_notif_permission_row",
                                trailing = {
                                    Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                                },
                            )
                        }
                        SettingRow(
                            title = V3Strings.settingsNotifSystemTitle(language),
                            subtitle = "${V3Strings.settingsNotifAccessStatus(language)}: $statusLabel. ${V3Strings.settingsNotifSystemSubtitle(language)}",
                            subtitleColor = statusColor,
                            showRule = true,
                            onClick = onOpenSystemNotificationSettings,
                            testTag = "settings_notif_permission_row",
                            trailing = {
                                Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                            },
                        )
                        SettingRow(
                            title = V3Strings.settingsNotifAppsTitle(language),
                            subtitle = V3Strings.settingsNotifAppsCount(language, enabledAppCount, officialApps.size),
                            showRule = true,
                            onClick = { showMonitoredApps = true },
                            testTag = "settings_notif_apps_row",
                            trailing = {
                                Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                            },
                        )
                        val dismissedSummary = if (dismissedEvents.isEmpty()) {
                            V3Strings.settingsDismissedEmptyShort(language)
                        } else {
                            V3Strings.settingsDismissedCount(language, dismissedEvents.size)
                        }
                        SettingRow(
                            title = V3Strings.settingsDismissedTitle(language),
                            subtitle = dismissedSummary,
                            showRule = false,
                            onClick = { showDismissedSheet = true },
                            testTag = "settings_notif_dismissed_row",
                            trailing = {
                                Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                            },
                        )
                    }
                }

                // 4. Rekening
                item {
                    SectionCard(title = V3Strings.settingsAccountsSection(language)) {
                        if (accounts.isEmpty()) {
                            Text(
                                V3Strings.walletEmptyTitle(language),
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                                modifier = Modifier.padding(LedgerSpace.lg),
                            )
                        } else {
                            accounts.forEach { account ->
                                val bal = balances[account.id] ?: account.initialBalance
                                val typeLabel = V3Strings.accountTypeLabel(language, account.type)
                                val sub = buildString {
                                    append(typeLabel)
                                    if (account.isArchived) append(" | ").append(V3Strings.settingsArchivedTag(language))
                                    if (bal < 0) append(". ").append(V3Strings.negativeBalanceNote(language))
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { editingAccount = account }
                                        .heightIn(min = LedgerSpace.rowMinHeight)
                                        .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md)
                                        .testTag("settings_account_${account.id}"),
                                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.hairline),
                                ) {
                                    LeaderLine(
                                        title = { Text(account.name, style = LedgerType.rowTitle, color = colors.ink) },
                                        amount = { AmountText(bal, AmountKind.BALANCE, money) },
                                    )
                                    Text(
                                        sub,
                                        style = LedgerType.rowMeta,
                                        color = if (bal < 0) colors.stamp else colors.inkMuted,
                                    )
                                }
                                HorizontalDivider(thickness = 1.dp, color = colors.rule)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(LedgerSpace.md),
                        ) {
                            OutlinedButton(
                                onClick = { showNewAccountDialog = true },
                                shape = LedgerShapes.button,
                                border = BorderStroke(LedgerStroke.border, colors.ink),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.card,
                                    contentColor = colors.cobalt,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = LedgerSpace.touchTarget)
                                    .testTag("settings_add_account_btn"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(LedgerSpace.sm))
                                Text(V3Strings.walletAdd(language), style = LedgerType.rowTitle)
                            }
                        }
                    }
                }

                // 5. Bahasa dan mata uang
                item {
                    SectionCard(title = V3Strings.settingsLanguageCurrencySection(language)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            Text(V3Strings.settingsLanguageLabel(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                            val normalizedMode = AppLanguage.normalizeMode(languageMode)
                            val options = listOf(
                                Triple(AppLanguage.MODE_SYSTEM, V3Strings.settingsLanguageSystemShort(language), "language_toggle_system"),
                                Triple(AppLanguage.MODE_ID, "Indonesia", "language_toggle_indonesia"),
                                Triple(AppLanguage.MODE_EN, "English", "language_toggle_english"),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .clip(LedgerShapes.chip)
                                    .background(colors.card)
                                    .border(LedgerStroke.border, colors.ink, LedgerShapes.chip)
                                    .selectableGroup(),
                            ) {
                                options.forEachIndexed { index, (mode, label, tag) ->
                                    val selected = normalizedMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .heightIn(min = LedgerSpace.touchTarget)
                                            .background(if (selected) colors.cobaltSoft else Color.Transparent)
                                            .selectable(
                                                selected = selected,
                                                role = Role.RadioButton,
                                                onClick = { onSelectLanguage(mode) },
                                            )
                                            .padding(horizontal = LedgerSpace.xs, vertical = LedgerSpace.sm)
                                            .testTag(tag),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = LedgerType.rowMeta,
                                            color = colors.ink,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (index < options.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .width(LedgerStroke.border)
                                                .fillMaxHeight()
                                                .background(colors.ink),
                                        )
                                    }
                                }
                            }
                            if (normalizedMode == AppLanguage.MODE_SYSTEM) {
                                Text(
                                    text = V3Strings.settingsLanguageFollowingNote(language, language),
                                    style = LedgerType.rowMeta,
                                    color = colors.inkMuted,
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.rule)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            Text(V3Strings.settingsCurrencyLabel(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                            ) {
                                LedgerOptionChip(
                                    label = "IDR (Rp)",
                                    selected = selectedCurrency == "IDR",
                                    onClick = { onSelectCurrency("IDR") },
                                    modifier = Modifier.testTag("currency_toggle_idr"),
                                )
                                LedgerOptionChip(
                                    label = "USD ($)",
                                    selected = selectedCurrency == "USD",
                                    onClick = { onSelectCurrency("USD") },
                                    modifier = Modifier.testTag("currency_toggle_usd"),
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.rule)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            LeaderLine(
                                title = {
                                    Text("${V3Strings.settingsUsdRateLabel(language)} (1 USD)", style = LedgerType.rowTitle, color = colors.ink)
                                },
                                amount = {
                                    AmountText(usdToIdrRate, AmountKind.BALANCE, idrFormat)
                                },
                            )
                            LedgerSecondaryButton(
                                text = V3Strings.settingsChangeRate(language),
                                onClick = { showRateDialog = true },
                                modifier = Modifier.testTag("settings_edit_rate_btn"),
                            )
                        }
                    }
                }

                // 6. Cadangan
                item {
                    SectionCard(title = V3Strings.settingsBackupSection(language)) {
                        SettingRow(
                            title = V3Strings.settingsBackupJsonTitle(language),
                            subtitle = V3Strings.settingsBackupJsonSubtitle(language),
                            showRule = true,
                            onClick = onBackupJson,
                            testTag = "settings_backup_json_row",
                            trailing = { Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted) },
                        )
                        SettingRow(
                            title = V3Strings.settingsRestoreJsonTitle(language),
                            subtitle = V3Strings.settingsRestoreJsonSubtitle(language),
                            showRule = true,
                            onClick = onPickRestoreJson,
                            testTag = "settings_restore_json_row",
                            trailing = { Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted) },
                        )
                        SettingRow(
                            title = V3Strings.settingsExportCsvTitle(language),
                            subtitle = V3Strings.settingsExportCsvSubtitle(language),
                            showRule = true,
                            onClick = onExportCsv,
                            testTag = "export_excel_button",
                            trailing = { Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted) },
                        )
                        SettingRow(
                            title = V3Strings.settingsExportPdfTitle(language),
                            subtitle = V3Strings.settingsExportPdfSubtitle(language),
                            showRule = false,
                            onClick = onExportPdf,
                            testTag = "export_pdf_button",
                            trailing = { Icon(LedgerIcons.ChevronRight, contentDescription = null, tint = colors.inkMuted) },
                        )
                    }
                }

                // 7. Tampilan
                item {
                    SectionCard(title = V3Strings.settingsAppearanceSection(language)) {
                        SettingRow(
                            title = V3Strings.settingsDarkThemeTitle(language),
                            subtitle = V3Strings.settingsDarkThemeSubtitle(language),
                            showRule = supportsDynamicColor,
                            trailing = {
                                Switch(
                                    checked = themeDark,
                                    onCheckedChange = onToggleDarkTheme,
                                    colors = settingsSwitchColors(),
                                    modifier = Modifier.testTag("dark_mode_switch"),
                                )
                            },
                        )
                        if (supportsDynamicColor) {
                            SettingRow(
                                title = V3Strings.settingsDynamicColorTitle(language),
                                subtitle = V3Strings.settingsDynamicColorSubtitle(language),
                                showRule = false,
                                trailing = {
                                    Switch(
                                        checked = dynamicColorEnabled,
                                        onCheckedChange = onToggleDynamicColor,
                                        colors = settingsSwitchColors(),
                                        modifier = Modifier.testTag("dynamic_color_switch"),
                                    )
                                },
                            )
                        }
                    }
                }

                // 8. Tentang
                item {
                    SectionCard(title = V3Strings.settingsAboutSection(language)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(LedgerSpace.lg),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                        ) {
                            LeaderLine(
                                title = { Text("Uangku", style = LedgerType.rowTitle, color = colors.ink) },
                                amount = {
                                    Text(
                                        "${V3Strings.settingsVersionLabel(language)} $appVersion",
                                        style = LedgerType.rowMeta,
                                        color = colors.inkMuted,
                                    )
                                },
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.rule)
                            Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                                Text(V3Strings.settingsStorageNoteTitle(language), style = LedgerType.rowTitle, color = colors.ink)
                                Text(V3Strings.settingsStorageNoteBody(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNameDialog) {
        NameEditDialog(
            language = language,
            initialName = userName,
            onDismiss = { showNameDialog = false },
            onSave = { updated ->
                onSaveUserName(updated)
                showNameDialog = false
            },
        )
    }

    if (showPinDialog) {
        PinSetupDialog(
            language = language,
            onDismiss = { showPinDialog = false },
            onSave = { pin ->
                onSetPin(pin)
                showPinDialog = false
            },
        )
    }

    if (showRateDialog) {
        UsdRateDialog(
            language = language,
            initialRate = usdToIdrRate,
            onDismiss = { showRateDialog = false },
            onSave = { rate ->
                onSaveUsdRate(rate)
                showRateDialog = false
            },
        )
    }

    if (showMonitoredApps) {
        MonitoredAppsSheet(
            language = language,
            apps = officialApps,
            mutedPackages = mutedPackages,
            onToggleApp = onToggleMonitoredApp,
            onDismiss = { showMonitoredApps = false },
        )
    }

    if (showDismissedSheet) {
        DismissedNotificationsSheet(
            language = language,
            events = dismissedEvents,
            packageLabels = packageLabels,
            now = now,
            onRestore = onRestoreDismissedEvent,
            onDismiss = { showDismissedSheet = false },
        )
    }

    if (showNewAccountDialog) {
        AccountManageDialog(
            language = language,
            existing = null,
            onDismiss = { showNewAccountDialog = false },
            onSaveNew = { name, type, opening ->
                onAddAccount(name, type, opening)
                showNewAccountDialog = false
            },
            onUpdate = {},
            onSetArchived = { _, _ -> },
        )
    }

    editingAccount?.let { target ->
        AccountManageDialog(
            language = language,
            existing = target,
            onDismiss = { editingAccount = null },
            onSaveNew = { _, _, _ -> },
            onUpdate = { updated ->
                onUpdateAccount(updated)
                editingAccount = null
            },
            onSetArchived = { account, archived ->
                onSetAccountArchived(account, archived)
                editingAccount = null
            },
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = Ledger.colors
    LedgerCard(
        elevated = false,
        headerColor = colors.cobaltSoft,
        headerContentColor = colors.ink,
        header = {
            Text(
                text = title,
                style = LedgerType.groupHeader,
                color = colors.ink,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        },
        bodyPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg),
    ) {
        Column(Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String?,
    showRule: Boolean,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    subtitleColor: Color? = null,
    testTag: String? = null,
) {
    val colors = Ledger.colors
    val rowModifier = Modifier
        .fillMaxWidth()
        .alpha(if (enabled) 1f else 0.55f)
        .let { if (onClick != null) it.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else it }
        .let { if (testTag != null) it.testTag(testTag) else it }
        .heightIn(min = LedgerSpace.rowMinHeight)
        .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md)

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.hairline),
            ) {
                Text(title, style = LedgerType.rowTitle, color = colors.ink)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = LedgerType.rowMeta, color = subtitleColor ?: colors.inkMuted)
                }
            }
            Spacer(Modifier.width(LedgerSpace.md))
            trailing()
        }
        if (showRule) HorizontalDivider(thickness = 1.dp, color = colors.rule)
    }
}

@Composable
private fun LedgerOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = LedgerType.rowTitle) },
        shape = LedgerShapes.chip,
        colors = settingsChipColors(),
        border = settingsChipBorder(selected),
        modifier = modifier.heightIn(min = LedgerSpace.touchTarget),
    )
}
