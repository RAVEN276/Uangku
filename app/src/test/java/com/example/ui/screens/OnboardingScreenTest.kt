package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.ui.OnboardingAccountSelection
import com.example.ui.OnboardingViewModel
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun accountPlanUpdatesDefaultTunaiAndInsertsNewWithoutDuplicates() {
        val existing = listOf(
            Account(id = DEFAULT_ACCOUNT_ID, name = "Dompet", type = AccountType.CASH, initialBalance = 0.0),
            Account(id = 2, name = "BCA Lama", type = AccountType.BANK, providerKey = "bca", initialBalance = 100_000.0),
        )
        val selections = listOf(
            OnboardingAccountSelection("tunai", "Tunai", AccountType.CASH, null, openingDigits = "50000", isCashDefault = true),
            OnboardingAccountSelection("bca", "BCA", AccountType.BANK, "bca", openingDigits = "200000"),
            OnboardingAccountSelection("gopay", "GoPay", AccountType.EWALLET, "gopay", openingDigits = ""),
            OnboardingAccountSelection("custom_seabank", "SeaBank", AccountType.BANK, null, openingDigits = "125000"),
        )

        val plan = OnboardingViewModel.buildAccountPlan(existing, selections)

        assertEquals(1, plan.toUpdate.size)
        assertEquals(DEFAULT_ACCOUNT_ID, plan.toUpdate[0].id)
        assertEquals("Tunai", plan.toUpdate[0].name)
        assertEquals(50_000.0, plan.toUpdate[0].initialBalance, 0.01)

        // BCA skipped because providerKey "bca" already exists; GoPay + SeaBank inserted.
        assertEquals(2, plan.toInsert.size)
        assertEquals("GoPay", plan.toInsert[0].name)
        assertEquals("gopay", plan.toInsert[0].providerKey)
        assertEquals(0.0, plan.toInsert[0].initialBalance, 0.01)
        assertEquals("SeaBank", plan.toInsert[1].name)
        assertEquals(125_000.0, plan.toInsert[1].initialBalance, 0.01)
    }

    @Test
    fun step1RequiresNicknameShowsHonestPinNoteAndValidates4DigitPin() {
        var language by mutableStateOf("id")
        rule.setContent {
            MyApplicationTheme {
                OnboardingContent(
                    language = language,
                    currency = "IDR",
                    biometricHardwareAvailable = true,
                    hasNotificationAccess = false,
                    onSelectLanguage = { language = it },
                    onOpenNotificationSettings = {},
                    onCompleteOnboarding = { _, _, _, _, _, _ -> },
                )
            }
        }

        rule.onNodeWithTag("onboarding_step_indicator").assertIsDisplayed()
        rule.onNodeWithText("PIN mengunci layar aplikasi, tidak mengenkripsi data.").assertIsDisplayed()

        // Blank nickname blocks moving to step 2
        rule.onNodeWithTag("onboarding_step1_next").performScrollTo().performClick()
        rule.onNodeWithText("Isi nama panggilan Anda terlebih dahulu.").assertIsDisplayed()

        // Fill nickname + short PIN -> shows 4-digit error
        rule.onNodeWithTag("onboarding_username_input").performScrollTo().performTextInput("Budi")
        rule.onNodeWithTag("onboarding_pin_switch").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_pin_input").performScrollTo().performTextInput("12")
        rule.onNodeWithTag("onboarding_step1_next").performScrollTo().performClick()
        rule.onNodeWithText("PIN harus terdiri dari 4 angka.").assertIsDisplayed()

        // Switch language to EN without losing nickname
        rule.onNodeWithTag("onboarding_lang_en").performClick()
        rule.onNodeWithText("A PIN locks the app screen; it does not encrypt data.").assertIsDisplayed()
    }

    @Test
    fun full3StepFlowCreatesAccountsAndSupportsManualCompletion() {
        var capturedName = ""
        var capturedPinEnabled = false
        var capturedPin = ""
        var capturedBio = false
        var capturedSelections: List<OnboardingAccountSelection> = emptyList()
        var capturedNotifEnabled = true
        var notifSettingsOpened = false

        rule.setContent {
            MyApplicationTheme(darkTheme = true, dynamicColor = true) {
                OnboardingContent(
                    language = "id",
                    currency = "IDR",
                    biometricHardwareAvailable = true,
                    hasNotificationAccess = false,
                    onSelectLanguage = {},
                    onOpenNotificationSettings = { notifSettingsOpened = true },
                    onCompleteOnboarding = { name, pinEnabled, pin, bio, selections, notif ->
                        capturedName = name
                        capturedPinEnabled = pinEnabled
                        capturedPin = pin
                        capturedBio = bio
                        capturedSelections = selections
                        capturedNotifEnabled = notif
                    },
                )
            }
        }

        // Step 1: Name + 4-digit PIN + Biometric
        rule.onNodeWithTag("onboarding_username_input").performScrollTo().performTextInput("Sari")
        rule.onNodeWithTag("onboarding_pin_switch").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_pin_input").performScrollTo().performTextInput("4321")
        rule.onNodeWithTag("onboarding_biometric_switch").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_step1_next").performScrollTo().performClick()

        // Step 2: Pick BCA + add custom account + enter balance
        rule.onNodeWithTag("onboarding_chip_bca").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_balance_bca").performScrollTo().performTextInput("750000")
        rule.onNodeWithTag("onboarding_account_other_chip").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_custom_account_name").performScrollTo().performTextInput("Jago")
        rule.onNodeWithTag("onboarding_custom_account_add").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_step2_next").performScrollTo().performClick()

        // Step 3: Notification settings or manual only
        rule.onNodeWithText("Yang dibaca").assertIsDisplayed()
        rule.onNodeWithText("Yang tidak dibaca").assertIsDisplayed()
        rule.onNodeWithTag("onboarding_open_notif_settings").performScrollTo().performClick()
        assertTrue(notifSettingsOpened)

        // Back button returns to step 2 cleanly
        rule.onNodeWithTag("onboarding_back_button").performClick()
        rule.onNodeWithTag("onboarding_step2_next").performScrollTo().performClick()

        rule.onNodeWithTag("onboarding_manual_only_button").performScrollTo().performClick()

        assertEquals("Sari", capturedName)
        assertTrue(capturedPinEnabled)
        assertEquals("4321", capturedPin)
        assertTrue(capturedBio)
        assertFalse(capturedNotifEnabled)
        assertEquals(listOf("tunai", "bca", "custom_jago"), capturedSelections.map { it.key })
        assertEquals(750_000.0, capturedSelections.first { it.key == "bca" }.openingBalance, 0.01)
    }

    @Test
    fun grantedNotificationAccessShowsEnterAppAndEnablesAutoReading() {
        var capturedNotifEnabled = false
        var capturedAccountsSize = -1

        rule.setContent {
            MyApplicationTheme {
                OnboardingContent(
                    language = "id",
                    currency = "IDR",
                    biometricHardwareAvailable = false,
                    hasNotificationAccess = true,
                    onSelectLanguage = {},
                    onOpenNotificationSettings = {},
                    onCompleteOnboarding = { _, _, _, _, selections, notif ->
                        capturedAccountsSize = selections.size
                        capturedNotifEnabled = notif
                    },
                )
            }
        }

        rule.onNodeWithTag("onboarding_username_input").performScrollTo().performTextInput("Adi")
        rule.onNodeWithTag("onboarding_step1_next").performScrollTo().performClick()

        // Skip accounts via "Isi nanti"
        rule.onNodeWithTag("onboarding_step2_skip").performScrollTo().performClick()

        rule.onNodeWithTag("onboarding_notif_status").assertIsDisplayed()
        rule.onNodeWithText("Aktif").assertIsDisplayed()
        rule.onNodeWithTag("onboarding_finish_notif_button").performScrollTo().performClick()

        assertEquals(0, capturedAccountsSize)
        assertTrue(capturedNotifEnabled)
    }

    @Test
    fun onboardingFont200RendersStepsWithoutCrash() {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2f)) {
                MyApplicationTheme {
                    OnboardingContent(
                        language = "id",
                        currency = "IDR",
                        biometricHardwareAvailable = true,
                        hasNotificationAccess = false,
                        onSelectLanguage = {},
                        onOpenNotificationSettings = {},
                        onCompleteOnboarding = { _, _, _, _, _, _ -> },
                    )
                }
            }
        }
        rule.onNodeWithTag("onboarding_step_indicator").assertIsDisplayed()
        rule.onNodeWithTag("onboarding_username_input").performScrollTo().performTextInput("Budi")
        rule.onNodeWithTag("onboarding_step1_next").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_step2_skip").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_manual_only_button").performScrollTo().assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w600dp-h900dp-xhdpi")
    fun onboardingMedium600dpRenders() {
        rule.setContent {
            MyApplicationTheme {
                OnboardingContent(
                    language = "id",
                    currency = "IDR",
                    biometricHardwareAvailable = true,
                    hasNotificationAccess = false,
                    onSelectLanguage = {},
                    onOpenNotificationSettings = {},
                    onCompleteOnboarding = { _, _, _, _, _, _ -> },
                )
            }
        }
        rule.onNodeWithTag("onboarding_step_indicator").assertIsDisplayed()
        rule.onNodeWithTag("onboarding_step1_next").performScrollTo().assertIsDisplayed()
    }
}
