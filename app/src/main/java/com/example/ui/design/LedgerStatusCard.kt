package com.example.ui.design

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag

/**
 * Kartu status pemuatan atau galat database lokal dengan penyebab dan tombol coba lagi.
 */
@Composable
fun LedgerStatusCard(
    title: String,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    cardTag: String? = null,
    actionTag: String? = null,
    headerColor: Color? = null,
    headerContentColor: Color = Ledger.colors.onHeaderBg,
    headerTitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    val cardModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = LedgerSpace.lg)
        .let { if (cardTag != null) it.testTag(cardTag) else it }

    LedgerCard(
        modifier = cardModifier,
        elevated = false,
        headerColor = if (headerTitle != null) headerColor ?: colors.yellow else null,
        headerContentColor = if (headerColor != null) headerContentColor else colors.onYellow,
        header = if (headerTitle != null) {
            { Text(text = headerTitle, style = LedgerType.groupHeader) }
        } else {
            null
        },
        bodyPadding = PaddingValues(LedgerSpace.lg),
    ) {
        Text(text = title, style = LedgerType.rowTitle, color = colors.ink)
        if (body != null) {
            Text(text = body, style = LedgerType.rowMeta, color = colors.inkMuted)
        }
        if (actionLabel != null && onAction != null) {
            val btnModifier = Modifier
                .fillMaxWidth()
                .let { if (actionTag != null) it.testTag(actionTag) else it }
            LedgerPrimaryButton(
                text = actionLabel,
                onClick = onAction,
                elevated = false,
                modifier = btnModifier,
            )
        }
    }
}
