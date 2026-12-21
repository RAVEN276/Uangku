package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import com.example.ui.design.LedgerIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Account
import com.example.data.model.DEFAULT_ACCOUNT_ID
import com.example.domain.AmountKind
import com.example.domain.BudgetWarning
import com.example.domain.LedgerEntries
import com.example.domain.LedgerEntry
import com.example.domain.MoneyFormat
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.ui.FinanceViewModel
import com.example.ui.HomeLoad
import com.example.ui.HomeViewModel
import com.example.ui.ReviewViewModel
import com.example.ui.components.ReceiptScannerDialog
import com.example.ui.design.AmountText
import com.example.ui.design.LeaderLine
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerRow
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerType
import com.example.ui.design.RecordSheet
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings

private const val RECENT_LIMIT = 3

/**
 * Beranda. Satu keputusan di layar ini: "berapa uang saya sekarang, dan apa yang baru masuk atau keluar?"
 * Angka total adalah titik fokus dalam kartu saldo buku kas; sisanya mengikuti. Semua nilai berasal dari database.
 */
@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    onOpenSettings: () -> Unit,
    onOpenBook: () -> Unit,
    onOpenReports: () -> Unit = {},
    onOpenPlan: () -> Unit = {},
    onOpenReview: () -> Unit = {},
    reviewViewModel: ReviewViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    homeViewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by viewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val reviewCount by reviewViewModel.reviewCount.collectAsStateWithLifecycle()
    val loadState by homeViewModel.state.collectAsStateWithLifecycle()

    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val now = remember { System.currentTimeMillis() }
    val ready = loadState as? HomeLoad.Ready
    val accounts = ready?.accounts.orEmpty()
    val balances = ready?.balances.orEmpty()
    val total = ready?.total ?: 0.0
    val entries = ready?.entries.orEmpty()
    val budgetWarning = ready?.budgetWarning
    var showRecord by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var scanAccountId by remember { mutableStateOf(DEFAULT_ACCOUNT_ID) }

    HomeContent(
        language = language,
        userName = userName,
        accounts = accounts,
        balances = balances,
        total = total,
        entries = entries,
        money = money,
        now = now,
        onRecord = { showRecord = true },
        onOpenSettings = onOpenSettings,
        onOpenBook = onOpenBook,
        budgetWarning = budgetWarning,
        onOpenReports = onOpenReports,
        onOpenPlan = onOpenPlan,
        pendingReviewCount = reviewCount,
        onOpenReview = onOpenReview,
        isLoading = loadState is HomeLoad.Loading,
        errorCause = (loadState as? HomeLoad.Failed)?.cause,
        onRetry = homeViewModel::retryLoad,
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
            onScanReceipt = { chosenAccountId ->
                scanAccountId = chosenAccountId
                showRecord = false
                showScanner = true
            },
        )
    }

    if (showScanner) {
        ReceiptScannerDialog(
            viewModel = viewModel,
            onDismiss = { showScanner = false },
            initialAccountName = accounts.firstOrNull { it.id == scanAccountId }?.name,
            onSwitchToManual = {
                showScanner = false
                showRecord = true
            },
            onConfirmAdd = { scannedTitle, scannedAmount, scannedType, scannedCategory ->
                viewModel.addTransaction(
                    title = scannedTitle,
                    amount = scannedAmount,
                    type = scannedType,
                    category = scannedCategory,
                    accountId = scanAccountId,
                )
                showScanner = false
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
    budgetWarning: BudgetWarning? = null,
    onOpenReports: () -> Unit = {},
    onOpenPlan: () -> Unit = {},
    pendingReviewCount: Int = 0,
    onOpenReview: () -> Unit = {},
    isLoading: Boolean = false,
    errorCause: String? = null,
    onRetry: () -> Unit = {},
) {
    val colors = Ledger.colors
    val visibleAccounts = accounts.filter { !it.isArchived }
    val (dayStart, dayEnd) = remember(now) { LedgerEntries.dayRange(now) }
    val (incomeToday, expenseToday) = remember(entries, dayStart, dayEnd) {
        LedgerEntries.totals(entries, dayStart, dayEnd)
    }
    val todayNet = incomeToday - expenseToday
    val greeting = AppStrings.greeting(language).trimEnd(',')
    val headline = if (userName.isBlank()) greeting else "$greeting, ${userName.trim()}"
    val todayLabel = remember(now, language) { LedgerEntries.dayLabel(dayStart, now, language == "en") }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = LedgerSpace.contentMaxWidth)
                .statusBarsPadding()
                .testTag("home_lazy_list"),
            contentPadding = PaddingValues(bottom = LedgerSpace.xl),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = LedgerSpace.lg, end = LedgerSpace.xs, top = LedgerSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = headline,
                        style = LedgerType.rowTitle,
                        color = colors.ink,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(LedgerSpace.touchTarget),
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = V3Strings.settingsLabel(language),
                            tint = colors.inkMuted,
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    LedgerStatusCard(
                        title = V3Strings.homeLoading(language),
                        cardTag = "home_loading_state",
                    )
                }
                return@LazyColumn
            }

            if (errorCause != null) {
                item {
                    LedgerStatusCard(
                        title = V3Strings.homeFailed(language),
                        body = V3Strings.bookFailedBody(language, errorCause),
                        actionLabel = V3Strings.retry(language),
                        onAction = onRetry,
                        cardTag = "home_error_state",
                        actionTag = "home_retry_btn",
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
                            Text(
                                V3Strings.walletTotal(language),
                                style = LedgerType.groupHeader,
                                color = colors.inkMuted,
                            )
                            AmountText(
                                amount = total,
                                kind = AmountKind.BALANCE,
                                money = money,
                                style = LedgerType.amountHero,
                            )
                        }

                        if (visibleAccounts.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = colors.rule)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
                                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                visibleAccounts.forEach { account ->
                                    Column {
                                        Text(
                                            account.name,
                                            style = LedgerType.rowMeta,
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                        )
                                        AmountText(
                                            amount = balances[account.id] ?: account.initialBalance,
                                            kind = AmountKind.BALANCE,
                                            money = money,
                                        )
                                    }
                                }
                            }
                        }

                        HomeActionBar(
                            language = language,
                            onRecord = onRecord,
                            onOpenReports = onOpenReports,
                        )
                    }
                }
            }

            if (pendingReviewCount > 0) {
                item {
                    Surface(
                        shape = LedgerShapes.field,
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.rule),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenReview)
                                .heightIn(min = LedgerSpace.touchTarget)
                                .padding(horizontal = LedgerSpace.md, vertical = LedgerSpace.sm)
                                .testTag("home_review_queue_row"),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = V3Strings.reviewQueueRow(language, pendingReviewCount),
                                style = LedgerType.rowTitle,
                                color = colors.ink,
                            )
                            Text(
                                text = V3Strings.reviewQueueSubtitle(language),
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                            )
                        }
                    }
                }
            }

            if (budgetWarning != null) {
                item {
                    Surface(
                        shape = LedgerShapes.field,
                        color = colors.stampContainer,
                        border = BorderStroke(1.dp, colors.stamp.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenPlan)
                                .heightIn(min = LedgerSpace.touchTarget)
                                .padding(horizontal = LedgerSpace.md, vertical = LedgerSpace.sm)
                                .testTag("home_budget_warning"),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = V3Strings.homeBudgetWarning(language, budgetWarning, money),
                                style = LedgerType.rowMeta,
                                color = colors.onStampContainer,
                            )
                        }
                    }
                }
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
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                V3Strings.homeToday(language),
                                style = LedgerType.groupHeader,
                                color = colors.ink,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                todayLabel,
                                style = LedgerType.rowMeta,
                                color = colors.inkMuted,
                            )
                        }
                        LeaderLine(
                            title = {
                                Text(V3Strings.incomeShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                            },
                            amount = { AmountText(incomeToday, AmountKind.INCOME, money) },
                        )
                        LeaderLine(
                            title = {
                                Text(V3Strings.expenseShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                            },
                            amount = { AmountText(expenseToday, AmountKind.EXPENSE, money) },
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.rule)
                        LeaderLine(
                            title = {
                                Text(V3Strings.dayNetShort(language), style = LedgerType.rowMeta, color = colors.ink)
                            },
                            amount = {
                                val netKind = if (todayNet > 0.0) AmountKind.INCOME else AmountKind.BALANCE
                                AmountText(todayNet, netKind, money)
                            },
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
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
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(colors.cardPressed, LedgerShapes.field),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = LedgerIcons.MenuBook,
                                    contentDescription = null,
                                    tint = colors.green,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                V3Strings.homeEmpty(language),
                                style = LedgerType.rowMeta,
                                color = colors.ink,
                            )
                            OutlinedButton(
                                onClick = onOpenSettings,
                                shape = LedgerShapes.button,
                                border = BorderStroke(1.dp, colors.rule),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.paper,
                                    contentColor = colors.green,
                                ),
                                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                            ) {
                                Text(V3Strings.homeOpenSettings(language), style = LedgerType.rowTitle)
                            }
                        }
                    }
                }
            } else {
                val recent = entries.take(RECENT_LIMIT)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                V3Strings.homeRecent(language),
                                style = LedgerType.groupHeader,
                                color = colors.ink,
                                modifier = Modifier.semantics { heading() },
                            )
                            TextButton(
                                onClick = onOpenBook,
                                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                            ) {
                                Text(V3Strings.homeOpenBook(language), color = colors.green, style = LedgerType.rowMeta)
                            }
                        }
                        Surface(
                            shape = LedgerShapes.card,
                            color = colors.card,
                            border = BorderStroke(1.dp, colors.rule),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                recent.forEachIndexed { index, entry ->
                                    EntryRow(
                                        entry = entry,
                                        language = language,
                                        money = money,
                                        now = now,
                                        showRule = index < recent.lastIndex,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeActionBar(
    language: String,
    onRecord: () -> Unit,
    onOpenReports: () -> Unit,
) {
    val colors = Ledger.colors
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stack = maxWidth < 280.dp || fontScale >= 1.6f
        if (stack) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                RecordButton(language, onRecord, Modifier.fillMaxWidth())
                ReportsButton(language, onOpenReports, Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
            ) {
                RecordButton(language, onRecord, Modifier.weight(1.25f))
                ReportsButton(language, onOpenReports, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RecordButton(language: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Ledger.colors
    Button(
        onClick = onClick,
        shape = LedgerShapes.button,
        colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
        modifier = modifier.heightIn(min = LedgerSpace.touchTarget),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(LedgerSpace.sm))
        Text(V3Strings.recordTitle(language), style = LedgerType.rowTitle)
    }
}

@Composable
private fun ReportsButton(language: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Ledger.colors
    OutlinedButton(
        onClick = onClick,
        shape = LedgerShapes.button,
        border = BorderStroke(1.dp, colors.rule),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.paper,
            contentColor = colors.ink,
        ),
        modifier = modifier
            .heightIn(min = LedgerSpace.touchTarget)
            .testTag("home_open_reports_btn"),
    ) {
        Icon(LedgerIcons.Assessment, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(LedgerSpace.sm))
        Text(V3Strings.navReports(language), style = LedgerType.rowTitle, color = colors.ink)
    }
}

/** Baris Buku untuk satu catatan atau transfer. Dipakai Beranda dan layar Buku. */
@Composable
fun EntryRow(
    entry: LedgerEntry,
    language: String,
    money: MoneyFormat,
    now: Long,
    modifier: Modifier = Modifier,
    showRule: Boolean = true,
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
        showRule = showRule,
        onClick = onClick,
        modifier = modifier,
    )
}
