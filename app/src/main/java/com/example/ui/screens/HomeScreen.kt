package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Account
import com.example.domain.AmountKind
import com.example.domain.LedgerEntries
import com.example.domain.LedgerEntry
import com.example.domain.MoneyFormat
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.ui.FinanceViewModel
import com.example.ui.design.AmountText
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerRow
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerType
import com.example.ui.design.RecordSheet
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings

private const val RECENT_LIMIT = 3

/**
 * Beranda. Satu keputusan di layar ini: "berapa uang saya sekarang, dan apa yang baru masuk atau keluar?"
 * Angka total adalah titik fokus; sisanya mengikuti. Semua nilai berasal dari database.
 */
@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    onOpenSettings: () -> Unit,
    onOpenBook: () -> Unit,
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val accounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val balances by viewModel.accountBalances.collectAsStateWithLifecycle()
    val total by viewModel.totalBalance.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val transfers by viewModel.allTransfers.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by viewModel.usdToIdrRate.collectAsStateWithLifecycle()

    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val entries = remember(transactions, transfers, accounts) { LedgerEntries.build(transactions, transfers, accounts) }
    var showRecord by remember { mutableStateOf(false) }

    HomeContent(
        language = language,
        userName = userName,
        accounts = accounts,
        balances = balances,
        total = total,
        entries = entries,
        money = money,
        now = System.currentTimeMillis(),
        onRecord = { showRecord = true },
        onOpenSettings = onOpenSettings,
        onOpenBook = onOpenBook,
    )

    if (showRecord) {
        RecordSheet(
            language = language,
            accounts = accounts,
            onDismiss = { showRecord = false },
            onSave = { draft ->
                saveRecord(viewModel, draft)
                showRecord = false
            },
        )
    }
}

private fun saveRecord(viewModel: FinanceViewModel, draft: RecordDraft) {
    when (draft.kind) {
        RecordKind.TRANSFER -> viewModel.addTransfer(
            fromAccountId = draft.fromAccountId,
            toAccountId = draft.toAccountId ?: return,
            amount = draft.amount,
            fee = draft.fee,
            note = draft.title,
        )
        else -> viewModel.addTransaction(
            title = draft.effectiveTitle(),
            amount = draft.amount,
            type = if (draft.kind == RecordKind.INCOME) "INCOME" else "EXPENSE",
            category = draft.category,
            accountId = draft.fromAccountId,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeContent(
    language: String,
    userName: String,
    accounts: List<Account>,
    balances: Map<Int, Double>,
    total: Double,
    entries: List<LedgerEntry>,
    money: MoneyFormat,
    now: Long,
    onRecord: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    val visibleAccounts = accounts.filter { !it.isArchived }
    val (dayStart, dayEnd) = remember(now) { LedgerEntries.dayRange(now) }
    val (incomeToday, expenseToday) = remember(entries, dayStart, dayEnd) {
        LedgerEntries.totals(entries, dayStart, dayEnd)
    }
    val greeting = AppStrings.greeting(language).trimEnd(',')
    val headline = if (userName.isBlank()) greeting else "$greeting, ${userName.trim()}"

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = LedgerSpace.xl),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = LedgerSpace.lg, end = LedgerSpace.xs, top = LedgerSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = headline,
                        style = LedgerType.groupHeader,
                        color = colors.inkMuted,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(LedgerSpace.touchTarget)) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = V3Strings.settingsLabel(language),
                            tint = colors.inkMuted,
                        )
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = LedgerSpace.lg).padding(top = LedgerSpace.lg)) {
                    Text(V3Strings.walletTotal(language), style = LedgerType.groupHeader, color = colors.inkMuted)
                    AmountText(
                        amount = total,
                        kind = AmountKind.BALANCE,
                        money = money,
                        style = LedgerType.amountHero,
                    )
                }
            }
            if (visibleAccounts.size > 1) {
                item {
                    // FlowRow, bukan baris yang bisa digulir: pada huruf 200% nominal membungkus dan tidak terpotong.
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xl),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg)
                            .padding(top = LedgerSpace.md),
                    ) {
                        visibleAccounts.forEach { account ->
                            Column {
                                Text(account.name, style = LedgerType.rowMeta, color = colors.inkMuted, maxLines = 1)
                                AmountText(
                                    amount = balances[account.id] ?: account.initialBalance,
                                    kind = AmountKind.BALANCE,
                                    money = money,
                                )
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = onRecord,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                    modifier = Modifier
                        .padding(horizontal = LedgerSpace.lg)
                        .padding(top = LedgerSpace.xl)
                        .heightIn(min = LedgerSpace.touchTarget),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(LedgerSpace.sm))
                    Text(V3Strings.recordTitle(language), style = LedgerType.rowTitle)
                }
            }
            item {
                Text(
                    V3Strings.homeToday(language),
                    style = LedgerType.groupHeader,
                    color = colors.ink,
                    modifier = Modifier
                        .padding(horizontal = LedgerSpace.lg)
                        .padding(top = LedgerSpace.xxl)
                        .semantics { heading() },
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.lg)
                        .padding(top = LedgerSpace.sm),
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                ) {
                    Column {
                        Text(V3Strings.incomeShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                        AmountText(incomeToday, AmountKind.INCOME, money)
                    }
                    Column {
                        Text(V3Strings.expenseShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                        AmountText(expenseToday, AmountKind.EXPENSE, money)
                    }
                }
            }
            if (entries.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = LedgerSpace.lg).padding(top = LedgerSpace.xl),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    ) {
                        Text(V3Strings.homeEmpty(language), style = LedgerType.rowTitle.copy(fontSize = LedgerType.rowMeta.fontSize), color = colors.ink)
                        TextButton(
                            onClick = onOpenSettings,
                            shape = LedgerShapes.chip,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                        ) {
                            Text(V3Strings.homeOpenSettings(language), color = colors.green, style = LedgerType.rowTitle)
                        }
                    }
                }
            } else {
                item {
                    Text(
                        V3Strings.homeRecent(language),
                        style = LedgerType.groupHeader,
                        color = colors.ink,
                        modifier = Modifier
                            .padding(horizontal = LedgerSpace.lg)
                            .padding(top = LedgerSpace.xl, bottom = LedgerSpace.xs)
                            .semantics { heading() },
                    )
                }
                items(entries.take(RECENT_LIMIT), key = { it.key }) { entry ->
                    EntryRow(entry, language, money, now)
                }
                item {
                    TextButton(
                        onClick = onOpenBook,
                        shape = LedgerShapes.chip,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .padding(horizontal = LedgerSpace.lg)
                            .heightIn(min = LedgerSpace.touchTarget),
                    ) { Text(V3Strings.homeOpenBook(language), color = colors.green, style = LedgerType.rowTitle) }
                }
            }
        }
    }
}

/** Baris Buku untuk satu catatan atau transfer. Dipakai Beranda dan nanti layar Buku. */
@Composable
fun EntryRow(
    entry: LedgerEntry,
    language: String,
    money: MoneyFormat,
    now: Long,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val whenText = LedgerEntries.whenLabel(entry.timestamp, now)
    val isTransfer = entry.kind == AmountKind.TRANSFER
    val title = if (isTransfer) V3Strings.transferTitle(language, entry.accountName, entry.toAccountName ?: "") else entry.title
    val subtitle = buildString {
        if (!isTransfer) append(entry.accountName).append(", ")
        append(whenText)
        if (isTransfer && entry.fee > 0) append(", ").append(V3Strings.feeNote(language, money.magnitude(entry.fee)))
        if (entry.automatic) append(", ").append(V3Strings.automatic(language))
    }
    LedgerRow(
        title = title,
        amount = entry.amount,
        kind = entry.kind,
        money = money,
        subtitle = subtitle,
        spokenKind = V3Strings.spokenKind(language, entry.kind),
        onClick = onClick,
        modifier = modifier,
    )
}
