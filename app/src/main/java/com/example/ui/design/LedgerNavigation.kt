package com.example.ui.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * Kerangka navigasi v3 bergaya buku kas (datar, tanpa pil kapsul M3).
 * Di bawah 600dp: bilah bawah dengan garis penanda hijau di atas tab aktif (pegas Lead+Trail).
 * 600dp ke atas: rel di kiri dengan garis penanda vertikal di sisi kanan tab aktif.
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
    val barDestinations = remember { LedgerDestination.entries.filter { it.inBar } }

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
                LedgerNavRail(
                    destinations = barDestinations,
                    current = current,
                    language = language,
                    onSelect = onSelect,
                )
                VerticalDivider(thickness = 1.dp, color = colors.rule)
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    body(Modifier.fillMaxSize().widthIn(max = 960.dp))
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                body(Modifier.weight(1f).fillMaxSize())
                LedgerBottomBar(
                    destinations = barDestinations,
                    current = current,
                    language = language,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun LedgerBottomBar(
    destinations: List<LedgerDestination>,
    current: LedgerDestination,
    language: String,
    onSelect: (LedgerDestination) -> Unit,
) {
    val colors = Ledger.colors
    val selectedIndex = destinations.indexOf(current)
    val count = destinations.size.coerceAtLeast(1)

    var lastIndex by remember { mutableIntStateOf(if (selectedIndex >= 0) selectedIndex else 0) }
    val movingRight = selectedIndex >= 0 && selectedIndex >= lastIndex
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) lastIndex = selectedIndex
    }

    val anchorIndex = if (selectedIndex >= 0) selectedIndex else lastIndex
    val step = 1f / count
    val inset = step * 0.14f
    val targetLeft = anchorIndex * step + inset
    val targetRight = (anchorIndex + 1) * step - inset

    val leadSpec = ledgerSpec<Float>(MotionPreset.Lead)
    val trailSpec = ledgerSpec<Float>(MotionPreset.Trail)
    val fadeSpec = ledgerSpec<Float>(MotionPreset.Soft)

    val leftFrac by animateFloatAsState(
        targetValue = targetLeft,
        animationSpec = if (movingRight) trailSpec else leadSpec,
        label = "nav_indicator_left",
    )
    val rightFrac by animateFloatAsState(
        targetValue = targetRight,
        animationSpec = if (movingRight) leadSpec else trailSpec,
        label = "nav_indicator_right",
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selectedIndex >= 0) 1f else 0f,
        animationSpec = fadeSpec,
        label = "nav_indicator_alpha",
    )

    Surface(
        color = colors.card,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_navigation_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = colors.rule)
                val barStart = maxWidth * leftFrac
                val barWidth = (maxWidth * (rightFrac - leftFrac)).coerceAtLeast(0.dp)
                Box(
                    modifier = Modifier
                        .offset(x = barStart)
                        .width(barWidth)
                        .height(3.dp)
                        .alpha(indicatorAlpha)
                        .background(colors.green),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val selected = destination == current
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 60.dp)
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                interactionSource = interaction,
                                indication = ripple(color = colors.green),
                                onClick = { if (!selected) onSelect(destination) },
                            )
                            .padding(horizontal = LedgerSpace.xs, vertical = LedgerSpace.sm)
                            .testTag("nav_tab_${destination.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            tint = if (selected) colors.green else colors.inkMuted,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        NavLabel(
                            text = destination.label(language),
                            selected = selected,
                            color = if (selected) colors.ink else colors.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerNavRail(
    destinations: List<LedgerDestination>,
    current: LedgerDestination,
    language: String,
    onSelect: (LedgerDestination) -> Unit,
) {
    val colors = Ledger.colors
    Surface(
        color = colors.card,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(88.dp)
            .fillMaxHeight()
            .testTag("floating_navigation_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = LedgerSpace.lg)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(LedgerSpace.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            destinations.forEach { destination ->
                val selected = destination == current
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = interaction,
                            indication = ripple(color = colors.green),
                            onClick = { if (!selected) onSelect(destination) },
                        )
                        .testTag("nav_tab_${destination.route}"),
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(3.dp)
                                .height(36.dp)
                                .background(colors.green),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(horizontal = LedgerSpace.xs, vertical = LedgerSpace.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            tint = if (selected) colors.green else colors.inkMuted,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        NavLabel(
                            text = destination.label(language),
                            selected = selected,
                            color = if (selected) colors.ink else colors.inkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavLabel(
    text: String,
    selected: Boolean,
    color: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = text,
        style = LedgerType.navLabel,
        color = color,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
