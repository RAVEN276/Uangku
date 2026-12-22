package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.core.os.ConfigurationCompat
import java.util.Locale
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FinanceViewModel
import androidx.activity.compose.BackHandler
import com.example.ui.design.LedgerDestination
import com.example.ui.design.LedgerScaffold
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.BookScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : FragmentActivity() {
    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRoute = extractRoute(intent)
        setContent {
            val viewModel: FinanceViewModel = viewModel()
            val systemDark = isSystemInDarkTheme()
            val systemLocale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
                ?: Locale.getDefault()

            // Update system default theme and language to stay synchronized with device settings
            LaunchedEffect(systemDark, systemLocale) {
                viewModel.updateSystemThemeDefault(systemDark)
                viewModel.updateSystemLanguageDefault(systemLocale)
            }

            LaunchedEffect(Unit) {
                com.example.service.PlanReminderNotifier.checkAndNotifyAll(this@MainActivity)
            }

            val themeDarkOverride by viewModel.themeDark.collectAsStateWithLifecycle()
            val dynamicColorEnabled by viewModel.dynamicColor.collectAsStateWithLifecycle()
            val useDarkTheme = themeDarkOverride

            MyApplicationTheme(darkTheme = useDarkTheme, dynamicColor = dynamicColorEnabled) {
                val isOnboarded by viewModel.isOnboarded.collectAsStateWithLifecycle()
                val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()

                if (!isOnboarded) {
                    OnboardingScreen(viewModel = viewModel)
                } else if (isLocked) {
                    AuthScreen(
                        viewModel = viewModel,
                        onTriggerBiometric = {
                            showBiometricPrompt(
                                onSuccess = {
                                    viewModel.unlockWithBiometrics()
                                    Toast.makeText(this@MainActivity, "Autentikasi sidik jari berhasil!", Toast.LENGTH_SHORT).show()
                                },
                                onError = { errorMsg ->
                                    Toast.makeText(this@MainActivity, errorMsg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    )
                } else {
                    MainScreenContent(
                        viewModel = viewModel,
                        initialDestination = pendingRoute,
                        onDestinationConsumed = { pendingRoute = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractRoute(intent)?.let { pendingRoute = it }
    }

    private fun extractRoute(intent: Intent?): String? =
        intent?.getStringExtra("EXTRA_NAVIGATE_TO") ?: intent?.getStringExtra("NAVIGATE_TO")

    private fun showBiometricPrompt(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Sidik jari tidak cocok / tidak dikenali.")
                }
            })
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Autentikasi Biometrik Uangku")
            .setSubtitle("Gunakan sensor sidik jari perangkat untuk masuk secara aman.")
            .setNegativeButtonText("Gunakan PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Biometrik tidak didukung.")
        }
    }
}

@Composable
fun MainScreenContent(
    viewModel: FinanceViewModel,
    initialDestination: String? = null,
    onDestinationConsumed: () -> Unit = {},
) {
    var active by remember { mutableStateOf(LedgerDestination.fromRoute(initialDestination)) }
    LaunchedEffect(initialDestination) {
        if (!initialDestination.isNullOrBlank()) {
            active = LedgerDestination.fromRoute(initialDestination)
            onDestinationConsumed()
        }
    }
    var reportReturnTo by remember { mutableStateOf(LedgerDestination.HOME) }
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    // Kembali dari Laporan ke layar asal (Beranda atau Buku), dan dari tujuan lain ke Beranda.
    BackHandler(enabled = active != LedgerDestination.HOME) {
        active = if (active == LedgerDestination.REPORT) reportReturnTo else LedgerDestination.HOME
    }

    LedgerScaffold(
        current = active,
        onSelect = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            active = it
        },
        language = appLanguage,
    ) { destination ->
        when (destination) {
            LedgerDestination.HOME -> HomeScreen(
                viewModel = viewModel,
                onOpenSettings = { active = LedgerDestination.SETTINGS },
                onOpenBook = { active = LedgerDestination.BOOK },
                onOpenReports = {
                    reportReturnTo = LedgerDestination.HOME
                    active = LedgerDestination.REPORT
                },
                onOpenPlan = { active = LedgerDestination.PLAN },
                onOpenReview = { active = LedgerDestination.REVIEW },
            )
            LedgerDestination.BOOK -> BookScreen(
                financeViewModel = viewModel,
                onOpenReports = {
                    reportReturnTo = LedgerDestination.BOOK
                    active = LedgerDestination.REPORT
                },
            )
            LedgerDestination.PLAN -> BudgetScreen(viewModel = viewModel)
            LedgerDestination.WALLET -> WalletScreen(viewModel = viewModel)
            LedgerDestination.SETTINGS -> SettingsScreen(
                viewModel = viewModel,
                onBack = { active = LedgerDestination.HOME },
            )
            LedgerDestination.REPORT -> ReportScreen(
                financeViewModel = viewModel,
                onBack = { active = reportReturnTo },
            )
            LedgerDestination.REVIEW -> ReviewScreen(
                financeViewModel = viewModel,
                onBack = { active = LedgerDestination.HOME },
            )
        }
    }
}
