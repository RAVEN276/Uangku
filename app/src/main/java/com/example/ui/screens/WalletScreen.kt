package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.ui.FinanceViewModel
import com.example.ui.WalletLoad
import com.example.ui.WalletViewModel
import com.example.ui.components.RupiahVisualTransformation
import com.example.ui.design.AmountText
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerRow
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerType
import com.example.ui.util.V3Strings

/**
 * Dompet: daftar rekening dan saldonya. Keputusan yang dibantu layar ini:
 * "uang saya ada di mana, dan apakah ada saldo yang tidak masuk akal?"
 * Data nyata dari database; tidak ada angka contoh.
 */
@Composable
fun WalletScreen(
    viewModel: FinanceViewModel,
    walletViewModel: WalletViewModel = viewModel(),
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by viewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val loadState by walletViewModel.state.collectAsStateWithLifecycle()
    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val ready = loadState as? WalletLoad.Ready

    WalletContent(
        language = language,
        accounts = ready?.accounts.orEmpty(),
        balances = ready?.balances.orEmpty(),
        total = ready?.total ?: 0.0,
        money = money,
        onAddAccount = { name, type, opening -> viewModel.addAccount(name, type, null, opening) },
        isLoading = loadState is WalletLoad.Loading,
        errorCause = (loadState as? WalletLoad.Failed)?.cause,
        onRetry = walletViewModel::retryLoad,
    )
}

@Composable
fun WalletContent(
    language: String,
    accounts: List<Account>,
    balances: Map<Int, Double>,
    total: Double,
    money: MoneyFormat,
    onAddAccount: (name: String, type: String, openingBalance: Double) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorCause: String? = null,
    onRetry: () -> Unit = {},
) {
    val colors = Ledger.colors
    var showAdd by remember { mutableStateOf(false) }
    val visible = accounts.filter { !it.isArchived }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = LedgerSpace.contentMaxWidth)
                .statusBarsPadding()
                .testTag("wallet_lazy_list"),
            contentPadding = PaddingValues(bottom = LedgerSpace.xl),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            item {
                Text(
                    text = V3Strings.walletTitle(language),
                    style = LedgerType.screenTitle,
                    color = colors.ink,
                    modifier = Modifier
                        .padding(horizontal = LedgerSpace.lg)
                        .padding(top = LedgerSpace.lg)
                        .semantics { heading() },
                )
            }
            if (isLoading) {
                item {
                    LedgerStatusCard(
                        title = V3Strings.walletLoading(language),
                        cardTag = "wallet_loading_state",
                    )
                }
                return@LazyColumn
            }
            if (errorCause != null) {
                item {
                    LedgerStatusCard(
                        title = V3Strings.walletFailed(language),
                        body = V3Strings.bookFailedBody(language, errorCause),
                        actionLabel = V3Strings.retry(language),
                        onAction = onRetry,
                        cardTag = "wallet_error_state",
                        actionTag = "wallet_retry_btn",
                    )
                }
                return@LazyColumn
            }
            item {
                Surface(
                    shape = LedgerShapes.card,
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.rule),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.lg),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(LedgerSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                            Text(V3Strings.walletTotal(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                            AmountText(
                                amount = total,
                                kind = AmountKind.BALANCE,
                                money = money,
                                style = LedgerType.amountHero,
                            )
                            Text(
                                V3Strings.walletTotalNote(language),
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                            )
                        }
                        Button(
                            onClick = { showAdd = true },
                            shape = LedgerShapes.button,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = LedgerSpace.touchTarget),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(LedgerSpace.sm))
                            Text(V3Strings.walletAdd(language), style = LedgerType.rowTitle)
                        }
                    }
                }
            }
            if (visible.isEmpty()) {
                item {
                    Surface(
                        shape = LedgerShapes.card,
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.rule),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
                        Column(
                            modifier = Modifier.padding(LedgerSpace.lg),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                        ) {
                            Text(V3Strings.walletEmptyTitle(language), style = LedgerType.rowTitle, color = colors.ink)
                            Text(V3Strings.walletEmptyBody(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = LedgerShapes.card,
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.rule),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            visible.forEachIndexed { index, account ->
                                val balance = balances[account.id] ?: account.initialBalance
                                val typeLabel = V3Strings.accountTypeLabel(language, account.type)
                                val subtitleParts = buildList {
                                    add(typeLabel)
                                    if (!account.isConfirmed) add(V3Strings.walletUnconfirmedLabel(language))
                                    if (balance < 0) add(V3Strings.negativeBalanceNote(language))
                                }
                                LedgerRow(
                                    title = account.name,
                                    amount = balance,
                                    kind = AmountKind.BALANCE,
                                    money = money,
                                    subtitle = subtitleParts.joinToString(". "),
                                    spokenKind = V3Strings.spokenBalance(language),
                                    showRule = index < visible.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddAccountDialog(
            language = language,
            onDismiss = { showAdd = false },
            onSave = { name, type, opening ->
                onAddAccount(name, type, opening)
                showAdd = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAccountDialog(
    language: String,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, openingBalance: Double) -> Unit,
) {
    val colors = Ledger.colors
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.BANK) }
    var opening by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        shape = LedgerShapes.card,
        title = { Text(V3Strings.addAccountTitle(language), style = LedgerType.rowTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.md)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); nameError = false },
                    label = { Text(V3Strings.fieldName(language)) },
                    placeholder = { Text(V3Strings.fieldNameHint(language)) },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(V3Strings.nameRequired(language)) }
                    } else null,
                    shape = LedgerShapes.field,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(V3Strings.fieldType(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    listOf(AccountType.CASH, AccountType.BANK, AccountType.EWALLET).forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = { type = option },
                            label = { Text(V3Strings.accountTypeLabel(language, option)) },
                            shape = LedgerShapes.chip,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.greenContainer,
                                selectedLabelColor = colors.onGreenContainer,
                            ),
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
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        onSave(name.trim(), type, opening.toDoubleOrNull() ?: 0.0)
                    }
                },
                shape = LedgerShapes.button,
                colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
            ) { Text(V3Strings.save(language)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = LedgerSpace.touchTarget)) {
                Text(V3Strings.cancel(language), color = colors.inkMuted)
            }
        },
    )
}
