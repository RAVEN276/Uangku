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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerBoard
import com.example.ui.design.LedgerBoardDivider
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerIcons
import com.example.ui.design.LedgerPrimaryButton
import com.example.ui.design.LedgerRow
import com.example.ui.design.LedgerSecondaryButton
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.design.RecordSheet
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings

private const val RECENT_LIMIT = 3

/**
 * Beranda tema kobalt-kuning-tinta.
 * Pita kepala biru kobalt memuat Total saldo; tombol "Catat" penuh selebar layar menjadi
 * satu-satunya elemen berbayangan padat 4dp; "Hari ini" terdiri dari tiga blok menempel
 * (Masuk, Keluar, Pindah); "Perlu dicek" tampil sebagai blok kuning.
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
    val transferToday = remember(entries, dayStart, dayEnd) {
        entries.sumOf { e ->
            if (e.kind == AmountKind.TRANSFER && e.timestamp in dayStart until dayEnd) e.amount else 0.0
        }
    }
    val todayNet = incomeToday - expenseToday
    val greeting = AppStrings.greeting(language).trimEnd(',')
    val headline = if (userName.isBlank()) greeting else "$greeting, ${userName.trim()}"
    val todayLabel = remember(now, language) { LedgerEntries.dayLabel(dayStart, now, language == "en") }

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
                .testTag("home_lazy_list"),
            contentPadding = PaddingValues(bottom = LedgerSpace.xl),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            item {
                LedgerHeaderBand(
                    containerColor = colors.headerBg,
                    contentColor = colors.onHeaderBg,
                    contentPadding = PaddingValues(
                        start = LedgerSpace.lg,
                        end = LedgerSpace.xs,
                        top = LedgerSpace.md,
                        bottom = LedgerSpace.lg,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = headline,
                                style = LedgerType.rowTitle,
                                color = colors.onHeaderBg,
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
                                    tint = colors.onHeaderBg,
                                )
                            }
                        }

                        if (!isLoading && errorCause == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = LedgerSpace.md),
                                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                            ) {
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
                                if (visibleAccounts.isNotEmpty()) {
                                    Spacer(Modifier.height(LedgerSpace.xs))
                                    HorizontalDivider(
                                        thickness = LedgerStroke.rule,
                                        color = colors.onHeaderBg.copy(alpha = 0.35f),
                                    )
                                    Spacer(Modifier.height(LedgerSpace.xs))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
                                        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        visibleAccounts.forEach { account ->
                                            val balance = balances[account.id] ?: account.initialBalance
                                            Column {
                                                Text(
                                                    text = account.name,
                                                    style = LedgerType.rowMeta,
                                                    color = colors.onHeaderBg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = money.signed(balance, AmountKind.BALANCE),
                                                    style = LedgerType.amount,
                                                    color = colors.onHeaderBg,
                                                    maxLines = 1,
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
                // Satu-satunya elemen berbayangan padat 4dp pada Beranda: tombol Catat penuh selebar layar.
                LedgerPrimaryButton(
                    text = V3Strings.recordTitle(language),
                    onClick = onRecord,
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.lg),
                )
            }

            if (pendingReviewCount > 0) {
                item {
                    Surface(
                        shape = LedgerShapes.card,
                        color = colors.yellow,
                        contentColor = colors.onYellow,
                        border = BorderStroke(LedgerStroke.border, colors.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg)
                            .clickable(role = Role.Button, onClick = onOpenReview)
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("home_review_queue_row"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.hairline),
                        ) {
                            Text(
                                text = V3Strings.reviewQueueRow(language, pendingReviewCount),
                                style = LedgerType.rowTitle,
                                color = colors.onYellow,
                            )
                            Text(
                                text = V3Strings.reviewQueueSubtitle(language),
                                style = LedgerType.rowMeta,
                                color = colors.onYellow,
                            )
                        }
                    }
                }
            }

            if (budgetWarning != null) {
                item {
                    val headerBg = if (budgetWarning.exceeded) colors.stamp else colors.yellow
                    val headerFg = if (budgetWarning.exceeded) colors.onStamp else colors.onYellow
                    val bodyBg = if (budgetWarning.exceeded) colors.stampContainer else colors.yellowSoft
                    LedgerCard(
                        elevated = false,
                        containerColor = bodyBg,
                        headerColor = headerBg,
                        headerContentColor = headerFg,
                        header = {
                            Text(
                                text = if (budgetWarning.exceeded) {
                                    if (language == "en") "Budget exceeded" else "Anggaran lewat batas"
                                } else {
                                    if (language == "en") "Budget nearly reached" else "Anggaran hampir lewat"
                                },
                                style = LedgerType.groupHeader,
                                color = headerFg,
                            )
                        },
                        bodyPadding = PaddingValues(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg)
                            .clickable(role = Role.Button, onClick = onOpenPlan)
                            .testTag("home_budget_warning"),
                    ) {
                        Text(
                            text = V3Strings.homeBudgetWarning(language, budgetWarning, money),
                            style = LedgerType.rowMeta,
                            color = colors.ink,
                        )
                    }
                }
            }

            item {
                TodayBlocksSection(
                    language = language,
                    todayLabel = todayLabel,
                    incomeToday = incomeToday,
                    expenseToday = expenseToday,
                    transferToday = transferToday,
                    todayNet = todayNet,
                    money = money,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.lg),
                )
            }

            item {
                LedgerSecondaryButton(
                    text = V3Strings.navReports(language),
                    onClick = onOpenReports,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LedgerSpace.lg)
                        .testTag("home_open_reports_btn"),
                )
            }

            if (entries.isEmpty()) {
                item {
                    LedgerCard(
                        elevated = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LedgerSpace.lg),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(colors.cobaltSoft, LedgerShapes.field),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = LedgerIcons.MenuBook,
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = V3Strings.homeEmpty(language),
                            style = LedgerType.rowMeta,
                            color = colors.ink,
                        )
                        LedgerSecondaryButton(
                            text = V3Strings.homeOpenSettings(language),
                            onClick = onOpenSettings,
                        )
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
                                text = V3Strings.homeRecent(language),
                                style = LedgerType.groupHeader,
                                color = colors.ink,
                                modifier = Modifier.semantics { heading() },
                            )
                            TextButton(
                                onClick = onOpenBook,
                                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                            ) {
                                Text(
                                    text = V3Strings.homeOpenBook(language),
                                    color = colors.cobalt,
                                    style = LedgerType.rowMeta,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        LedgerBoard(elevated = false) {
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

@Composable
private fun TodayBlocksSection(
    language: String,
    todayLabel: String,
    incomeToday: Double,
    expenseToday: Double,
    transferToday: Double,
    todayNet: Double,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    val fontScale = LocalDensity.current.fontScale
    val transferLabel = if (language == "en") "Move" else "Pindah"
    val expenseBg = if (colors.isDark) colors.cardPressed else colors.ink
    val expenseFg = if (colors.isDark) colors.ink else colors.paper

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = todayLabel,
                style = LedgerType.groupHeader,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            val netKind = if (todayNet > 0.0) AmountKind.INCOME else AmountKind.BALANCE
            Text(
                text = "${V3Strings.dayNetShort(language)}: ${money.signed(todayNet, netKind)}",
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
            )
        }

        LedgerBoard(elevated = false) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stacked = maxWidth < 300.dp || fontScale >= 1.4f
                if (stacked) {
                    Column(Modifier.fillMaxWidth()) {
                        TodayBlockCell(
                            label = V3Strings.incomeShort(language),
                            amountText = money.signed(incomeToday, AmountKind.INCOME),
                            background = colors.green,
                            contentColor = colors.onGreen,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LedgerBoardDivider()
                        TodayBlockCell(
                            label = V3Strings.expenseShort(language),
                            amountText = money.signed(expenseToday, AmountKind.EXPENSE),
                            background = expenseBg,
                            contentColor = expenseFg,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LedgerBoardDivider()
                        TodayBlockCell(
                            label = transferLabel,
                            amountText = money.signed(transferToday, AmountKind.TRANSFER),
                            background = colors.cobaltSoft,
                            contentColor = colors.ink,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        TodayBlockCell(
                            label = V3Strings.incomeShort(language),
                            amountText = money.signed(incomeToday, AmountKind.INCOME),
                            background = colors.green,
                            contentColor = colors.onGreen,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        LedgerBoardDivider(vertical = true)
                        TodayBlockCell(
                            label = V3Strings.expenseShort(language),
                            amountText = money.signed(expenseToday, AmountKind.EXPENSE),
                            background = expenseBg,
                            contentColor = expenseFg,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        LedgerBoardDivider(vertical = true)
                        TodayBlockCell(
                            label = transferLabel,
                            amountText = money.signed(transferToday, AmountKind.TRANSFER),
                            background = colors.cobaltSoft,
                            contentColor = colors.ink,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayBlockCell(
    label: String,
    amountText: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(background)
            .padding(horizontal = LedgerSpace.sm, vertical = LedgerSpace.md),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
    ) {
        Text(
            text = label,
            style = LedgerType.rowMeta,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = amountText,
            style = LedgerType.amount.copy(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = contentColor,
            maxLines = 2,
        )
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
