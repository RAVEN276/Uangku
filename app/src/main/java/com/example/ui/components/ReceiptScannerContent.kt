package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import com.example.ui.design.LedgerIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MoneyFormat
import com.example.domain.RecordCategories
import com.example.domain.RecordKind
import com.example.service.ParsedReceiptItem
import com.example.ui.design.LeaderLine
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerBoardDivider
import com.example.ui.design.LedgerCard
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings

/** Keadaan pemindaian struk di perangkat tanpa dependensi UI spesifik Android. */
sealed interface ReceiptScanStage {
    data object Idle : ReceiptScanStage
    data object Scanning : ReceiptScanStage
    data class Ready(val missingTotal: Boolean) : ReceiptScanStage
    data class Failed(val cause: String) : ReceiptScanStage
}

/**
 * Isi lembar Pindai Struk bergaya Buku Kas: tenang, memakai kertas & tinta,
 * deret titik untuk rincian item, angka tabular, dan tanpa kontrol tiruan.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceiptScannerSheetContent(
    language: String,
    stage: ReceiptScanStage,
    money: MoneyFormat,
    accountName: String?,
    previewBitmap: Bitmap?,
    merchantName: String,
    amountInput: String,
    selectedType: String,
    selectedCategory: String,
    extractedItems: List<ParsedReceiptItem>,
    rawOcrText: String,
    amountError: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRetake: () -> Unit,
    onMerchantChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRawLineSelected: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onSwitchToManual: (() -> Unit)? = null,
) {
    val colors = Ledger.colors
    var showRawText by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = LedgerSpace.contentMaxWidth)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = LedgerSpace.lg)
            .padding(bottom = LedgerSpace.lg)
            .testTag("receipt_scanner_sheet"),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            ) {
                Text(
                    text = V3Strings.scanReceipt(language),
                    style = LedgerType.screenTitle,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = V3Strings.scanReceiptSubtitle(language),
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
                )
                if (!accountName.isNullOrBlank()) {
                    Text(
                        text = V3Strings.scanTargetAccount(language, accountName),
                        style = LedgerType.rowMeta,
                        color = colors.cobalt,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(LedgerSpace.touchTarget)
                    .testTag("scan_close_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = V3Strings.settingsCloseAction(language),
                    tint = colors.ink,
                )
            }
        }

        if (stage is ReceiptScanStage.Idle) {
            ReceiptCaptureViewfinder(
                hint = V3Strings.scanEmptyHint(language),
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                Button(
                    onClick = onTakePhoto,
                    shape = LedgerShapes.button,
                    border = BorderStroke(LedgerStroke.border, colors.ink),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cobalt,
                        contentColor = colors.onCobalt,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("scan_camera_shutter_btn"),
                ) {
                    Icon(LedgerIcons.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(LedgerSpace.sm))
                    Text(V3Strings.scanTakePhoto(language), style = LedgerType.rowTitle)
                }

                OutlinedButton(
                    onClick = onPickGallery,
                    shape = LedgerShapes.button,
                    border = BorderStroke(LedgerStroke.border, colors.ink),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.card,
                        contentColor = colors.ink,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = LedgerSpace.touchTarget)
                        .testTag("scan_gallery_btn"),
                ) {
                    Icon(LedgerIcons.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(LedgerSpace.sm))
                    Text(V3Strings.scanPickGallery(language), style = LedgerType.rowTitle)
                }

                if (onSwitchToManual != null) {
                    TextButton(
                        onClick = onSwitchToManual,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = LedgerSpace.touchTarget)
                            .testTag("scan_switch_manual_btn"),
                    ) {
                        Text(
                            text = V3Strings.scanSwitchManual(language),
                            style = LedgerType.rowMeta,
                            color = colors.cobalt,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        } else {
            ReceiptPhotoStatusCard(
                language = language,
                stage = stage,
                previewBitmap = previewBitmap,
            )

            if (stage !is ReceiptScanStage.Scanning) {
                ReceiptReviewForm(
                    language = language,
                    money = money,
                    merchantName = merchantName,
                    amountInput = amountInput,
                    selectedType = selectedType,
                    selectedCategory = selectedCategory,
                    extractedItems = extractedItems,
                    rawOcrText = rawOcrText,
                    amountError = amountError,
                    showRawText = showRawText,
                    onToggleRawText = { showRawText = !showRawText },
                    onMerchantChange = onMerchantChange,
                    onAmountChange = onAmountChange,
                    onTypeChange = onTypeChange,
                    onCategoryChange = onCategoryChange,
                    onRawLineSelected = onRawLineSelected,
                )

                val validAmount = (amountInput.filter(Char::isDigit).toLongOrNull() ?: 0L) > 0L
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackButtons = maxWidth < 340.dp
                    if (stackButtons) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            SaveReceiptButton(
                                label = V3Strings.scanSave(language),
                                enabled = validAmount,
                                onClick = onSave,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            RetakeReceiptButton(
                                label = V3Strings.scanRetake(language),
                                onClick = onRetake,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        ) {
                            RetakeReceiptButton(
                                label = V3Strings.scanRetake(language),
                                onClick = onRetake,
                                modifier = Modifier.weight(1f),
                            )
                            SaveReceiptButton(
                                label = V3Strings.scanSave(language),
                                enabled = validAmount,
                                onClick = onSave,
                                modifier = Modifier.weight(1.25f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptCaptureViewfinder(hint: String) {
    val colors = Ledger.colors
    LedgerCard(
        elevated = false,
        containerColor = colors.paper,
        bodyPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 168.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 168.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokeW = 3.dp.toPx()
                val cornerLen = 22.dp.toPx()
                val pad = 14.dp.toPx()
                val bracket = colors.cobalt

                drawLine(bracket, Offset(pad, pad), Offset(pad + cornerLen, pad), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(pad, pad), Offset(pad, pad + cornerLen), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(size.width - pad, pad), Offset(size.width - pad - cornerLen, pad), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(size.width - pad, pad), Offset(size.width - pad, pad + cornerLen), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(pad, size.height - pad), Offset(pad + cornerLen, size.height - pad), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(pad, size.height - pad), Offset(pad, size.height - pad - cornerLen), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - cornerLen, size.height - pad), strokeW, StrokeCap.Square)
                drawLine(bracket, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - cornerLen), strokeW, StrokeCap.Square)
            }
            Column(
                modifier = Modifier.padding(horizontal = LedgerSpace.xl, vertical = LedgerSpace.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
            ) {
                Icon(
                    imageVector = LedgerIcons.DocumentScanner,
                    contentDescription = null,
                    tint = colors.cobalt,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = hint,
                    style = LedgerType.rowMeta,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ReceiptPhotoStatusCard(
    language: String,
    stage: ReceiptScanStage,
    previewBitmap: Bitmap?,
) {
    val colors = Ledger.colors
    LedgerCard(
        elevated = false,
        containerColor = colors.paper,
        bodyPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = V3Strings.scanPreviewDescription(language),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
            )
            LedgerBoardDivider(color = colors.ink)
        }

        when (stage) {
            ReceiptScanStage.Scanning -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(LedgerSpace.md)
                        .testTag("scan_status_processing"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = colors.cobalt,
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = V3Strings.scanProcessing(language),
                        style = LedgerType.rowMeta,
                        color = colors.ink,
                    )
                }
            }

            is ReceiptScanStage.Ready -> {
                val statusBg = if (stage.missingTotal) colors.yellowSoft else colors.greenContainer
                val statusText = if (stage.missingTotal) {
                    V3Strings.scanResultMissingAmount(language)
                } else {
                    V3Strings.scanResultReady(language)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(statusBg)
                        .padding(LedgerSpace.md)
                        .testTag(if (stage.missingTotal) "scan_status_missing_amount" else "scan_status_ready"),
                ) {
                    Text(
                        text = statusText,
                        style = LedgerType.rowMeta,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                    )
                }
            }

            is ReceiptScanStage.Failed -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(LedgerSpace.sm)
                        .clip(LedgerShapes.chip)
                        .background(colors.stampContainer)
                        .border(LedgerStroke.border, colors.ink, LedgerShapes.chip)
                        .padding(LedgerSpace.md)
                        .testTag("scan_status_failed"),
                    verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                ) {
                    Text(
                        text = V3Strings.scanFailedTitle(language),
                        style = LedgerType.groupHeader,
                        color = colors.onStampContainer,
                    )
                    Text(
                        text = V3Strings.scanFailedBody(language, stage.cause),
                        style = LedgerType.rowMeta,
                        color = colors.onStampContainer,
                    )
                }
            }

            ReceiptScanStage.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptReviewForm(
    language: String,
    money: MoneyFormat,
    merchantName: String,
    amountInput: String,
    selectedType: String,
    selectedCategory: String,
    extractedItems: List<ParsedReceiptItem>,
    rawOcrText: String,
    amountError: Boolean,
    showRawText: Boolean,
    onToggleRawText: () -> Unit,
    onMerchantChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onTypeChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRawLineSelected: (String) -> Unit,
) {
    val colors = Ledger.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        errorContainerColor = colors.card,
        focusedBorderColor = colors.cobalt,
        unfocusedBorderColor = colors.ink,
        errorBorderColor = colors.stamp,
        focusedLabelColor = colors.cobalt,
        unfocusedLabelColor = colors.inkMuted,
        errorLabelColor = colors.stamp,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        cursorColor = colors.cobalt,
    )

    OutlinedTextField(
        value = merchantName,
        onValueChange = onMerchantChange,
        label = { Text(V3Strings.scanMerchantLabel(language)) },
        placeholder = { Text(V3Strings.scanMerchantPlaceholder(language)) },
        singleLine = true,
        shape = LedgerShapes.field,
        colors = fieldColors,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ocr_merchant_input"),
    )

    OutlinedTextField(
        value = amountInput,
        onValueChange = { raw -> onAmountChange(raw.filter(Char::isDigit).take(13)) },
        label = { Text(V3Strings.scanAmountLabel(language, money.currency)) },
        textStyle = LedgerType.amount,
        singleLine = true,
        isError = amountError,
        supportingText = if (amountError) {
            { Text(V3Strings.scanInvalidAmount(language), color = colors.stamp) }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = RupiahVisualTransformation(isUsd = money.currency == "USD"),
        shape = LedgerShapes.field,
        colors = fieldColors,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ocr_amount_input"),
    )

    val typeOptions = listOf(
        "EXPENSE" to V3Strings.spokenKind(language, com.example.domain.AmountKind.EXPENSE),
        "INCOME" to V3Strings.spokenKind(language, com.example.domain.AmountKind.INCOME),
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        typeOptions.forEachIndexed { index, (key, label) ->
            SegmentedButton(
                selected = selectedType == key,
                onClick = { onTypeChange(key) },
                shape = SegmentedButtonDefaults.itemShape(index, typeOptions.size),
                border = SegmentedButtonDefaults.borderStroke(
                    color = colors.ink,
                    width = LedgerStroke.border,
                ),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.cobaltSoft,
                    activeContentColor = colors.ink,
                    inactiveContainerColor = colors.card,
                    inactiveContentColor = colors.ink,
                    activeBorderColor = colors.ink,
                    inactiveBorderColor = colors.ink,
                ),
                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
            ) {
                Text(label, style = LedgerType.rowMeta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    val recordKind = if (selectedType == "INCOME") RecordKind.INCOME else RecordKind.EXPENSE
    val baseCategories = RecordCategories.forKind(recordKind)
    val categories = remember(baseCategories, selectedCategory) {
        if (selectedCategory.isNotBlank() && baseCategories.none { it.equals(selectedCategory, ignoreCase = true) }) {
            listOf(selectedCategory) + baseCategories
        } else {
            baseCategories
        }
    }

    Text(V3Strings.fieldCategory(language), style = LedgerType.groupHeader, color = colors.inkMuted)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
    ) {
        categories.forEach { cat ->
            val selected = selectedCategory.equals(cat, ignoreCase = true)
            FilterChip(
                selected = selected,
                onClick = { onCategoryChange(cat) },
                label = { Text(AppStrings.translateCategory(cat, language), style = LedgerType.rowMeta) },
                shape = LedgerShapes.chip,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.card,
                    labelColor = colors.ink,
                    selectedContainerColor = colors.cobaltSoft,
                    selectedLabelColor = colors.ink,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = colors.ink,
                    selectedBorderColor = colors.ink,
                    borderWidth = LedgerStroke.border,
                    selectedBorderWidth = LedgerStroke.border,
                ),
                modifier = Modifier.heightIn(min = LedgerSpace.touchTarget),
            )
        }
    }

    if (extractedItems.isNotEmpty()) {
        LedgerCard(
            elevated = false,
            headerColor = colors.cobaltSoft,
            headerContentColor = colors.ink,
            header = {
                Text(
                    text = V3Strings.scanItemsHeading(language, extractedItems.size),
                    style = LedgerType.groupHeader,
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                )
            },
            bodyPadding = PaddingValues(LedgerSpace.md),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scan_extracted_items_card"),
        ) {
            extractedItems.take(6).forEach { item ->
                LeaderLine(
                    leaderColor = colors.leader,
                    title = {
                        Text(
                            text = item.name,
                            style = LedgerType.rowMeta,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    amount = {
                        Text(
                            text = money.magnitude(item.price),
                            style = LedgerType.amount,
                            color = colors.ink,
                        )
                    },
                )
            }
        }
    }

    if (rawOcrText.isNotBlank()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LedgerSpace.touchTarget)
                    .clickable(role = Role.Button, onClick = onToggleRawText)
                    .padding(vertical = LedgerSpace.xs)
                    .testTag("scan_raw_toggle_btn"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = V3Strings.scanRawToggle(language),
                    style = LedgerType.rowMeta,
                    color = colors.cobalt,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = if (showRawText) LedgerIcons.ExpandLess else LedgerIcons.ExpandMore,
                    contentDescription = null,
                    tint = colors.cobalt,
                )
            }

            if (showRawText) {
                LedgerCard(
                    elevated = false,
                    containerColor = colors.paper,
                    bodyPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = V3Strings.scanRawHint(language),
                        style = LedgerType.rowMeta,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(LedgerSpace.md),
                    )
                    HorizontalDivider(color = colors.rule)
                    val lines = rawOcrText.lines().filter { it.isNotBlank() }.take(25)
                    lines.forEachIndexed { index, line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = LedgerSpace.touchTarget)
                                .clickable { onRawLineSelected(line) }
                                .padding(horizontal = LedgerSpace.md, vertical = LedgerSpace.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = line,
                                style = LedgerType.rowMeta,
                                color = colors.ink,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (index < lines.lastIndex) {
                            HorizontalDivider(color = colors.rule)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RetakeReceiptButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    OutlinedButton(
        onClick = onClick,
        shape = LedgerShapes.button,
        border = BorderStroke(LedgerStroke.border, colors.ink),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.card,
            contentColor = colors.ink,
        ),
        modifier = modifier
            .heightIn(min = LedgerSpace.touchTarget)
            .testTag("rescan_receipt_btn"),
    ) {
        Icon(LedgerIcons.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(LedgerSpace.xs))
        Text(label, style = LedgerType.rowMeta, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SaveReceiptButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = LedgerShapes.button,
        border = BorderStroke(LedgerStroke.border, if (enabled) colors.ink else colors.rule),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.cobalt,
            contentColor = colors.onCobalt,
            disabledContainerColor = colors.cardPressed,
            disabledContentColor = colors.inkMuted,
        ),
        modifier = modifier
            .heightIn(min = LedgerSpace.touchTarget)
            .testTag("save_receipt_transaction_btn"),
    ) {
        Text(label, style = LedgerType.rowTitle, textAlign = TextAlign.Center)
    }
}
