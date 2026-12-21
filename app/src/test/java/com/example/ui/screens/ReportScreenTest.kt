package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.example.data.model.Transaction
import com.example.domain.MoneyFormat
import com.example.domain.ReportAnalytics
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class ReportScreenTest {

    @get:Rule val rule = createComposeRule()

    private lateinit var previousTimeZone: TimeZone

    @Before
    fun setWibTimeZone() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(previousTimeZone)
    }

    private fun ts(year: Int, monthZeroBased: Int, day: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(year, monthZeroBased, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val money = MoneyFormat("IDR")
    private val now = ts(2026, Calendar.MARCH, 15)

    private val sampleTransactions = listOf(
        Transaction(id = 1, title = "Gaji Des", amount = 3_000_000.0, type = "INCOME", category = "Gaji", timestamp = ts(2025, Calendar.DECEMBER, 20)),
        Transaction(id = 2, title = "Belanja Jan", amount = 450_000.0, type = "EXPENSE", category = "Belanja", timestamp = ts(2026, Calendar.JANUARY, 12)),
        Transaction(id = 3, title = "Transport Feb", amount = 750_000.0, type = "EXPENSE", category = "Transportasi", timestamp = ts(2026, Calendar.FEBRUARY, 14)),
        Transaction(id = 4, title = "Gaji Mar", amount = 5_000_000.0, type = "INCOME", category = "Gaji", timestamp = ts(2026, Calendar.MARCH, 1)),
        Transaction(id = 5, title = "Makan siang", amount = 300_000.0, type = "EXPENSE", category = "Makanan", timestamp = ts(2026, Calendar.MARCH, 5)),
        Transaction(id = 6, title = "Listrik", amount = 200_000.0, type = "EXPENSE", category = "Tagihan", timestamp = ts(2026, Calendar.MARCH, 8)),
    )

    private fun readyState(txs: List<Transaction> = sampleTransactions): ReportUiState.Ready =
        ReportUiState.Ready(
            ReportAnalytics.computeReportSnapshot(
                transactions = txs,
                userName = "Budi",
                currency = "IDR",
                usdToIdr = 16_000.0,
                language = "id",
                now = now,
                zone = TimeZone.getTimeZone("Asia/Jakarta"),
            ),
        )

    private fun render(
        state: ReportUiState,
        dark: Boolean = false,
        fontScale: Float = 1f,
        onBack: () -> Unit = {},
        onRecord: () -> Unit = {},
        onRetry: () -> Unit = {},
    ) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                MyApplicationTheme(darkTheme = dark) {
                    ReportContent(
                        language = "id",
                        state = state,
                        money = money,
                        onBack = onBack,
                        onRecord = onRecord,
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    private fun shot(name: String) = "build/outputs/ledger-shots/$name.png"

    @Test
    fun reportLight() {
        render(readyState(), dark = false)
        rule.onRoot().captureRoboImage(shot("report-light-360"))
    }

    @Test
    fun reportDark() {
        render(readyState(), dark = true)
        rule.onRoot().captureRoboImage(shot("report-dark-360"))
    }

    @Test
    fun reportFont200() {
        render(readyState(), dark = false, fontScale = 2f)
        rule.onRoot().captureRoboImage(shot("report-light-360-font200"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h900dp-xhdpi")
    fun reportWideReflow() {
        render(readyState(), dark = false)
        rule.onNodeWithText("Berapa pemasukan dan pengeluaran bulan ini?").assertExists()
        rule.onNodeWithText("Berapa perkiraan pengeluaran 7 hari ke depan?").assertExists()
        rule.onRoot().captureRoboImage(shot("report-light-840"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w600dp-h900dp-xhdpi")
    fun reportMedium600dpRenders() {
        render(readyState(), dark = false)
        rule.onNodeWithText("Berapa pemasukan dan pengeluaran bulan ini?").assertExists()
        rule.onNodeWithTag("report_back_btn").assertExists()
    }

    @Test
    fun questionTitlesForecastBasisAndTransferNotePresent() {
        var backClicks = 0
        render(readyState(), onBack = { backClicks++ })

        val list = rule.onNodeWithTag("report_lazy_list")
        rule.onNodeWithText("Berapa pemasukan dan pengeluaran bulan ini?").assertExists()
        rule.onNodeWithText("Transfer antar rekening sendiri", substring = true).assertExists()

        list.performScrollToNode(hasText("Bagaimana pemasukan dan pengeluaran 4 bulan terakhir?"))
        rule.onNodeWithText("Bagaimana pemasukan dan pengeluaran 4 bulan terakhir?").assertExists()

        list.performScrollToNode(hasText("Pengeluaran per kategori, bulan ini"))
        rule.onNodeWithText("Pengeluaran per kategori, bulan ini").assertExists()

        list.performScrollToNode(hasText("Berapa perkiraan pengeluaran 7 hari ke depan?"))
        rule.onNodeWithText("Berapa perkiraan pengeluaran 7 hari ke depan?").assertExists()
        rule.onNodeWithText("Perkiraan dari catatan Anda").assertExists()

        list.performScrollToNode(hasText("Berapa pemasukan dan pengeluaran bulan ini?"))
        rule.onNodeWithTag("report_back_btn").performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun fourMonthChipSwitchesSelectedMonthDetail() {
        render(readyState())
        rule.onNodeWithTag("report_lazy_list").performScrollToNode(hasText("Feb"))
        rule.onNodeWithText("Feb").performClick()
        rule.onNodeWithText("Februari 2026").assertExists()
        rule.onNodeWithText("Terbesar: Transportasi (Rp750.000)").assertExists()
    }

    @Test
    fun loadingStateNamesWhatItLoads() {
        render(ReportUiState.Loading)
        rule.onNodeWithText("Memuat laporan").assertExists()
        rule.onRoot().captureRoboImage(shot("report-loading-360"))
    }

    @Test
    fun failureStateNamesCauseAndRetries() {
        var retried = 0
        render(ReportUiState.Failed("berkas rusak"), onRetry = { retried++ })
        rule.onNodeWithText("Laporan belum bisa dibaca").assertExists()
        rule.onNodeWithText("Database di perangkat mengembalikan galat: berkas rusak.").assertExists()
        rule.onNodeWithText("Coba lagi").performClick()
        assertEquals(1, retried)
        rule.onRoot().captureRoboImage(shot("report-error-360"))
    }

    @Test
    fun emptyStateExplainsAndOffersRecord() {
        var recorded = 0
        render(readyState(emptyList()), onRecord = { recorded++ })
        rule.onNodeWithText("Belum ada catatan untuk dirangkum").assertExists()
        rule.onAllNodesWithText("Catat")[0].assertHasClickAction()
        rule.onAllNodesWithText("Catat")[0].performClick()
        assertEquals(1, recorded)
        rule.onRoot().captureRoboImage(shot("report-empty-360"))
    }
}
