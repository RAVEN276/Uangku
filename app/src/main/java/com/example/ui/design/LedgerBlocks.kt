package com.example.ui.design

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Bayangan padat tanpa blur, digeser ke kanan bawah dengan warna tinta.
 * Gunakan HANYA untuk satu elemen utama per layar.
 */
fun Modifier.hardOffsetShadow(
    color: Color,
    offset: Dp = LedgerStroke.shadowOffset,
    cornerRadius: Dp = LedgerRadius.card,
): Modifier = drawBehind {
    val shift = offset.toPx()
    if (shift <= 0f) return@drawBehind
    val radius = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(shift, shift),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(radius, radius),
    )
}

/**
 * Kartu papan cetak tema kobalt-kuning-tinta: sudut 12dp, garis tepi tinta 2dp.
 * Mendukung pita kepala berwarna (header), badan permukaan, dan kaki warna lembut (footer).
 * [elevated] memberi bayangan padat 4dp hanya untuk satu elemen utama per layar.
 */
@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    containerColor: Color = Ledger.colors.card,
    borderColor: Color = Ledger.colors.ink,
    headerColor: Color? = null,
    headerContentColor: Color = Ledger.colors.onHeaderBg,
    header: (@Composable RowScope.() -> Unit)? = null,
    footerColor: Color? = null,
    footerContentColor: Color = Ledger.colors.ink,
    footer: (@Composable RowScope.() -> Unit)? = null,
    bodyPadding: PaddingValues = PaddingValues(LedgerSpace.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Ledger.colors
    val shape = LedgerShapes.card
    val shadowMod = if (elevated) {
        Modifier
            .padding(end = LedgerStroke.shadowOffset, bottom = LedgerStroke.shadowOffset)
            .hardOffsetShadow(
                color = colors.ink,
                offset = LedgerStroke.shadowOffset,
                cornerRadius = LedgerRadius.card,
            )
    } else {
        Modifier
    }

    Box(modifier = modifier.then(shadowMod)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(LedgerStroke.border, borderColor, shape),
        ) {
            if (header != null && headerColor != null) {
                CompositionLocalProvider(LocalContentColor provides headerContentColor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerColor)
                            .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        content = header,
                    )
                }
                LedgerBoardDivider(color = borderColor)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bodyPadding),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                content = content,
            )

            if (footer != null && footerColor != null) {
                LedgerBoardDivider(color = borderColor)
                CompositionLocalProvider(LocalContentColor provides footerContentColor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(footerColor)
                            .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
                        content = footer,
                    )
                }
            }
        }
    }
}

/**
 * Pita kepala penuh untuk judul layar atau total saldo (bawaan biru kobalt).
 * Pada mode terang maupun gelap tetap memakai pita kobalt dengan teks terang (>= 8.5:1).
 */
@Composable
fun LedgerHeaderBand(
    modifier: Modifier = Modifier,
    containerColor: Color = Ledger.colors.headerBg,
    contentColor: Color = Ledger.colors.onHeaderBg,
    showBottomBorder: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = LedgerSpace.lg, vertical = LedgerSpace.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Ledger.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
                content = content,
            )
        }
        if (showBottomBorder) {
            LedgerBoardDivider(color = colors.ink)
        }
    }
}

/**
 * Pita kepala grup hari di Buku: pita tinta dengan teks terang di mode terang,
 * dan pita biru lembut gelap dengan teks terang di mode gelap agar tidak menyilaukan.
 */
@Composable
fun LedgerDayHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val colors = Ledger.colors
    val bandColor = if (colors.isDark) colors.cobaltSoft else colors.ink
    val textColor = if (colors.isDark) colors.ink else colors.paper

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bandColor)
                .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = LedgerType.groupHeader,
                color = textColor,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = LedgerType.rowMeta,
                    color = textColor,
                )
            }
        }
        LedgerBoardDivider(color = colors.ink)
    }
}

/**
 * Papan kartu berkelompok: satu bingkai 2dp tinta dengan sudut 12dp.
 * Isi dipisahkan oleh [LedgerBoardDivider] 2dp agar terasa seperti satu papan.
 */
@Composable
fun LedgerBoard(
    modifier: Modifier = Modifier,
    containerColor: Color = Ledger.colors.card,
    borderColor: Color = Ledger.colors.ink,
    elevated: Boolean = false,
    shape: Shape = LedgerShapes.card,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Ledger.colors
    val shadowMod = if (elevated) {
        Modifier
            .padding(end = LedgerStroke.shadowOffset, bottom = LedgerStroke.shadowOffset)
            .hardOffsetShadow(
                color = colors.ink,
                offset = LedgerStroke.shadowOffset,
                cornerRadius = LedgerRadius.card,
            )
    } else {
        Modifier
    }

    Box(modifier = modifier.then(shadowMod)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .border(LedgerStroke.border, borderColor, shape),
            content = content,
        )
    }
}

/** Garis pemisah papan 2dp tinta (mendatar atau tegak). */
@Composable
fun LedgerBoardDivider(
    modifier: Modifier = Modifier,
    color: Color = Ledger.colors.ink,
    vertical: Boolean = false,
) {
    val sizeMod = if (vertical) {
        Modifier
            .fillMaxHeight()
            .width(LedgerStroke.border)
    } else {
        Modifier
            .fillMaxWidth()
            .height(LedgerStroke.border)
    }
    Box(
        modifier = modifier
            .then(sizeMod)
            .background(color),
    )
}

/**
 * Tombol utama tema kobalt-kuning-tinta: sudut 6dp, biru kobalt, garis tepi 2dp tinta.
 * Saat [elevated] aktif, tombol memiliki bayangan padat 4dp dan turun 2dp saat ditekan
 * sehingga bayangannya mengecil menjadi 2dp (menghormati "Hapus animasi").
 */
@Composable
fun LedgerPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    elevated: Boolean = true,
    containerColor: Color = Ledger.colors.cobalt,
    contentColor: Color = Ledger.colors.onCobalt,
) {
    val colors = Ledger.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val followSpec = ledgerSpec<Dp>(MotionPreset.Follow)

    val shift by animateDpAsState(
        targetValue = if (elevated && pressed && enabled) LedgerStroke.shadowPressedOffset else 0.dp,
        animationSpec = followSpec,
        label = "primary_btn_press_shift",
    )
    val shadowRemain = (LedgerStroke.shadowOffset - shift).coerceAtLeast(0.dp)
    val bg = if (enabled) containerColor else colors.cardPressed
    val fg = if (enabled) contentColor else colors.inkMuted
    val borderColor = if (enabled) colors.ink else colors.rule
    val shape = LedgerShapes.button

    Surface(
        color = bg,
        contentColor = fg,
        shape = shape,
        border = BorderStroke(LedgerStroke.border, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .then(
                if (elevated) {
                    Modifier.padding(end = LedgerStroke.shadowOffset, bottom = LedgerStroke.shadowOffset)
                } else {
                    Modifier
                },
            )
            .offset(x = shift, y = shift)
            .then(
                if (elevated && enabled) {
                    Modifier.hardOffsetShadow(
                        color = colors.ink,
                        offset = shadowRemain,
                        cornerRadius = LedgerRadius.button,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = LedgerSpace.touchTarget)
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = fg),
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = LedgerType.rowTitle,
                color = fg,
            )
        }
    }
}

/**
 * Tombol sekunder bergaris tepi tinta 2dp, sudut 6dp, tanpa bayangan.
 */
@Composable
fun LedgerSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Ledger.colors.card,
    contentColor: Color = Ledger.colors.ink,
    borderColor: Color = Ledger.colors.ink,
) {
    val colors = Ledger.colors
    val interaction = remember { MutableInteractionSource() }
    val fg = if (enabled) contentColor else colors.inkMuted
    val stroke = if (enabled) borderColor else colors.rule
    val shape = LedgerShapes.button

    Surface(
        color = containerColor,
        contentColor = fg,
        shape = shape,
        border = BorderStroke(LedgerStroke.border, stroke),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = LedgerSpace.touchTarget)
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = fg),
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = LedgerSpace.lg, vertical = LedgerSpace.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = LedgerType.rowTitle,
                color = fg,
            )
        }
    }
}

/**
 * Chip pilihan sudut 4dp dengan garis tepi tinta 2dp.
 * Area sentuh selalu minimal 48dp melalui minimumInteractiveComponentSize.
 */
@Composable
fun LedgerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = Ledger.colors.cobaltSoft,
    selectedContentColor: Color = Ledger.colors.ink,
) {
    val colors = Ledger.colors
    val interaction = remember { MutableInteractionSource() }
    val bg = if (selected) selectedContainerColor else colors.card
    val fg = if (selected) selectedContentColor else colors.ink
    val shape = LedgerShapes.chip

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { this.selected = selected }
            .clip(shape)
            .background(bg)
            .border(LedgerStroke.border, colors.ink, shape)
            .clickable(
                role = Role.Tab,
                interactionSource = interaction,
                indication = ripple(color = colors.cobalt),
                onClick = onClick,
            )
            .padding(horizontal = LedgerSpace.md, vertical = LedgerSpace.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = LedgerType.rowMeta,
            color = fg,
        )
    }
}
