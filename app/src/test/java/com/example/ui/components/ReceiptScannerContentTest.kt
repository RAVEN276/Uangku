package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.MoneyFormat
import com.example.service.ParsedReceiptItem
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReceiptScannerContentTest {

    @get:Rule
    val rule = createComposeRule()

    private val money = MoneyFormat("IDR", 16_000.0)

    @Test
    fun idleStateDisplaysCameraGalleryAndSwitchManualWithoutFakeControls() {
        var cameraClicks = 0
        var galleryClicks = 0
        var manualClicks = 0

        rule.setContent {
            ScannerHost(
                stage = ReceiptScanStage.Idle,
                accountName = "BCA Utama",
                onTakePhoto = { cameraClicks++ },
                onPickGallery = { galleryClicks++ },
                onSwitchToManual = { manualClicks++ },
            )
        }

        rule.onNodeWithText("Pindai struk").assertIsDisplayed()
        rule.onNodeWithText("Dicatat ke rekening: BCA Utama").assertIsDisplayed()
        rule.onNodeWithText("Otomatis").assertDoesNotExist()
        rule.onNodeWithText("Flash Mati").assertDoesNotExist()

        rule.onNodeWithTag("scan_camera_shutter_btn").performScrollTo().performClick()
        rule.onNodeWithTag("scan_gallery_btn").performScrollTo().performClick()
        rule.onNodeWithTag("scan_switch_manual_btn").performScrollTo().performClick()

        assertEquals(1, cameraClicks)
        assertEquals(1, galleryClicks)
        assertEquals(1, manualClicks)
    }

    @Test
    fun scanningAndFailedStatesShowHonestStatus() {
        var currentStage by mutableStateOf<ReceiptScanStage>(ReceiptScanStage.Scanning)
        var retried = false

        rule.setContent {
            ScannerHost(
                stage = currentStage,
                previewBitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888),
                onRetake = { retried = true },
            )
        }

        rule.onNodeWithTag("scan_status_processing").assertIsDisplayed()
        rule.onNodeWithText("Membaca teks struk di perangkat...").assertIsDisplayed()

        rule.runOnIdle {
            currentStage = ReceiptScanStage.Failed("Gambar tidak terbaca")
        }
        rule.onNodeWithTag("scan_status_failed").assertIsDisplayed()
        rule.onNodeWithText("Teks struk belum bisa dibaca").assertIsDisplayed()
        rule.onNodeWithTag("rescan_receipt_btn").performScrollTo().performClick()
        assertTrue(retried)
    }

    @Test
    fun readyStateRendersItemsRawLinesAndEnforcesValidAmount() {
        var merchant by mutableStateOf("Warung Kopi")
        var amount by mutableStateOf("")
        var saved = false

        rule.setContent {
            ScannerHost(
                stage = ReceiptScanStage.Ready(missingTotal = true),
                merchantName = merchant,
                amountInput = amount,
                extractedItems = listOf(
                    ParsedReceiptItem("Kopi Susu", 22_000.0),
                    ParsedReceiptItem("Roti Bakar", 18_000.0),
                ),
                rawOcrText = "WARUNG KOPI\nTOTAL Rp 40.000",
                onMerchantChange = { merchant = it },
                onAmountChange = { amount = it },
                onRawLineSelected = { line ->
                    val digits = line.filter(Char::isDigit)
                    if (digits.isNotEmpty()) amount = digits
                },
                onSave = { saved = true },
            )
        }

        rule.onNodeWithTag("scan_status_missing_amount").assertIsDisplayed()
        rule.onNodeWithTag("scan_extracted_items_card").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Kopi Susu").assertIsDisplayed()
        rule.onNodeWithTag("save_receipt_transaction_btn").performScrollTo().assertIsNotEnabled()

        rule.onNodeWithTag("scan_raw_toggle_btn").performScrollTo().performClick()
        rule.onNodeWithText("TOTAL Rp 40.000").performScrollTo().performClick()
        assertEquals("40000", amount)

        rule.onNodeWithTag("save_receipt_transaction_btn").performScrollTo().assertIsEnabled().performClick()
        assertTrue(saved)
    }

    @Test
    fun darkDynamicThemeRendersCleanly() {
        rule.setContent {
            ScannerHost(
                stage = ReceiptScanStage.Ready(missingTotal = false),
                dark = true,
                dynamic = true,
                merchantName = "Toko Buku",
                amountInput = "55000",
            )
        }

        rule.onNodeWithTag("scan_status_ready").assertIsDisplayed()
        rule.onNodeWithTag("save_receipt_transaction_btn").performScrollTo().assertIsEnabled()
    }

    @Composable
    private fun ScannerHost(
        stage: ReceiptScanStage,
        dark: Boolean = false,
        dynamic: Boolean = false,
        accountName: String? = "Dompet",
        previewBitmap: Bitmap? = null,
        merchantName: String = "",
        amountInput: String = "",
        extractedItems: List<ParsedReceiptItem> = emptyList(),
        rawOcrText: String = "",
        onTakePhoto: () -> Unit = {},
        onPickGallery: () -> Unit = {},
        onRetake: () -> Unit = {},
        onMerchantChange: (String) -> Unit = {},
        onAmountChange: (String) -> Unit = {},
        onRawLineSelected: (String) -> Unit = {},
        onSwitchToManual: (() -> Unit)? = null,
        onSave: () -> Unit = {},
    ) {
        MyApplicationTheme(darkTheme = dark, dynamicColor = dynamic) {
            ReceiptScannerSheetContent(
                language = "id",
                stage = stage,
                money = money,
                accountName = accountName,
                previewBitmap = previewBitmap,
                merchantName = merchantName,
                amountInput = amountInput,
                selectedType = "EXPENSE",
                selectedCategory = "Makanan",
                extractedItems = extractedItems,
                rawOcrText = rawOcrText,
                amountError = false,
                onDismiss = {},
                onTakePhoto = onTakePhoto,
                onPickGallery = onPickGallery,
                onRetake = onRetake,
                onMerchantChange = onMerchantChange,
                onAmountChange = onAmountChange,
                onTypeChange = {},
                onCategoryChange = {},
                onRawLineSelected = onRawLineSelected,
                onSave = onSave,
                onSwitchToManual = onSwitchToManual,
            )
        }
    }
}
