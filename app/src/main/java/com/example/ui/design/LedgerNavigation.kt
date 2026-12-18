package com.example.ui.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.util.V3Strings

/**
 * Tujuan utama aplikasi. Urutan mengikuti pekerjaan sehari-hari: lihat, periksa, rencanakan, kelola uang.
 * Pengaturan bukan tab: dibuka dari ikon di kepala Beranda, jadi tidak ada tab yang terpilih saat Pengaturan terbuka.
 */
enum class LedgerDestination(val route: String, val icon: ImageVector, val inBar: Boolean = true) {
    HOME("dashboard", Icons.Filled.Home),
    BOOK("transactions", LedgerIcons.MenuBook),
    PLAN("budgets", LedgerIcons.Event),
    WALLET("wallet", LedgerIcons.AccountBalanceWallet),
    SETTINGS("settings", Icons.Filled.Settings, inBar = false),
    REPORT("reports", LedgerIcons.Assessment, inBar = false),
    REVIEW("review", LedgerIcons.FactCheck, inBar = false);

    fun label(lang: String): String = when (this) {
        HOME -> V3Strings.navHome(lang)
        BOOK -> V3Strings.navBook(lang)
        PLAN -> V3Strings.navPlan(lang)
        WALLET -> V3Strings.navWallet(lang)
        SETTINGS -> V3Strings.navSettings(lang)
        REPORT -> V3Strings.navReports(lang)
        REVIEW -> V3Strings.navReview(lang)
    }

    companion object {
        /** Tujuan dari ekstra intent (notifikasi pengingat tagihan, dan lainnya). */
        fun fromRoute(route: String?): LedgerDestination = when (route?.lowercase()) {
            "budget", "budgets", "plan", "plans" -> PLAN
            "transactions", "transaction", "book", "ledger" -> BOOK
            "wallet", "accounts", "account" -> WALLET
            "settings" -> SETTINGS
            "report", "reports" -> REPORT
            "review", "pending" -> REVIEW
            else -> HOME
        }
    }
}

/**
 * Kerangka navigasi. Di bawah 600dp: bilah bawah dengan label selalu terlihat.
 * 600dp ke atas: rel di kiri. Tujuan terpilih ditandai bentuk (penanda), berat huruf, dan warna sekaligus.
 * Isi diberi ruang sebesar bilah, jadi baris terakhir tidak pernah tertutup.
 */
@Composable
fun LedgerScaffold(
    current: LedgerDestination,
    onSelect: (LedgerDestination) -> Unit,
    language: String,
    modifier: Modifier = Modifier,
    content: @Composable (LedgerDestination) -> Unit,
) {
    val colors = Ledger.colors
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .testTag("main_authenticated_container"),
    ) {
        val wide = maxWidth >= LedgerSpace.wideBreakpoint
        val fade = ledgerSpec<Float>(MotionPreset.Soft)

        val body: @Composable (Modifier) -> Unit = { m ->
            AnimatedContent(
                targetState = current,
                transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
                modifier = m,
                label = "ledger_destination",
            ) { destination -> content(destination) }
        }

        if (wide) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = colors.card,
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("floating_navigation_bar"),
                ) {
                    LedgerDestination.entries.filter { it.inBar }.forEach { destination ->
                        val selected = destination == current
                        NavigationRailItem(
                            selected = selected,
                            onClick = { if (!selected) onSelect(destination) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { NavLabel(destination.label(language), selected) },
                            alwaysShowLabel = true,
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = colors.onGreenContainer,
                                selectedTextColor = colors.ink,
                                indicatorColor = colors.greenContainer,
                                unselectedIconColor = colors.inkMuted,
                                unselectedTextColor = colors.inkMuted,
                            ),
                            modifier = Modifier.testTag("nav_tab_${destination.route}"),
                        )
                    }
                }
                VerticalDivider(thickness = 1.dp, color = colors.rule)
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    body(Modifier.fillMaxSize().widthIn(max = 960.dp))
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                body(Modifier.weight(1f).fillMaxSize())
                HorizontalDivider(thickness = 1.dp, color = colors.rule)
                NavigationBar(
                    containerColor = colors.card,
                    tonalElevation = 0.dp,
                    modifier = Modifier.testTag("floating_navigation_bar"),
                ) {
                    LedgerDestination.entries.filter { it.inBar }.forEach { destination ->
                        val selected = destination == current
                        NavigationBarItem(
                            selected = selected,
                            onClick = { if (!selected) onSelect(destination) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { NavLabel(destination.label(language), selected) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.onGreenContainer,
                                selectedTextColor = colors.ink,
                                indicatorColor = colors.greenContainer,
                                unselectedIconColor = colors.inkMuted,
                                unselectedTextColor = colors.inkMuted,
                            ),
                            modifier = Modifier.testTag("nav_tab_${destination.route}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavLabel(text: String, selected: Boolean) {
    Text(
        text = text,
        style = LedgerType.navLabel,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
