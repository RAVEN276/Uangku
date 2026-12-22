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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.data.model.Transfer
import com.example.domain.AmountKind
import com.example.domain.BookFilter
import com.example.domain.LedgerEntries
import com.example.domain.LedgerEntry
import com.example.domain.MoneyFormat
import com.example.domain.RecordCategories
import com.example.domain.RecordDraft
import com.example.domain.RecordKind
import com.example.ui.BookLoad
import com.example.ui.BookViewModel
import com.example.ui.FinanceViewModel
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerBoardDivider
import com.example.ui.design.LedgerDayHeader
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerIcons
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStatusCard
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.design.RecordSheet
import com.example.ui.design.ledgerDropEntry
import com.example.ui.util.V3Strings
import kotlinx.coroutines.launch

/**
 * Buku tema kobalt-kuning-tinta: kepala grup hari berupa pita tinta dengan teks terang,
 * baris tetap datar dengan titik pemisah, dan baris baru "jatuh" tanpa pantulan keras.
 */
@Composable
fun BookScreen(
    financeViewModel: FinanceViewModel,
    bookViewModel: BookViewModel = viewModel(),
    onOpenReports: () -> Unit = {},
) {
    val language by financeViewModel.appLanguage.collectAsStateWithLifecycle()
    val currency by financeViewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by financeViewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val state by bookViewModel.state.collectAsStateWithLifecycle()
    val transactions by bookViewModel.transactions.collectAsStateWithLifecycle()
    val transfers by bookViewModel.transfers.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<LedgerEntry?>(null) }

    BookContent(
        language = language,
        state = state,
        money = money,
        now = System.currentTimeMillis(),
        snackbar = snackbar,
        onOpen = { editing = it },
        onRetry = bookViewModel::retryLoad,
        onOpenReports = onOpenReports,
    )

    val entry = editing
    val loaded = state as? BookLoad.Ready
    if (entry != null && loaded != null) {
        val original = if (entry.kind == AmountKind.TRANSFER) null else transactions[entry.sourceId]
        val originalTransfer = if (entry.kind == AmountKind.TRANSFER) transfers[entry.sourceId] else null
        if (original == null && originalTransfer == null) {
            // Catatan sudah tidak ada (dihapus di tempat lain): tutup tanpa menampilkan lembar kosong.
            LaunchedEffect(entry.key) { editing = null }
        } else {
            RecordSheet(
                language = language,
                accounts = loaded.accounts,
                onDismiss = { editing = null },
                editing = draftOf(entry),
                onSave = { draft ->
                    if (original != null) bookViewModel.saveTransaction(applyDraft(original, draft))
                    if (originalTransfer != null) bookViewModel.saveTransfer(applyDraft(originalTransfer, draft))
                    editing = null
                },
                onDelete = {
                    editing = null
                    if (original != null) bookViewModel.deleteTransaction(original)
                    if (originalTransfer != null) bookViewModel.deleteTransfer(originalTransfer)
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(
                            message = V3Strings.deleted(language),
                            actionLabel = V3Strings.undo(language),
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            // Id sama, jadi REPLACE mengembalikan baris persis seperti semula, termasuk waktunya.
                            if (original != null) bookViewModel.saveTransaction(original)
                            if (originalTransfer != null) bookViewModel.saveTransfer(originalTransfer)
                        }
                    }
                },
            )
        }
    }
}

private fun draftOf(e: LedgerEntry) = RecordDraft(
    kind = when (e.kind) {
        AmountKind.INCOME -> RecordKind.INCOME
        AmountKind.TRANSFER -> RecordKind.TRANSFER
        else -> RecordKind.EXPENSE
    },
    amount = e.amount,
    fromAccountId = e.accountId,
    toAccountId = e.toAccountId,
    category = e.category.ifBlank { RecordCategories.expense.first() },
    title = if (e.kind == AmountKind.TRANSFER) e.note else e.title,
    fee = e.fee,
    timestamp = e.timestamp,
)

internal fun applyDraft(original: Transaction, draft: RecordDraft) = original.copy(
    title = draft.effectiveTitle(),
    amount = draft.amount,
    type = if (draft.kind == RecordKind.INCOME) "INCOME" else "EXPENSE",
    category = draft.category,
    accountId = draft.fromAccountId,
    timestamp = draft.timestamp ?: original.timestamp,
)

internal fun applyDraft(original: Transfer, draft: RecordDraft) = original.copy(
    fromAccountId = draft.fromAccountId,
    toAccountId = draft.toAccountId ?: original.toAccountId,
    amount = draft.amount,
    fee = draft.fee,
    note = draft.title.trim(),
    timestamp = draft.timestamp ?: original.timestamp,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookContent(
    language: String,
    state: BookLoad,
    money: MoneyFormat,
    now: Long,
    snackbar: SnackbarHostState,
    onOpen: (LedgerEntry) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    initialFilter: BookFilter = BookFilter(),
    onOpenReports: () -> Unit = {},
) {
    val colors = Ledger.colors
    var filter by remember { mutableStateOf(initialFilter) }

    Scaffold(
        modifier = modifier.background(colors.paper),
        containerColor = colors.paper,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(inner),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .widthIn(max = LedgerSpace.contentMaxWidth),
            ) {
                LedgerHeaderBand(
                    containerColor = colors.headerBg,
                    contentColor = colors.onHeaderBg,
                    contentPadding = PaddingValues(
                        horizontal = LedgerSpace.lg,
                        vertical = LedgerSpace.md,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                    ) {
                        Text(
                            text = V3Strings.bookTitle(language),
                            style = LedgerType.screenTitle,
                            color = colors.onHeaderBg,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() },
                        )
                        OutlinedButton(
                            onClick = onOpenReports,
                            shape = LedgerShapes.button,
                            border = BorderStroke(LedgerStroke.border, colors.ink),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.card,
                                contentColor = colors.ink,
                            ),
                            modifier = Modifier
                                .heightIn(min = LedgerSpace.touchTarget)
                                .testTag("book_open_reports_btn"),
                        ) {
                            Icon(
                                imageVector = LedgerIcons.Assessment,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(LedgerSpace.xs))
                            Text(
                                text = V3Strings.navReports(language),
                                style = LedgerType.rowTitle,
                                color = colors.ink,
                            )
                        }
                    }
                }
                when (state) {
                    BookLoad.Loading -> Box(Modifier.padding(top = LedgerSpace.lg)) {
                        LedgerStatusCard(title = V3Strings.bookLoading(language))
                    }
                    is BookLoad.Failed -> Box(Modifier.padding(top = LedgerSpace.lg)) {
                        LedgerStatusCard(
                            title = V3Strings.bookFailed(language),
                            body = V3Strings.bookFailedBody(language, state.cause),
                            actionLabel = V3Strings.retry(language),
                            onAction = onRetry,
                        )
                    }
                    is BookLoad.Ready -> ReadyBook(
                        language = language,
                        state = state,
                        money = money,
                        now = now,
                        filter = filter,
                        onFilter = { filter = it },
                        onOpen = onOpen,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadyBook(
    language: String,
    state: BookLoad.Ready,
    money: MoneyFormat,
    now: Long,
    filter: BookFilter,
    onFilter: (BookFilter) -> Unit,
    onOpen: (LedgerEntry) -> Unit,
) {
    val colors = Ledger.colors
    val visible = remember(state.entries, filter) { LedgerEntries.filter(state.entries, filter) }
    val groups = remember(visible) { LedgerEntries.groupByDay(visible) }
    val english = language == "en"
    val categories = remember(state.entries) {
        state.entries.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    var seenKeys by remember { mutableStateOf(state.entries.map { it.key }.toSet()) }
    val currentKeys = remember(state.entries) { state.entries.map { it.key }.toSet() }
    val freshKeys = remember(currentKeys, seenKeys) { currentKeys - seenKeys }
    LaunchedEffect(currentKeys) {
        seenKeys = seenKeys + currentKeys
    }

    LazyColumn(contentPadding = PaddingValues(bottom = LedgerSpace.xl)) {
        item {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { onFilter(filter.copy(query = it.take(60))) },
                label = { Text(V3Strings.searchLabel(language)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = LedgerShapes.field,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.card,
                    unfocusedContainerColor = colors.card,
                    focusedBorderColor = colors.cobalt,
                    unfocusedBorderColor = colors.ink,
                    focusedLabelColor = colors.cobalt,
                    unfocusedLabelColor = colors.inkMuted,
                    focusedLeadingIconColor = colors.cobalt,
                    unfocusedLeadingIconColor = colors.inkMuted,
                    cursorColor = colors.cobalt,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LedgerSpace.lg)
                    .padding(top = LedgerSpace.md),
            )
        }
        item {
            FilterBar(language, filter, state.accounts, categories, onFilter)
            LedgerBoardDivider(modifier = Modifier.padding(top = LedgerSpace.sm))
        }
        if (state.entries.isEmpty()) {
            item {
                Box(Modifier.padding(top = LedgerSpace.lg)) {
                    LedgerStatusCard(
                        title = V3Strings.bookEmpty(language),
                        body = V3Strings.bookEmptyBody(language),
                    )
                }
            }
        } else if (visible.isEmpty()) {
            item {
                Box(Modifier.padding(top = LedgerSpace.lg)) {
                    LedgerStatusCard(
                        title = V3Strings.bookNoMatch(language),
                        body = V3Strings.bookNoMatchBody(language),
                        actionLabel = V3Strings.clearFilters(language),
                        onAction = { onFilter(BookFilter()) },
                    )
                }
            }
        } else {
            groups.forEach { group ->
                item(key = "day-${group.dayStart}") {
                    DayHeader(language, group, money, now, english)
                }
                itemsIndexed(group.entries, key = { _, it -> it.key }) { index, entry ->
                    EntryRow(
                        entry = entry,
                        language = language,
                        money = money,
                        now = now,
                        showRule = index < group.entries.lastIndex,
                        onClick = { onOpen(entry) },
                        modifier = Modifier.ledgerDropEntry(
                            key = entry.key,
                            enabled = entry.key in freshKeys,
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterBar(
    language: String,
    filter: BookFilter,
    accounts: List<Account>,
    categories: List<String>,
    onFilter: (BookFilter) -> Unit,
) {
    val accountName = accounts.firstOrNull { it.id == filter.accountId }?.name
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LedgerSpace.lg)
            .padding(top = LedgerSpace.sm),
        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
    ) {
        Menu(
            label = V3Strings.filterAccount(language),
            selected = accountName,
            allLabel = V3Strings.filterAll(language),
            options = accounts.filter { !it.isArchived }.map { it.name to it.id },
            onPick = { onFilter(filter.copy(accountId = it)) },
        )
        Menu(
            label = V3Strings.filterKind(language),
            selected = filter.kind?.let { V3Strings.spokenKind(language, it) },
            allLabel = V3Strings.filterAll(language),
            options = listOf(AmountKind.EXPENSE, AmountKind.INCOME, AmountKind.TRANSFER)
                .map { V3Strings.spokenKind(language, it) to it },
            onPick = { onFilter(filter.copy(kind = it)) },
        )
        if (categories.isNotEmpty()) Menu(
            label = V3Strings.filterCategory(language),
            selected = filter.category,
            allLabel = V3Strings.filterAll(language),
            options = categories.map { it to it },
            onPick = { onFilter(filter.copy(category = it)) },
        )
    }
}

/** Chip yang membuka menu dengan sudut 4dp dan garis tepi tinta 2dp. */
@Composable
private fun <T> Menu(
    label: String,
    selected: String?,
    allLabel: String,
    options: List<Pair<String, T>>,
    onPick: (T?) -> Unit,
) {
    val colors = Ledger.colors
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { open = true },
            label = { Text(if (selected != null) "$label: $selected" else label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            shape = LedgerShapes.chip,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = colors.card,
                labelColor = colors.ink,
                iconColor = colors.ink,
                selectedContainerColor = colors.cobaltSoft,
                selectedLabelColor = colors.ink,
                selectedTrailingIconColor = colors.ink,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected != null,
                borderColor = colors.ink,
                selectedBorderColor = colors.ink,
                borderWidth = LedgerStroke.border,
                selectedBorderWidth = LedgerStroke.border,
            ),
            modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(allLabel) },
                onClick = { open = false; onPick(null) },
                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
            )
            options.forEach { (name, value) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = { open = false; onPick(value) },
                    modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
                )
            }
        }
    }
}

@Composable
private fun DayHeader(
    language: String,
    group: com.example.domain.DayGroup,
    money: MoneyFormat,
    now: Long,
    english: Boolean,
) {
    val label = LedgerEntries.dayLabel(group.dayStart, now, english)
    val net = group.net
    val signed = when {
        net > 0 -> "+" + money.magnitude(net)
        net < 0 -> MoneyFormat.MINUS + money.magnitude(-net)
        else -> money.magnitude(0.0)
    }
    LedgerDayHeader(
        title = label,
        trailing = V3Strings.dayNetShort(language) + " " + signed,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label, ${V3Strings.dayNet(language, signed)}"
        },
    )
}
