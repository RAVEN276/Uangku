package com.example.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Menyediakan token buku kas dan pengaturan gerak ke seluruh pohon composable.
 * Dipasang di dalam MyApplicationTheme supaya satu tema mengatur Material dan komponen v3.
 */
@Composable
fun ProvideLedger(
    darkTheme: Boolean,
    colors: LedgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reduced = remember(context) { LedgerMotion.isReduced(context) }
    CompositionLocalProvider(
        LocalLedgerColors provides colors,
        LocalReduceMotion provides reduced,
        content = content,
    )
}
