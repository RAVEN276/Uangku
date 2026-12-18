package com.example.ui

import android.app.Application
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.data.repository.FinanceRepository
import com.example.service.MyNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Preset pilihan rekening pada alur Onboarding v3 (docs/v3-alur.md).
 */
data class OnboardingAccountPreset(
    val key: String,
    val name: String,
    val type: String,
    val providerKey: String?,
    val isCashDefault: Boolean = false,
)

data class OnboardingAccountSelection(
    val key: String,
    val name: String,
    val type: String,
    val providerKey: String?,
    val openingDigits: String = "",
    val isCashDefault: Boolean = false,
) {
    val openingBalance: Double
        get() = openingDigits.toDoubleOrNull()?.takeIf { it >= 0.0 && !it.isNaN() && !it.isInfinite() } ?: 0.0
}

data class OnboardingAccountPlan(
    val toUpdate: List<Account>,
    val toInsert: List<Account>,
)

/**
 * ViewModel khusus Onboarding v3, terpisah dari FinanceViewModel sesuai aturan modularisasi.
 */
class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(AppDatabase.getDatabase(application).financeDao())

    fun canUseStrongBiometric(context: Context): Boolean = runCatching {
        BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

    fun isNotificationAccessGranted(context: Context): Boolean =
        MyNotificationListenerService.isNotificationServiceEnabled(context)

    fun saveAccountsAndFinish(
        selections: List<OnboardingAccountSelection>,
        onFinished: () -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getAccounts()
            val plan = buildAccountPlan(existing = existing, selections = selections)
            plan.toUpdate.forEach { repository.updateAccount(it) }
            plan.toInsert.forEach { repository.insertAccount(it) }
            withContext(Dispatchers.Main) {
                onFinished()
            }
        }
    }

    companion object {
        val DEFAULT_PRESETS: List<OnboardingAccountPreset> = listOf(
            OnboardingAccountPreset("tunai", "Tunai", AccountType.CASH, null, isCashDefault = true),
            OnboardingAccountPreset("bca", "BCA", AccountType.BANK, "bca"),
            OnboardingAccountPreset("mandiri", "Mandiri", AccountType.BANK, "mandiri"),
            OnboardingAccountPreset("bni", "BNI", AccountType.BANK, "bni"),
            OnboardingAccountPreset("bri", "BRI", AccountType.BANK, "bri"),
            OnboardingAccountPreset("shopeepay", "ShopeePay", AccountType.EWALLET, "shopeepay"),
            OnboardingAccountPreset("gopay", "GoPay", AccountType.EWALLET, "gopay"),
            OnboardingAccountPreset("ovo", "OVO", AccountType.EWALLET, "ovo"),
            OnboardingAccountPreset("dana", "DANA", AccountType.EWALLET, "dana"),
        )

        /**
         * Menghitung rekening yang perlu diperbarui vs ditambahkan saat onboarding selesai.
         * Mencegah duplikasi rekening Tunai/Dompet atau nama/provider yang sudah ada.
         */
        fun buildAccountPlan(
            existing: List<Account>,
            selections: List<OnboardingAccountSelection>,
        ): OnboardingAccountPlan {
            val updates = mutableListOf<Account>()
            val inserts = mutableListOf<Account>()
            val seenNames = existing.map { it.name.trim().lowercase() }.toMutableSet()
            val seenProviders = existing.mapNotNull { it.providerKey?.trim()?.lowercase() }.toMutableSet()
            val defaultAccount = existing.firstOrNull { it.id == DEFAULT_ACCOUNT_ID }

            for (sel in selections) {
                val cleanName = sel.name.trim()
                if (cleanName.isEmpty()) continue
                val cleanProvider = sel.providerKey?.trim()?.lowercase()
                val opening = sel.openingBalance

                if (sel.isCashDefault && defaultAccount != null) {
                    if (defaultAccount.initialBalance != opening || defaultAccount.name != cleanName) {
                        updates += defaultAccount.copy(
                            name = cleanName,
                            initialBalance = opening,
                        )
                    }
                    seenNames += cleanName.lowercase()
                    continue
                }

                val nameExists = cleanName.lowercase() in seenNames
                val providerExists = cleanProvider != null && cleanProvider in seenProviders
                if (!nameExists && !providerExists) {
                    inserts += Account(
                        name = cleanName,
                        type = sel.type,
                        providerKey = cleanProvider,
                        initialBalance = opening,
                    )
                    seenNames += cleanName.lowercase()
                    if (cleanProvider != null) seenProviders += cleanProvider
                }
            }

            return OnboardingAccountPlan(toUpdate = updates, toInsert = inserts)
        }
    }
}
