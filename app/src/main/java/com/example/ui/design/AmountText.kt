package com.example.ui.design

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat

/** Warna nominal menurut jenis. Tanda (+, −) tetap ada, jadi warna bukan satu-satunya petunjuk. */
@Composable
fun amountColor(kind: AmountKind, amount: Double): Color {
    val c = Ledger.colors
    return when (kind) {
        AmountKind.INCOME -> c.green
        AmountKind.EXPENSE -> c.ink
        AmountKind.TRANSFER -> c.inkMuted
        AmountKind.BALANCE -> if (amount < 0) c.stamp else c.ink
    }
}

/**
 * Nominal uang dengan angka tabular, rata kanan, satu baris, tidak pernah dipotong.
 * Pemanggil memberi `contentDescription` bila ingin pembacaan layar yang lebih jelas
 * (misalnya "pengeluaran dua puluh lima ribu rupiah").
 */
@Composable
fun AmountText(
    amount: Double,
    kind: AmountKind,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
    style: TextStyle = LedgerType.amount,
    contentDescription: String? = null,
) {
    Text(
        text = money.signed(amount, kind),
        style = style,
        color = amountColor(kind, amount),
        textAlign = TextAlign.End,
        maxLines = 1,
        softWrap = false,
        modifier = if (contentDescription != null) {
            modifier.semantics { this.contentDescription = contentDescription }
        } else {
            modifier
        },
    )
}
