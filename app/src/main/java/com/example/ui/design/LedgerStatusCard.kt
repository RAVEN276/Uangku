package com.example.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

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
    modifier: Modifier = Modifier,
) {
    val colors = Ledger.colors
    val cardModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = LedgerSpace.lg)
        .let { if (cardTag != null) it.testTag(cardTag) else it }

    Surface(
        shape = LedgerShapes.card,
        color = colors.card,
        border = BorderStroke(1.dp, colors.rule),
        modifier = cardModifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LedgerSpace.lg),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.sm),
        ) {
            Text(text = title, style = LedgerType.rowTitle, color = colors.ink)
            if (body != null) {
                Text(text = body, style = LedgerType.rowMeta, color = colors.inkMuted)
            }
            if (actionLabel != null && onAction != null) {
                val btnModifier = Modifier
                    .heightIn(min = LedgerSpace.touchTarget)
                    .let { if (actionTag != null) it.testTag(actionTag) else it }
                Button(
                    onClick = onAction,
                    shape = LedgerShapes.button,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.green,
                        contentColor = colors.onGreen,
                    ),
                    modifier = btnModifier,
                ) {
                    Text(text = actionLabel, style = LedgerType.rowTitle)
                }
            }
        }
    }
}
