package com.example.ui.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.domain.AmountKind
import com.example.domain.MoneyFormat

private val LeaderDot = 2.dp
private val LeaderGap = 5.dp
private val LeaderMin = 16.dp
private val LeaderPad = 6.dp
private val LeaderStackGap = 4.dp

/**
 * Satu baris buku kas: uraian di kiri, nominal di kanan, dihubungkan deret titik
 * pada garis dasar teks. Uraian menyusut dan dipotong lebih dulu; nominal tidak pernah.
 */
@Composable
fun LeaderLine(
    modifier: Modifier = Modifier,
    leaderColor: Color = Ledger.colors.leader,
    title: @Composable () -> Unit,
    amount: @Composable () -> Unit,
) {
    Layout(
        content = {
            Row(Modifier.layoutId("title")) { title() }
            Spacer(
                Modifier
                    .layoutId("leader")
                    .drawBehind {
                        val dot = LeaderDot.toPx()
                        val gap = LeaderGap.toPx()
                        if (size.width < dot * 2) return@drawBehind // nominal pindah ke baris sendiri: tanpa titik
                        drawLine(
                            color = leaderColor,
                            start = Offset(dot / 2f, size.height / 2f),
                            end = Offset(size.width - dot / 2f, size.height / 2f),
                            strokeWidth = dot,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, gap + dot)),
                        )
                    },
            )
            Row(Modifier.layoutId("amount")) { amount() }
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val pad = LeaderPad.roundToPx()
        val minLeader = LeaderMin.roundToPx()
        val dot = LeaderDot.roundToPx()
        val stackGap = LeaderStackGap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)

        val titleMeasurable = measurables.first { it.layoutId == "title" }
        val leaderMeasurable = measurables.first { it.layoutId == "leader" }
        val amountM = measurables.first { it.layoutId == "amount" }.measure(loose)

        // Muat sebaris bila uraian masih mendapat tempat yang layak. Bila tidak (nominal lebar,
        // huruf diperbesar), nominal pindah ke baris sendiri daripada memotong uraian di tengah kata.
        val titleMax = (maxW - amountM.width - minLeader - 2 * pad).coerceAtLeast(0)
        val natural = titleMeasurable.maxIntrinsicWidth(Int.MAX_VALUE)
        val longestWord = titleMeasurable.minIntrinsicWidth(Int.MAX_VALUE)
        val inline = titleMax >= longestWord && titleMax >= minOf(natural, (maxW * 0.3f).toInt())

        if (inline) {
            val titleM = titleMeasurable.measure(loose.copy(maxWidth = titleMax))
            val leaderW = (maxW - titleM.width - amountM.width - 2 * pad).coerceAtLeast(0)
            val leaderM = leaderMeasurable.measure(Constraints.fixed(leaderW, dot))

            val titleBase = titleM[FirstBaseline].let { if (it == AlignmentLine.Unspecified) titleM.height else it }
            val amountBase = amountM[FirstBaseline].let { if (it == AlignmentLine.Unspecified) amountM.height else it }
            val base = maxOf(titleBase, amountBase)
            val titleY = base - titleBase
            val amountY = base - amountBase
            val height = maxOf(titleY + titleM.height, amountY + amountM.height)

            layout(maxW, height) {
                titleM.placeRelative(0, titleY)
                leaderM.placeRelative(titleM.width + pad, (base - dot).coerceAtLeast(0))
                amountM.placeRelative(maxW - amountM.width, amountY)
            }
        } else {
            val titleM = titleMeasurable.measure(loose.copy(maxWidth = maxW))
            val leaderM = leaderMeasurable.measure(Constraints.fixed(0, dot))
            layout(maxW, titleM.height + stackGap + amountM.height) {
                titleM.placeRelative(0, 0)
                leaderM.placeRelative(0, 0)
                amountM.placeRelative(maxW - amountM.width, titleM.height + stackGap)
            }
        }
    }
}

/**
 * Baris catatan di Buku dan Dompet. Seluruh baris satu target sentuh (min. 56dp),
 * dibaca pembaca layar sebagai satu kalimat, dan tanpa sudut membulat.
 */
@Composable
fun LedgerRow(
    title: String,
    amount: Double,
    kind: AmountKind,
    money: MoneyFormat,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    spokenKind: String? = null,
    showRule: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = Ledger.colors
    val spoken = buildString {
        if (spokenKind != null) append(spokenKind).append(", ")
        append(title).append(", ").append(money.signed(amount, kind))
        if (subtitle != null) append(", ").append(subtitle)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (showRule) {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(colors.rule, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
            }
            .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
            .clearAndSetSemantics { contentDescription = spoken }
            .heightIn(min = LedgerSpace.rowMinHeight)
            .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
        verticalArrangement = Arrangement.Center,
    ) {
        LeaderLine(
            title = {
                Text(
                    text = title,
                    style = LedgerType.rowTitle,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            amount = { AmountText(amount = amount, kind = kind, money = money) },
        )
        if (subtitle != null) {
            Spacer(Modifier.height(LedgerSpace.hairline))
            Text(
                text = subtitle,
                style = LedgerType.rowMeta,
                color = colors.inkMuted,
                maxLines = 5, // peringatan saldo minus tidak boleh terpotong
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
