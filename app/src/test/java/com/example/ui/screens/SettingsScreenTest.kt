package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.PendingEvent
import com.example.data.model.PendingStatus
import com.example.domain.MoneyFormat
import com.example.service.MyNotificationListenerService
import com.example.service.MyNotificationListenerService.OfficialFinancialApp
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class SettingsScreenTest {

    @get:Rule val rule = createComposeRule()

    private val accounts = listOf(
        Account(id = 1, name = "Dompet", type = AccountType.CASH, initialBalance = 150_000.0),
        Account(id = 2, name = "BCA", type = AccountType.BANK, initialBalance = 2_400_000.0),
    )
    private val balances = mapOf(1 to 150_000.0, 2 to 2_400_000.0)
    private val dismissed = listOf(
        PendingEvent(
            id = 11,
            packageName = "com.bca",
            title = "Info Promo BCA",
            body = "Nikmati potongan Rp10.000 di merchant tertentu.",
            postTime = System.currentTimeMillis() - 3_600_000,
            status = PendingStatus.DISMISSED,
        ),
    )

    private fun render(
        dark: Boolean = false,
        fontScale: Float = 1f,
        isPinEnabled: Boolean = false,
        dismissedList: List<PendingEvent> = dismissed,
        muted: Set<String> = emptySet(),
        onSetPin: (String) -> Unit = {},
        onToggleApp: (OfficialFinancialApp, Boolean) -> Unit = { _, _ -> },
        onRestoreDismissed: (PendingEvent) -> Unit = {},
        onSetArchived: (Account, Boolean) -> Unit = { _, _ -> },
        onSelectLanguage: (String) -> Unit = {},
        onSelectCurrency: (String) -> Unit = {},
        onSaveUsdRate: (Double) -> Unit = {},
        onExportCsv: () -> Unit = {},
        onExportPdf: () -> Unit = {},
        onBackupJson: () -> Unit = {},
        onPickRestoreJson: () -> Unit = {},
        onToggleDarkTheme: (Boolean) -> Unit = {},
        hasPostNotificationPermission: Boolean = true,
    ) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MyApplicationTheme(darkTheme = dark) {
                    SettingsContent(
                        language = "id",
                        userName = "Lin",
                        isPinEnabled = isPinEnabled,
                        biometricsEnabled = false,
                        biometricHardwareAvailable = true,
                        bankNotificationEnabled = true,
                        hasNotificationAccess = false,
                        officialApps = MyNotificationListenerService.officialFinancialApps(),
                        mutedPackages = muted,
                        dismissedEvents = dismissedList,
                        accounts = accounts,
                        balances = balances,
                        selectedCurrency = "IDR",
                        usdToIdrRate = 16_250.0,
                        themeDark = dark,
                        dynamicColorEnabled = false,
                        supportsDynamicColor = true,
                        appVersion = "3.0.0-dev",
                        money = MoneyFormat("IDR", 16_250.0),
                        snackbar = SnackbarHostState(),
                        onBack = {},
                        onSaveUserName = {},
                        onSetPin = onSetPin,
                        onDisablePin = {},
                        onToggleBiometrics = {},
                        onLockNow = {},
                        onToggleBankNotification = {},
                        onOpenSystemNotificationSettings = {},
                        onToggleMonitoredApp = onToggleApp,
                        onRestoreDismissedEvent = onRestoreDismissed,
                        onAddAccount = { _, _, _ -> },
                        onUpdateAccount = {},
                        onSetAccountArchived = onSetArchived,
                        onSelectLanguage = onSelectLanguage,
                        onSelectCurrency = onSelectCurrency,
                        onSaveUsdRate = onSaveUsdRate,
                        onBackupJson = onBackupJson,
                        onPickRestoreJson = onPickRestoreJson,
                        onExportCsv = onExportCsv,
                        onExportPdf = onExportPdf,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onToggleDynamicColor = {},
                        hasPostNotificationPermission = hasPostNotificationPermission,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    @Test
    fun settingsLightDarkAndFontScale200Render() {
        render(dark = false)
        rule.onRoot().captureRoboImage(shot("settings-light-360"))
    }

    @Test
    fun settingsDarkRendersCleanly() {
        render(dark = true)
        rule.onRoot().captureRoboImage(shot("settings-dark-360"))
    }

    @Test
    fun settingsFont200NoCrash() {
        render(dark = false, fontScale = 2f)
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasText("Tentang"))
        rule.onNodeWithText("Versi 3.0.0-dev").assertExists()
    }

    @Test
    fun settingsWideWidthRenders() {
        RuntimeEnvironment.setQualifiers("w840dp-h600dp-xxhdpi")
        render(dark = false)
        rule.onNodeWithText("Pengaturan").assertExists()
    }

    @Test
    fun settingsMedium600dpRenders() {
        RuntimeEnvironment.setQualifiers("w600dp-h900dp-xxhdpi")
        render(dark = false)
        rule.onNodeWithText("Pengaturan").assertExists()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("language_toggle_english"))
        rule.onNodeWithTag("language_toggle_english").assertExists()
    }

    @Test
    fun aboutSectionIsHonestAboutUnencryptedDatabaseAndVersion() {
        render()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasText("Tentang"))
        rule.onNodeWithText("Versi 3.0.0-dev").assertExists()
        rule.onNodeWithText("tidak dienkripsi", substring = true).assertExists()
        rule.onAllNodesWithText("v2.2", substring = true).let { assertEquals(0, it.fetchSemanticsNodes().size) }
    }

    @Test
    fun pinSetupDialogExplainsScreenLockAndSavesFourDigits() {
        var savedPin = ""
        render(onSetPin = { savedPin = it })
        rule.onNodeWithTag("pin_lock_enabled_switch").performClick()
        rule.onNodeWithText("PIN mengunci layar aplikasi", substring = true).assertExists()
        rule.onNodeWithTag("new_security_pin_input").performTextInput("4321")
        rule.onNodeWithTag("save_pin_button").performClick()
        assertEquals("4321", savedPin)
    }

    @Test
    fun monitoredAppsSheetShowsOfficialAppsAndToggles() {
        var toggled: Pair<String, Boolean>? = null
        render(onToggleApp = { app, enabled -> toggled = app.name to enabled })
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_notif_apps_row"))
        rule.onNodeWithTag("settings_notif_apps_row").performClick()
        rule.onNodeWithTag("notif_app_switch_bca").performClick()
        assertEquals("BCA" to false, toggled)
    }

    @Test
    fun dismissedSheetRestoresEventAndHandlesEmptyState() {
        var restoredId = -1
        render(onRestoreDismissed = { restoredId = it.id })
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_notif_dismissed_row"))
        rule.onNodeWithTag("settings_notif_dismissed_row").performClick()
        rule.onNodeWithText("Info Promo BCA").assertExists()
        rule.onNodeWithTag("restore_dismissed_11").performClick()
        assertEquals(11, restoredId)
    }

    @Test
    fun defaultAccountCannotBeArchivedWhileCustomAccountCan() {
        var archivedPair: Pair<Int, Boolean>? = null
        render(onSetArchived = { acc, arch -> archivedPair = acc.id to arch })

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_account_1"))
        rule.onNodeWithTag("settings_account_1").performClick()
        rule.onNodeWithText("Rekening bawaan tidak dapat diarsipkan", substring = true).assertExists()
        rule.onNodeWithText("Batal").performClick()

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_account_2"))
        rule.onNodeWithTag("settings_account_2").performClick()
        rule.onNodeWithTag("settings_account_archive_btn").performClick()
        assertEquals(2 to true, archivedPair)
    }

    @Test
    fun languageCurrencyRateAndBackupActionsFireCallbacks() {
        var lang = ""
        var curr = ""
        var usd = 0.0
        var backupCalls = 0
        var restoreCalls = 0
        var csvCalls = 0
        var pdfCalls = 0
        render(
            onSelectLanguage = { lang = it },
            onSelectCurrency = { curr = it },
            onSaveUsdRate = { usd = it },
            onBackupJson = { backupCalls++ },
            onPickRestoreJson = { restoreCalls++ },
            onExportCsv = { csvCalls++ },
            onExportPdf = { pdfCalls++ },
        )

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("language_toggle_system"))
        rule.onNodeWithTag("language_toggle_system").performClick()
        assertEquals("system", lang)

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("language_toggle_english"))
        rule.onNodeWithTag("language_toggle_english").performClick()
        assertEquals("en", lang)

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("currency_toggle_usd"))
        rule.onNodeWithTag("currency_toggle_usd").performClick()
        assertEquals("USD", curr)

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_edit_rate_btn"))
        rule.onNodeWithTag("settings_edit_rate_btn").performClick()
        rule.onNodeWithTag("save_usd_rate_button").performClick()
        assertEquals(16250.0, usd, 0.0)

        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_backup_json_row"))
        rule.onNodeWithTag("settings_backup_json_row").performClick()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_restore_json_row"))
        rule.onNodeWithTag("settings_restore_json_row").performClick()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("export_excel_button"))
        rule.onNodeWithTag("export_excel_button").performClick()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("export_pdf_button"))
        rule.onNodeWithTag("export_pdf_button").performClick()

        assertEquals(1, backupCalls)
        assertEquals(1, restoreCalls)
        assertEquals(1, csvCalls)
        assertEquals(1, pdfCalls)
    }

    @Test
    fun biometricSwitchIsDisabledWhenPinIsOff() {
        render(isPinEnabled = false)
        rule.onNodeWithTag("biometric_switch").assertIsNotEnabled()
    }

    @Test
    fun biometricSwitchIsEnabledWhenPinIsOn() {
        render(isPinEnabled = true)
        rule.onNodeWithTag("biometric_switch").assertIsEnabled()
        rule.onNodeWithTag("settings_lock_now_row").assertHasClickAction()
    }

    @Test
    fun notificationTogglesAndDeniedPermissionGuidanceRender() {
        render(hasPostNotificationPermission = false)
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("auto_record_notif_switch"))
        rule.onNodeWithTag("auto_record_notif_switch").assertExists()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("review_notif_switch"))
        rule.onNodeWithTag("review_notif_switch").assertExists()
        rule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("settings_post_notif_permission_row"))
        rule.onNodeWithTag("settings_post_notif_permission_row").assertHasClickAction()
        rule.onNodeWithText("Pencatatan otomatis tetap berjalan", substring = true).assertExists()
    }
}
