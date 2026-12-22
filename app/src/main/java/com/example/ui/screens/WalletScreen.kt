package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.DialogProperties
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
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerBoard
import com.example.ui.design.LedgerBoardDivider
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerPrimaryButton
import com.example.ui.design.LedgerRow
import com.example.ui.design.LedgerSecondaryButton
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.util.V3Strings

/**
 * Dompet tema kobalt-kuning-tinta: daftar rekening sebagai satu papan bergaris 2dp,
 * dengan total saldo di pita kepala biru kobalt.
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = LedgerSpace.contentMaxWidth)
                .testTag("wallet_lazy_list"),
            contentPadding = PaddingValues(bottom = LedgerSpace.xl),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            item {
                LedgerHeaderBand(
                    containerColor = colors.headerBg,
                    contentColor = colors.onHeaderBg,
                    contentPadding = PaddingValues(
                        horizontal = LedgerSpace.lg,
                        vertical = LedgerSpace.lg,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                    ) {
                        Text(
                            text = V3Strings.walletTitle(language),
                            style = LedgerType.screenTitle,
                            color = colors.onHeaderBg,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (!isLoading && errorCause == null) {
                            Text(
                                text = V3Strings.walletTotal(language),
                                style = LedgerType.groupHeader,
                                color = colors.onHeaderBg,
                            )
                            Text(
                                text = money.signed(total, AmountKind.BALANCE),
                                style = LedgerType.amountHero,
                                color = colors.onHeaderBg,
                            )
                            if (total < 0.0) {
                                Surface(
                                    shape = LedgerShapes.chip,
                                    color = colors.yellow,
                                    contentColor = colors.onYellow,
                                    border = BorderStroke(LedgerStroke.border, colors.ink),
                                ) {
                                    Text(
                                        text = V3Strings.negativeBalanceNote(language),
                                        style = LedgerType.rowMeta,
                                        color = colors.onYellow,
                                        modifier = Modifier.padding(
                                            horizontal = LedgerSpace.sm,
                                            vertical = LedgerSpace.xs,
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = V3Strings.walletTotalNote(language),
                                style = LedgerType.rowMeta,
                                color = colors.onHeaderBg,
                            )
                        }
                    }
                }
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
                // Satu-satunya elemen berbayangan padat 4dp pada Dompet: tombol Tambah rekening.
                LedgerPrimaryButton(
                    text = V3Strings.walletAdd(language),
                    onClick = { showAdd = true },
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.lg)
                        .testTag("wallet_add_btn"),
                )
            }
            if (visible.isEmpty()) {
                item {
                    LedgerCard(
                        elevated = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
                        Text(
                            text = V3Strings.walletEmptyTitle(language),
                            style = LedgerType.rowTitle,
                            color = colors.ink,
                        )
                        Text(
                            text = V3Strings.walletEmptyBody(language),
                            style = LedgerType.rowMeta,
                            color = colors.inkMuted,
                        )
                    }
                }
            } else {
                item {
                    LedgerBoard(
                        elevated = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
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
                                showRule = false,
                            )
                            if (index < visible.lastIndex) {
                                LedgerBoardDivider(color = colors.ink)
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

@Composable
private fun walletFieldColors() = Ledger.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        focusedBorderColor = colors.cobalt,
        unfocusedBorderColor = colors.ink,
        focusedLabelColor = colors.cobalt,
        unfocusedLabelColor = colors.inkMuted,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        cursorColor = colors.cobalt,
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .padding(horizontal = LedgerSpace.lg),
    ) {
        LedgerCard(
            elevated = false,
            headerColor = colors.headerBg,
            headerContentColor = colors.onHeaderBg,
            header = {
                Text(
                    text = V3Strings.addAccountTitle(language),
                    style = LedgerType.rowTitle,
                    color = colors.onHeaderBg,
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
                    colors = walletFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = V3Strings.fieldType(language),
                    style = LedgerType.groupHeader,
                    color = colors.inkMuted,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    listOf(AccountType.CASH, AccountType.BANK, AccountType.EWALLET).forEach { option ->
                        val isSelected = type == option
                        FilterChip(
                            selected = isSelected,
                            onClick = { type = option },
                            label = { Text(V3Strings.accountTypeLabel(language, option)) },
                            shape = LedgerShapes.chip,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = colors.ink,
                                selectedBorderColor = colors.ink,
                                borderWidth = LedgerStroke.border,
                                selectedBorderWidth = LedgerStroke.border,
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.card,
                                labelColor = colors.ink,
                                selectedContainerColor = colors.cobaltSoft,
                                selectedLabelColor = colors.ink,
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
                    colors = walletFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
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
                        text = V3Strings.save(language),
                        onClick = {
                            if (name.isBlank()) {
                                nameError = true
                            } else {
                                onSave(name.trim(), type, opening.toDoubleOrNull() ?: 0.0)
                            }
                        },
                        elevated = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
