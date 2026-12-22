package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.MoneyFormat
import com.example.domain.RecordCategories
import com.example.domain.RecordKind
import com.example.service.ParsedReceiptItem
import com.example.service.ParsedReceiptResult
import com.example.service.ReceiptOcrScanner
import com.example.ui.FinanceViewModel
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerShapes
import com.example.ui.util.V3Strings

/**
 * Lembar Pindai Struk v3: kamera atau galeri dengan ML Kit OCR di perangkat.
 * Memakai ModalBottomSheet bergaya Buku Kas tanpa kontrol tiruan atau animasi loop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScannerDialog(
    viewModel: FinanceViewModel,
    initialBitmap: Bitmap? = null,
    bitmap: Bitmap? = initialBitmap,
    initialImageUri: Uri? = null,
    imageUri: Uri? = initialImageUri,
    onDismiss: () -> Unit,
    onConfirmAdd: (title: String, amount: Double, type: String, category: String) -> Unit,
    onRelaunchCamera: (() -> Unit)? = null,
    initialAccountName: String? = null,
    onSwitchToManual: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val currency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val rate by viewModel.usdToIdrRate.collectAsStateWithLifecycle()
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val money = remember(currency, rate) { MoneyFormat(currency, rate) }
    val colors = Ledger.colors

    var currentImageUri by remember(initialImageUri, imageUri) { mutableStateOf(initialImageUri ?: imageUri) }
    var currentBitmap by remember(initialBitmap, bitmap) { mutableStateOf(initialBitmap ?: bitmap) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var stage by remember {
        mutableStateOf<ReceiptScanStage>(
            if (currentImageUri != null || currentBitmap != null) ReceiptScanStage.Scanning else ReceiptScanStage.Idle,
        )
    }
    var merchantName by remember { mutableStateOf("") }
    var totalAmountInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RecordCategories.expense.first()) }
    var selectedType by remember { mutableStateOf("EXPENSE") }
    var extractedItems by remember { mutableStateOf<List<ParsedReceiptItem>>(emptyList()) }
    var rawOcrText by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success && pendingCameraUri != null) {
            val uri = pendingCameraUri!!
            currentImageUri = uri
            currentBitmap = ReceiptOcrScanner.loadOptimizedBitmap(context, uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val decoded = ReceiptOcrScanner.loadOptimizedBitmap(context, uri)
            if (decoded != null) {
                currentImageUri = uri
                currentBitmap = decoded
            } else {
                Toast.makeText(context, V3Strings.scanGalleryError(language), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val uri = ReceiptOcrScanner.createTempImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(context, V3Strings.scanCameraDenied(language), Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraShutter() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = ReceiptOcrScanner.createTempImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun applyParsedOcrResult(result: ParsedReceiptResult) {
        merchantName = result.merchant
        totalAmountInput = if (result.totalAmount > 0) result.totalAmount.toLong().toString() else ""
        selectedCategory = result.suggestedCategory
        selectedType = result.suggestedType
        extractedItems = result.items
        rawOcrText = result.rawText
        amountError = false
        stage = ReceiptScanStage.Ready(missingTotal = result.totalAmount <= 0)
    }

    LaunchedEffect(currentImageUri, currentBitmap) {
        val uri = currentImageUri
        val bmp = currentBitmap
        if (uri == null && bmp == null) {
            stage = ReceiptScanStage.Idle
            return@LaunchedEffect
        }

        stage = ReceiptScanStage.Scanning
        val outcome = if (uri != null) {
            val byUri = ReceiptOcrScanner.recognizeTextFromUri(context, uri, transactions)
            if (byUri.isFailure && bmp != null) {
                ReceiptOcrScanner.recognizeTextFromBitmap(bmp, transactions)
            } else {
                byUri
            }
        } else {
            ReceiptOcrScanner.recognizeTextFromBitmap(bmp!!, transactions)
        }

        outcome.onSuccess { parsed ->
            applyParsedOcrResult(parsed)
        }.onFailure { err ->
            stage = ReceiptScanStage.Failed(err.message ?: err.javaClass.simpleName)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = LedgerShapes.sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.ink) },
    ) {
        ReceiptScannerSheetContent(
            language = language,
            stage = stage,
            money = money,
            accountName = initialAccountName,
            previewBitmap = currentBitmap,
            merchantName = merchantName,
            amountInput = totalAmountInput,
            selectedType = selectedType,
            selectedCategory = selectedCategory,
            extractedItems = extractedItems,
            rawOcrText = rawOcrText,
            amountError = amountError,
            onDismiss = onDismiss,
            onTakePhoto = ::launchCameraShutter,
            onPickGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRetake = {
                currentBitmap = null
                currentImageUri = null
                extractedItems = emptyList()
                rawOcrText = ""
                amountError = false
                if (onRelaunchCamera != null) {
                    onRelaunchCamera()
                } else {
                    launchCameraShutter()
                }
            },
            onMerchantChange = { merchantName = it },
            onAmountChange = {
                totalAmountInput = it
                amountError = false
            },
            onTypeChange = { newType ->
                selectedType = newType
                val kind = if (newType == "INCOME") RecordKind.INCOME else RecordKind.EXPENSE
                if (RecordCategories.forKind(kind).none { it.equals(selectedCategory, ignoreCase = true) }) {
                    selectedCategory = RecordCategories.defaultFor(kind)
                }
            },
            onCategoryChange = { selectedCategory = it },
            onRawLineSelected = { line ->
                val digits = line.filter(Char::isDigit)
                if (digits.length in 3..12 && (line.contains("Rp", ignoreCase = true) || line.contains("total", ignoreCase = true) || line.contains("."))) {
                    totalAmountInput = digits
                    amountError = false
                    Toast.makeText(context, V3Strings.scanRawCopiedAmount(language, digits), Toast.LENGTH_SHORT).show()
                } else {
                    val trimmed = line.take(40).trim()
                    merchantName = trimmed
                    Toast.makeText(context, V3Strings.scanRawCopiedMerchant(language, trimmed), Toast.LENGTH_SHORT).show()
                }
            },
            onSave = {
                val amountDouble = totalAmountInput.filter(Char::isDigit).toDoubleOrNull() ?: 0.0
                if (amountDouble <= 0.0) {
                    amountError = true
                } else {
                    val finalTitle = merchantName.trim().ifBlank { V3Strings.scanDefaultTitle(language) }
                    onConfirmAdd(finalTitle, amountDouble, selectedType, selectedCategory)
                    Toast.makeText(context, V3Strings.scanSavedToast(language), Toast.LENGTH_SHORT).show()
                }
            },
            onSwitchToManual = onSwitchToManual,
        )
    }
}
