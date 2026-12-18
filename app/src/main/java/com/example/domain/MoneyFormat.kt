package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** Jenis nominal. Tanda dan warna di layar diturunkan dari sini. */
enum class AmountKind { INCOME, EXPENSE, TRANSFER, BALANCE }

/**
 * Format uang yang deterministik (tidak bergantung locale perangkat).
 * Semua nilai disimpan dalam Rupiah; USD hanya tampilan dengan kurs patokan.
 */
data class MoneyFormat(
    val currency: String = "IDR",
    val usdToIdr: Double = 16_000.0,
) {
    private val isUsd: Boolean get() = currency == "USD" && usdToIdr > 0

    /** Nominal tanpa tanda, misalnya "Rp25.000" atau "$1,562.50". */
    fun magnitude(amountIdr: Double): String {
        val value = abs(amountIdr)
        return if (isUsd) {
            "$" + usdFormat.format(value / usdToIdr)
        } else {
            "Rp" + idrFormat.format(Math.round(value))
        }
    }

    /**
     * Nominal dengan tanda sesuai jenis: pemasukan "+", pengeluaran "−",
     * transfer tanpa tanda, saldo bertanda "−" hanya bila minus.
     */
    fun signed(amountIdr: Double, kind: AmountKind): String {
        val text = magnitude(amountIdr)
        val isZero = !isUsd && Math.round(abs(amountIdr)) == 0L
        return when (kind) {
            AmountKind.INCOME -> if (isZero) text else "+$text"
            AmountKind.EXPENSE -> if (isZero) text else "$MINUS$text"
            AmountKind.TRANSFER -> text
            AmountKind.BALANCE -> if (amountIdr < 0 && !isZero) "$MINUS$text" else text
        }
    }

    companion object {
        /** Tanda minus matematis (U+2212), selebar tanda plus supaya kolom tetap sejajar. */
        const val MINUS = "−"

        private val idSymbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        private val usSymbols = DecimalFormatSymbols(Locale.US)

        // DecimalFormat tidak thread-safe, jadi dibuat per pemanggilan lewat ThreadLocal.
        private val idrLocal = ThreadLocal.withInitial { DecimalFormat("#,##0", idSymbols) }
        private val usdLocal = ThreadLocal.withInitial { DecimalFormat("#,##0.00", usSymbols) }

        private val idrFormat: DecimalFormat get() = idrLocal.get()!!
        private val usdFormat: DecimalFormat get() = usdLocal.get()!!
    }
}
