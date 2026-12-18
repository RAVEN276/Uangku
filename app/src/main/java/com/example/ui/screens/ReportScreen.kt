package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat
import com.example.domain.RecordKind
import com.example.domain.ReportAnalytics
import com.example.domain.ReportSnapshot
import com.example.ui.FinanceViewModel
import com.example.ui.ReportDataLoad
import com.example.ui.ReportViewModel
import com.example.ui.design.AmountText
import com.example.ui.design.LeaderLine
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerType
import com.example.ui.design.MotionPreset
import com.example.ui.design.RecordSheet
import com.example.ui.design.ledgerSpec
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings
import kotlin.math.roundToInt

/** Keadaan UI layar Laporan yang siap diuji tanpa dependensi database. */
sealed interface ReportUiState {
    data object Loading : ReportUiState
    data class Ready(val snapshot: ReportSnapshot) : ReportUiState
    data class Failed(val cause: String) : ReportUiState
}

@Composable
fun ReportScreen(
    financeViewModel: FinanceViewModel,
    onBack: () -> Unit,
    reportViewModel: ReportViewModel = viewModel(),
) {
    val language by financeViewModel.appLanguage.collectAsStateWithLifecycle()
    val userName by financeViewModel.userName.collectAsStateWithLifecycle()
    val currency by financeViewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by financeViewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val dataState by reportViewModel.state.collectAsStateWithLifecycle()
    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val now = remember { System.currentTimeMillis() }

    val uiState = remember(dataState, userName, currency, rate, language) {
        when (val s = dataState) {
            ReportDataLoad.Loading -> ReportUiState.Loading
            is ReportDataLoad.Failed -> ReportUiState.Failed(s.cause)
            is ReportDataLoad.Ready -> ReportUiState.Ready(
                ReportAnalytics.computeReportSnapshot(
                    transactions = s.transactions,
                    userName = userName,
                    currency = currency,
                    usdToIdr = rate,
                    language = language,
                    now = now,
                ),
            )
        }
    }

    var showRecord by remember { mutableStateOf(false) }

    ReportContent(
        language = language,
        state = uiState,
        money = money,
        onBack = onBack,
        onRecord = { showRecord = true },
        onRetry = reportViewModel::retryLoad,
    )

    val readyAccounts = (dataState as? ReportDataLoad.Ready)?.accounts.orEmpty()
    if (showRecord && readyAccounts.isNotEmpty()) {
        RecordSheet(
            language = language,
            accounts = readyAccounts,
            onDismiss = { showRecord = false },
            onSave = { draft ->
                when (draft.kind) {
                    RecordKind.TRANSFER -> financeViewModel.addTransfer(
                        fromAccountId = draft.fromAccountId,
                        toAccountId = draft.toAccountId ?: return@RecordSheet,
                        amount = draft.amount,
                        fee = draft.fee,
                        note = draft.title,
                    )
                    else -> financeViewModel.addTransaction(
                        title = draft.effectiveTitle(),
                        amount = draft.amount,
                        type = if (draft.kind == RecordKind.INCOME) "INCOME" else "EXPENSE",
                        category = draft.category,
                        accountId = draft.fromAccountId,
                    )
                }
                showRecord = false
            },
        )
    }
}

@Composable
fun ReportContent(
    language: String,
    state: ReportUiState,
    money: MoneyFormat,
    onBack: () -> Unit,
    onRecord: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth >= LedgerSpace.wideBreakpoint
        val contentMax = if (wide) 900.dp else LedgerSpace.contentMaxWidth

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = contentMax)
                .statusBarsPadding()
                .testTag("report_lazy_list"),
            contentPadding = PaddingValues(bottom = LedgerSpace.xl),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = LedgerSpace.xs, end = LedgerSpace.lg, top = LedgerSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(LedgerSpace.touchTarget)
                            .testTag("report_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = V3Strings.backLabel(language),
                            tint = colors.ink,
                        )
                    }
                    Text(
                        text = V3Strings.navReports(language),
                        style = LedgerType.screenTitle,
                        color = colors.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }

            when (state) {
                ReportUiState.Loading -> item {
                    ReportMessage(
                        title = V3Strings.reportsLoading(language),
                        body = null,
                        actionLabel = null,
                        onAction = {},
                        loading = true,
                    )
                }

                is ReportUiState.Failed -> item {
                    ReportMessage(
                        title = V3Strings.reportsFailed(language),
                        body = V3Strings.bookFailedBody(language, state.cause),
                        actionLabel = V3Strings.retry(language),
                        onAction = onRetry,
                    )
                }

                is ReportUiState.Ready -> {
                    val snap = state.snapshot
                    if (!snap.hasAnyTransactions) {
                        item {
                            ReportMessage(
                                title = V3Strings.reportsEmptyTitle(language),
                                body = V3Strings.reportsEmptyBody(language),
                                actionLabel = V3Strings.recordSave(language),
                                onAction = onRecord,
                            )
                        }
                    } else if (wide) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg),
                                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
                            ) {
                                MonthSummaryCard(snap, language, money, Modifier.weight(1f))
                                ForecastAndHealthCard(snap, language, money, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg),
                                horizontalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
                            ) {
                                FourMonthComparisonCard(snap, language, money, Modifier.weight(1f))
                                CategoryShareCard(snap, language, money, Modifier.weight(1f))
                            }
                        }
                    } else {
                        item {
                            MonthSummaryCard(
                                snap, language, money,
                                Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg),
                            )
                        }
                        item {
                            FourMonthComparisonCard(
                                snap, language, money,
                                Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg),
                            )
                        }
                        item {
                            CategoryShareCard(
                                snap, language, money,
                                Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg),
                            )
                        }
                        item {
                            ForecastAndHealthCard(
                                snap, language, money,
                                Modifier.fillMaxWidth().padding(horizontal = LedgerSpace.lg),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportCard(
    questionTitle: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = Ledger.colors
    Surface(
        modifier = modifier,
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                Text(
                    text = questionTitle,
                    style = LedgerType.rowTitle,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(subtitle, style = LedgerType.rowMeta, color = colors.inkMuted)
                }
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthSummaryCard(
    snap: ReportSnapshot,
    language: String,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    ReportCard(
        questionTitle = V3Strings.reportMonthQuestion(language),
        subtitle = snap.currentMonthLabel,
        modifier = modifier.testTag("report_month_card"),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xl),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            Column {
                Text(V3Strings.incomeShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                AmountText(snap.monthIncome, AmountKind.INCOME, money)
            }
            Column {
                Text(V3Strings.expenseShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                AmountText(snap.monthExpense, AmountKind.EXPENSE, money)
            }
            Column {
                Text(V3Strings.dayNetShort(language), style = LedgerType.rowMeta, color = colors.inkMuted)
                val netKind = if (snap.monthNet > 0.0) AmountKind.INCOME else AmountKind.BALANCE
                AmountText(snap.monthNet, netKind, money)
            }
        }
        snap.savingsRatePercent?.let { rate ->
            Text(
                text = V3Strings.reportSavingsRate(language, rate.roundToInt()),
                style = LedgerType.rowMeta,
                color = if (rate < 0) colors.stamp else colors.inkMuted,
            )
        }
        Text(
            text = V3Strings.reportsTransferFootnote(language),
            style = LedgerType.rowMeta,
            color = colors.inkMuted,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FourMonthComparisonCard(
    snap: ReportSnapshot,
    language: String,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    val months = snap.fourMonths
    var selectedIdx by remember(months.size) { mutableIntStateOf((months.size - 1).coerceAtLeast(0)) }
    var targetScale by remember { mutableStateOf(0f) }
    LaunchedEffect(snap) { targetScale = 1f }
    val barProgress by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = ledgerSpec(MotionPreset.Data),
        label = "four_month_bars",
    )

    val maxVal = remember(months) {
        months.maxOfOrNull { maxOf(it.income, it.expense) }?.takeIf { it > 0.0 } ?: 1.0
    }

    ReportCard(
        questionTitle = V3Strings.reportFourMonthQuestion(language),
        modifier = modifier.testTag("report_four_month_card"),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(colors.green, V3Strings.incomeShort(language), colors.inkMuted)
            LegendDot(colors.ink, V3Strings.expenseShort(language), colors.inkMuted)
        }

        val chartDesc = months.joinToString("; ") { m ->
            "${m.shortLabel}: ${V3Strings.incomeShort(language)} ${money.magnitude(m.income)}, ${V3Strings.expenseShort(language)} ${money.magnitude(m.expense)}"
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .semantics { contentDescription = chartDesc },
        ) {
            val count = months.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.24f).coerceAtMost(24.dp.toPx())
            val gap = 4.dp.toPx()
            val h = size.height

            drawLine(colors.rule, Offset(0f, h - 1f), Offset(size.width, h - 1f), strokeWidth = 1.dp.toPx())
            drawLine(colors.rule.copy(alpha = 0.6f), Offset(0f, h / 2f), Offset(size.width, h / 2f), strokeWidth = 1.dp.toPx())

            months.forEachIndexed { idx, m ->
                val cx = slotW * idx + slotW / 2f
                val incH = ((m.income / maxVal).toFloat() * (h - 8.dp.toPx()) * barProgress).coerceAtLeast(if (m.income > 0) 2.dp.toPx() else 0f)
                val expH = ((m.expense / maxVal).toFloat() * (h - 8.dp.toPx()) * barProgress).coerceAtLeast(if (m.expense > 0) 2.dp.toPx() else 0f)
                val alpha = if (idx == selectedIdx) 1f else 0.72f
                val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                if (incH > 0f) {
                    drawRoundRect(
                        color = colors.green.copy(alpha = alpha),
                        topLeft = Offset(cx - barW - gap / 2f, h - incH),
                        size = Size(barW, incH),
                        cornerRadius = r,
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        color = colors.ink.copy(alpha = alpha),
                        topLeft = Offset(cx + gap / 2f, h - expH),
                        size = Size(barW, expH),
                        cornerRadius = r,
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
        ) {
            months.forEachIndexed { idx, m ->
                FilterChip(
                    selected = selectedIdx == idx,
                    onClick = { selectedIdx = idx },
                    label = { Text(m.shortLabel, style = LedgerType.rowMeta) },
                    shape = LedgerShapes.chip,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.greenContainer,
                        selectedLabelColor = colors.onGreenContainer,
                    ),
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                )
            }
        }

        months.getOrNull(selectedIdx)?.let { active ->
            Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                Text(active.fullLabel, style = LedgerType.groupHeader, color = colors.ink)
                LeaderLine(
                    title = { Text(V3Strings.incomeShort(language), style = LedgerType.rowMeta, color = colors.inkMuted) },
                    amount = { AmountText(active.income, AmountKind.INCOME, money) },
                )
                LeaderLine(
                    title = { Text(V3Strings.expenseShort(language), style = LedgerType.rowMeta, color = colors.inkMuted) },
                    amount = { AmountText(active.expense, AmountKind.EXPENSE, money) },
                )
                if (active.topCategory != null) {
                    val catName = if (language == "en") AppStrings.translateCategory(active.topCategory, "en") else active.topCategory
                    Text(
                        text = V3Strings.reportMonthTopCategory(language, catName, money.magnitude(active.topCategoryAmount)),
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
            LeaderLine(
                title = { Text(V3Strings.reportFourMonthAvgIn(language), style = LedgerType.rowMeta, color = colors.inkMuted) },
                amount = { AmountText(snap.averageFourMonthIncome, AmountKind.INCOME, money) },
            )
            LeaderLine(
                title = { Text(V3Strings.reportFourMonthAvgOut(language), style = LedgerType.rowMeta, color = colors.inkMuted) },
                amount = { AmountText(snap.averageFourMonthExpense, AmountKind.EXPENSE, money) },
            )
            snap.highestExpenseMonth?.let { peak ->
                LeaderLine(
                    title = { Text("${V3Strings.reportHighestMonth(language)} (${peak.shortLabel})", style = LedgerType.rowMeta, color = colors.inkMuted) },
                    amount = { AmountText(peak.expense, AmountKind.EXPENSE, money) },
                )
            }
        }
    }
}

@Composable
private fun CategoryShareCard(
    snap: ReportSnapshot,
    language: String,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    var targetFill by remember { mutableStateOf(0f) }
    LaunchedEffect(snap.categories) { targetFill = 1f }
    val fillScale by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = ledgerSpec(MotionPreset.Data),
        label = "category_share_bars",
    )

    ReportCard(
        questionTitle = V3Strings.reportCategoryQuestion(language),
        subtitle = snap.currentMonthLabel,
        modifier = modifier.testTag("report_categories_card"),
    ) {
        if (snap.categories.isEmpty()) {
            Text(V3Strings.reportNoMonthExpense(language), style = LedgerType.rowMeta, color = colors.inkMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.md)) {
                snap.categories.forEach { share ->
                    val label = if (language == "en") AppStrings.translateCategory(share.category, "en") else share.category
                    val pct = share.sharePercent.roundToInt().coerceIn(0, 100)
                    val fraction = (share.sharePercent / 100.0).toFloat().coerceIn(0f, 1f) * fillScale
                    Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
                        LeaderLine(
                            title = { Text("$label ($pct%)", style = LedgerType.rowTitle, color = colors.ink) },
                            amount = { AmountText(share.amount, AmountKind.EXPENSE, money) },
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(colors.cardPressed, LedgerShapes.chip),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                                    .height(6.dp)
                                    .background(colors.ink, LedgerShapes.chip),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastAndHealthCard(
    snap: ReportSnapshot,
    language: String,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    var targetFill by remember { mutableStateOf(0f) }
    LaunchedEffect(snap.healthScore) { targetFill = 1f }
    val scoreFill by animateFloatAsState(
        targetValue = (snap.healthScore / 100f).coerceIn(0f, 1f) * targetFill,
        animationSpec = ledgerSpec(MotionPreset.Data),
        label = "health_score_bar",
    )
    val scoreColor = when {
        snap.healthScore >= 70 -> colors.green
        snap.healthScore >= 50 -> colors.ink
        else -> colors.stamp
    }

    ReportCard(
        questionTitle = V3Strings.reportForecastQuestion(language),
        subtitle = V3Strings.reportForecastBasis(language),
        modifier = modifier.testTag("report_forecast_card"),
    ) {
        LeaderLine(
            title = { Text(V3Strings.expenseShort(language), style = LedgerType.rowTitle, color = colors.ink) },
            amount = { AmountText(snap.forecastNext7DaysExpense, AmountKind.EXPENSE, money) },
        )
        LeaderLine(
            title = { Text(V3Strings.reportDailyBurn(language), style = LedgerType.rowMeta, color = colors.inkMuted) },
            amount = { AmountText(snap.dailyBurnRate, AmountKind.EXPENSE, money) },
        )
        Spacer(Modifier.height(LedgerSpace.xs))
        Column(verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                Text(V3Strings.reportHealthScoreTitle(language), style = LedgerType.groupHeader, color = colors.ink)
                Text(
                    text = "${V3Strings.reportHealthScoreValue(language, snap.healthScore)} · ${V3Strings.reportHealthLabel(language, snap.healthScore)}",
                    style = LedgerType.rowMeta,
                    color = scoreColor,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(colors.cardPressed, LedgerShapes.chip),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(scoreFill.coerceAtLeast(0.02f))
                        .height(8.dp)
                        .background(scoreColor, LedgerShapes.chip),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LedgerSpace.xs)) {
        Box(Modifier.size(10.dp).background(color, LedgerShapes.chip))
        Text(label, style = LedgerType.rowMeta, color = textColor)
    }
}

@Composable
private fun ReportMessage(
    title: String,
    body: String?,
    actionLabel: String?,
    onAction: () -> Unit,
    loading: Boolean = false,
) {
    val colors = Ledger.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.xl),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = colors.green,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(title, style = LedgerType.rowTitle, color = colors.ink)
        if (body != null) Text(body, style = LedgerType.rowMeta, color = colors.inkMuted)
        if (actionLabel != null) {
            Button(
                onClick = onAction,
                shape = LedgerShapes.button,
                colors = ButtonDefaults.buttonColors(containerColor = colors.green, contentColor = colors.onGreen),
                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
            ) { Text(actionLabel, style = LedgerType.rowTitle) }
        }
    }
}
