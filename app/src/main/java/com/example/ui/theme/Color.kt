package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Palet kobalt-kuning-tinta (DESIGN.md). Nilai permukaan selaras dengan LedgerColors.

// --- Light Mode Roles ---
val EmeraldPrimaryLight = Color(0xFF2438A6)          // Biru kobalt (utama)
val OnEmeraldPrimaryLight = Color(0xFFFFFFFF)
val EmeraldContainerLight = Color(0xFFE4E8F8)        // Biru lembut
val OnEmeraldContainerLight = Color(0xFF12182B)

val WarmAmberSecondaryLight = Color(0xFFF4B81E)      // Kuning sorotan
val OnWarmAmberSecondaryLight = Color(0xFF12182B)
val WarmAmberContainerLight = Color(0xFFFCEFC4)      // Kuning lembut
val OnWarmAmberContainerLight = Color(0xFF12182B)

val WarmTerracottaTertiaryLight = Color(0xFF166534)  // Hijau pemasukan
val OnWarmTerracottaTertiaryLight = Color(0xFFFFFFFF)
val WarmTerracottaContainerLight = Color(0xFFDDF1E5)
val OnWarmTerracottaContainerLight = Color(0xFF12182B)

// --- Light Mode Surfaces ---
val BackgroundLight = Color(0xFFF5F4EF)
val SurfaceLight = Color(0xFFF5F4EF)
val SurfaceDimLight = Color(0xFFEAE8DF)
val SurfaceBrightLight = Color(0xFFFFFFFF)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFEAE8DF)
val SurfaceContainerHighLight = Color(0xFFE4E8F8)
val SurfaceContainerHighestLight = Color(0xFFD6D4CB)
val OnSurfaceLight = Color(0xFF12182B)
val OnSurfaceVariantLight = Color(0xFF474E63)
val OutlineLight = Color(0xFF12182B)
val OutlineVariantLight = Color(0xFFD6D4CB)

// --- Dark Mode Roles ---
val EmeraldPrimaryDark = Color(0xFF9DADF5)           // Biru aksi mode gelap
val OnEmeraldPrimaryDark = Color(0xFF0F1424)
val EmeraldContainerDark = Color(0xFF1E2952)         // Biru lembut gelap (turunan)
val OnEmeraldContainerDark = Color(0xFFF3F2EC)

val WarmAmberSecondaryDark = Color(0xFFF4B81E)       // Kuning sorotan
val OnWarmAmberSecondaryDark = Color(0xFF0F1424)
val WarmAmberContainerDark = Color(0xFF3B2E0D)       // Kuning lembut gelap (turunan)
val OnWarmAmberContainerDark = Color(0xFFF3F2EC)

val WarmCoralTertiaryDark = Color(0xFF6FD08C)        // Hijau pemasukan gelap
val OnWarmCoralTertiaryDark = Color(0xFF0F1424)
val WarmCoralContainerDark = Color(0xFF153423)       // Hijau lembut gelap (turunan)
val OnWarmCoralContainerDark = Color(0xFFF3F2EC)

// --- Dark Mode Surfaces ---
val BackgroundDark = Color(0xFF0F1424)
val SurfaceDark = Color(0xFF0F1424)
val SurfaceDimDark = Color(0xFF0B0F1C)
val SurfaceBrightDark = Color(0xFF202942)
val SurfaceContainerLowestDark = Color(0xFF0F1424)
val SurfaceContainerLowDark = Color(0xFF181F33)
val SurfaceContainerDark = Color(0xFF181F33)
val SurfaceContainerHighDark = Color(0xFF202942)
val SurfaceContainerHighestDark = Color(0xFF2B3450)
val OnSurfaceDark = Color(0xFFF3F2EC)
val OnSurfaceVariantDark = Color(0xFFB4BACB)
val OutlineDark = Color(0xFFF3F2EC)
val OutlineVariantDark = Color(0xFF2B3450)

// --- Financial Semantic Colors ---
val IncomeGreen = Color(0xFF166534)
val IncomeGreenDark = Color(0xFF6FD08C)
val IncomeGreenContainerLight = Color(0xFFDDF1E5)
val IncomeGreenContainerAltLight = Color(0xFFDDF1E5)
val OnIncomeGreenLight = Color(0xFF12182B)
val IncomeGreenContainerDark = Color(0xFF153423)
val IncomeGreenContainerAltDark = Color(0xFF153423)
val OnIncomeGreenDark = Color(0xFFF3F2EC)
val IncomeBorderLight = Color(0xFF166534)
val IncomeBorderDark = Color(0xFF6FD08C)

val ExpenseRose = Color(0xFFB42318)
val ExpenseRoseDark = Color(0xFFFF9C94)
val ExpenseRoseContainerLight = Color(0xFFFBDADA)
val ExpenseRoseContainerAltLight = Color(0xFFFBDADA)
val OnExpenseRoseLight = Color(0xFF12182B)
val ExpenseRoseContainerDark = Color(0xFF401C1D)
val ExpenseRoseContainerAltDark = Color(0xFF401C1D)
val OnExpenseRoseDark = Color(0xFFF3F2EC)
val ExpenseBorderLight = Color(0xFFB42318)
val ExpenseBorderDark = Color(0xFFFF9C94)

val WarningAmberLight = Color(0xFFF4B81E)
val WarningAmberDark = Color(0xFFF4B81E)
val WarningContainerLight = Color(0xFFFCEFC4)
val OnWarningContainerLight = Color(0xFF12182B)
val WarningContainerDark = Color(0xFF3B2E0D)
val OnWarningContainerDark = Color(0xFFF3F2EC)

val AiAccentLight = EmeraldPrimaryLight
val AiAccentDark = EmeraldPrimaryDark
val AiContainerLight = EmeraldContainerLight
val OnAiContainerLight = OnEmeraldContainerLight
val AiContainerDark = EmeraldContainerDark
val OnAiContainerDark = OnEmeraldContainerDark

// Backwards-compatible aliases if referenced elsewhere
val EmeraldPrimary = EmeraldPrimaryLight
val EmeraldPrimaryLightAlias = EmeraldPrimaryLight
val EmeraldSecondary = WarmAmberSecondaryLight
val SurfaceCardDark = SurfaceContainerLowDark
