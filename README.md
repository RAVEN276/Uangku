<div align="center">
  <br />
  <img src="https://raw.githubusercontent.com/google/material-design-icons/master/png/action/account_balance_wallet/materialicons/48dp/2x/baseline_account_balance_wallet_black_48dp.png" width="96" height="96" alt="Uangku Logo" />

  # Uangku: Personal Finance Manager for Android
  ### Offline-first multi-account ledger with notification review, receipt OCR, and on-device forecasting

  [![Version](https://img.shields.io/badge/version-3.0.0--dev-156A46.svg?style=for-the-badge)](https://github.com/RAVEN276/Uangku)
  [![Platform](https://img.shields.io/badge/platform-Android_7.0+-blue.svg?style=for-the-badge)](https://developer.android.com)
  [![Architecture](https://img.shields.io/badge/architecture-MVVM_%2B_Compose-slate.svg?style=for-the-badge)](https://developer.android.com/jetpack/compose)
</div>

---

## Status of version 3.0

Version 3.0 (`3.0.0-dev`, `versionCode 300`) is a complete rewrite in the cash-book ledger design direction (`DESIGN.md`, `docs/v3-alur.md`). All seven build stages and the size/performance optimization pass are complete on the codebase.

| Area | State |
| :--- | :--- |
| Data model v3 and Room schema v4 (`accounts`, `transfers`, `pending_events`, `isConfirmed`) | Done, migrations 2 to 3 and 3 to 4 tested |
| Design tokens (light and dark), `AmountText`, `LedgerRow`, `LedgerDatePicker`, `LedgerIcons` | Done, covered by contrast, motion, and screenshot tests |
| Onboarding (3-step flow), PIN/biometric lock screen, device-language sync | Done, covered by unit and Robolectric tests |
| Beranda, Catat sheet (expense, income, transfer), and Buku (day groups, search, filter, edit, delete with Undo) | Done, covered by unit and Robolectric tests |
| Dompet (accounts, unconfirmed badge, negative balance warning, balance reconciliation, manual transfers) | Done, covered by unit and Robolectric tests |
| Perlu dicek (`ReviewScreen`) and 3-way notification decision engine + `TransferMatcher` | Done, covered by unit and Robolectric tests |
| Rencana (budgets, savings goals, recurring bills with local reminders), Laporan, Pengaturan | Done, covered by unit and Robolectric tests |
| Receipt OCR scanner (updated v3 UI, bundled offline ML Kit model) | Done, covered by unit and Robolectric tests |
| Legacy v2 cleanup (removed challenges, badges, and unused v2 screens) | Done |
| APK size and runtime optimization (`LedgerIcons`, `localeFilters`, R8 release config, `flowOn(Dispatchers.Default)`) | Done; debug APK verified |
| Signed release AAB build, real device/emulator QA, TalkBack, Remove Animations, live bank notification test | Not yet run |

## What Uangku does

Uangku keeps a cash ledger on your phone. Records are stored locally in Room, and every calculation runs on the device. The app contains no network code and explicitly removes the `INTERNET` permission from the merged manifest.

- Records income and expense manually, from receipt photos (bundled on-device ML Kit OCR), or from bank and e-wallet notifications.
- Keeps a separate balance per account (cash, bank, e-wallet) and a total across confirmed, non-archived accounts.
- Treats a move between your own accounts (for example ShopeePay to BCA) as a transfer rather than an expense plus an income, charging any fee to the sender.
- Routes uncertain notifications to **Perlu dicek** (`pending_events`), matches likely own-account transfers within a 5-minute window (up to Rp10.000 fee difference), and keeps dismissed notifications recoverable for 7 days.
- Automatically creates an unconfirmed account when a new bank or e-wallet app sends a notification, excluding it from the total balance until you confirm it.
- Allows negative balances without blocking entries and shows a plain text warning.
- Uses Material date pickers instead of raw text fields for dates, with contextual notification scheduling where applicable.
- Tracks monthly totals, category budgets, savings targets, and recurring bills with local reminders.
- Projects the next 7 days of spending with Holt's Double Exponential Smoothing and computes a 0 to 100 health score locally.
- Exports multi-page PDF statements, CSV, and JSON backups (format 2, backward compatible with format 1).
- Follows the device language by default (**Follow device** / **Ikuti perangkat**), with manual override for Bahasa Indonesia and English.

## Design direction for 3.0

The UI follows a cash-book ledger layout: dotted leaders join descriptions to right-aligned tabular numerals, and the palette uses paper, ink, and one green accent with a stamp red reserved for warnings and over-budget states. Read `DESIGN.md` for palette, typography, radii, and motion springs, and `docs/v3-alur.md` for screen flows.

Key owner decisions:

- Indonesian copy is formal and addresses the user as **Anda**.
- Savings challenges and badges from v2 are removed; historical `INCOME` rows created in v2 are left untouched.
- Accounts discovered from notifications are created automatically as unconfirmed until the user approves them.
- Bento cards, decorative glass, and 32.dp rounding from v2 are retired.
- Destructive actions offer a short Undo (**Batalkan**) window instead of blocking confirmation dialogs.

## Key features

### Bank and e-wallet notification reader
- Reads only an allowlist of Indonesian bank and e-wallet apps: BCA (myBCA, BCA mobile), Mandiri (Livin'), BNI (Mobile, wondr), BRI (BRImo), BSI, CIMB Niaga, Bank Jago, SeaBank, blu by BCA, Neobank, Jenius, Allo Bank, Permata, Danamon, OCBC, Bank Mega, GoPay, OVO, DANA, ShopeePay, and LinkAja.
- Classifies incoming alerts into three outcomes: auto-record, **Perlu dicek** (needs review), or dismiss (OTP, promotions, balance-only notices).
- Matches outgoing and incoming alerts as transfers with `TransferMatcher` and deduplicates repeated events.
- Keeps dismissed alerts recoverable for 7 days.

### Receipt OCR
Google ML Kit Text Recognition runs completely offline using the bundled model. Receipt images are never uploaded.

### Budgets, savings targets, and recurring bills
Category and daily budgets with numeric remaining indicators, savings targets, and recurring bill reminders with local notifications.

### Reports and forecasting
Monthly breakdown, 4-month comparisons, dominant categories, 7-day local forecast (Holt's Double Exponential Smoothing), and 0 to 100 health score. Transfers are excluded from income and expense totals.

### Export and backup
- Multi-page PDF statements, Excel-ready CSV, and JSON backup (format 2 with accounts, transfers, and `accountId`; format 1 backups still restore).
- JSON restore validates the whole file before replacing data in a single database transaction. PIN and preferences are not included in backups.

### PIN and biometric lock
- 4-digit PIN stored as a salted PBKDF2 hash, plus AndroidX Biometric.
- Five wrong attempts start a lockout of 30 seconds that doubles up to 15 minutes.
- The lock protects access to the app UI. It does not encrypt the database file.

### Language and currency
Follows device locale by default (Bahasa Indonesia or English) with manual selection in Settings. Supports Rupiah (IDR) and US Dollar (USD) with a configurable benchmark rate.

## Privacy and data

- Records stay in the app's private storage on your device. Nothing is uploaded.
- The Room database is **not encrypted**. The PIN lock only guards the screen.
- Android Auto Backup is disabled (`allowBackup="false"`). Moving to a new device requires exporting and restoring a JSON backup.
- No `INTERNET` permission is declared in the merged manifest (`tools:node="remove"`).

## Size and performance notes

Optimizations applied in 3.0.0-dev:

- Replaced `material-icons-extended` with 19 lazy-cached vector icons in `LedgerIcons.kt`, and removed unused v2 screens (`DashboardScreen.kt`, `TransactionsScreen.kt`, `LockerSpeedDialMenu.kt`).
- Added `localeFilters += listOf("en", "id", "in")`, reducing `resources.arsc` from `0.82 MB` to `0.16 MB`.
- Enabled R8 minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) for `release` builds with keep rules in `app/proguard-rules.pro`.
- Moved derived flow calculations (`currentMonthIncome`, `currentMonthExpense`, `accountBalances`, `mlInsights`) off the main thread via `flowOn(Dispatchers.Default)` and reused `Calendar` instances during filtering.

Measured universal **debug** APK comparison:

| Metric | Before | After |
| :--- | :--- | :--- |
| APK file size on disk | `62.68 MB` (`59.78 MiB`) | `32.18 MB` (`30.69 MiB`) |
| Total compressed payload | `59.76 MiB` (`62.66 MB`) | `32.08 MB` (`30.59 MiB`) |
| Total uncompressed payload | `102.81 MiB` | `74.71 MB` (`71.25 MiB`) |
| `classes.dex` (compressed / uncompressed) | `9.93 MiB` / `39.65 MiB` | `6.27 MiB` / `16.50 MiB` |
| Native `.so` (4 ABIs in APK) | `41.07 MB` (stored raw) | `18.35 MB` (compressed via `useLegacyPackaging = true`) |
| `resources.arsc` | `0.82 MiB` | `0.16 MiB` |

The remaining size in the universal debug APK comes from unminified debug bytecode (`11.98 MB` compressed across 12 `.dex` files; shrunk by R8 in `release`) and the bundled offline ML Kit OCR native library (`libmlkit_google_ocr_pipeline.so`, `18.35 MB` compressed across 4 ABIs: `x86_64`, `x86`, `arm64-v8a`, `armeabi-v7a`). It is kept bundled so receipt scanning stays 100% offline without network permission. When distributing a **release Android App Bundle (AAB)**, Google Play delivers only one ABI per device (about `4.69 MB` compressed for `arm64-v8a`, `3.68 MB` for `armeabi-v7a`).

## Technical specifications

| Component | Stack |
| :--- | :--- |
| Language | Kotlin 2.2.10 (Coroutines and Flow) |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3 |
| Architecture | MVVM, Repository, `StateFlow` |
| Storage | Room 2.7.0 (KSP, schema exported to `app/schemas`, database version 4) and SharedPreferences |
| Vision | Google ML Kit Text Recognition 16.0.1 (bundled offline model) |
| Security | AndroidX Biometric 1.1.0, salted PBKDF2 PIN hash with lockout |
| Testing | JUnit 4.13.2, Kotlin Coroutines Test 1.10.2, Robolectric 4.16.1, Roborazzi 1.59.0 |
| Build | AGP 9.1.1, Gradle 9.9, JDK 21 |
| Android | Compile SDK 36.1, target SDK 36, minimum SDK 24 (Android 7.0) |

## Build and verification

Requirements: JDK 21, Android SDK 36.1, and `debug.keystore` in the project root for debug signing. For signed release builds, set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (defaults to `my-upload-key.jks` at the project root).

```bash
./gradlew :app:compileDebugKotlin     # compile
./gradlew :app:testDebugUnitTest      # unit and Robolectric tests
./gradlew :app:assembleDebug          # universal debug APK
./gradlew :app:bundleRelease          # release AAB (requires release keystore)
```

Last verified run: `./gradlew :app:assembleDebug` succeeded and **153 / 153** unit and Robolectric tests passed (0 failures, 0 errors, 0 skipped), covering migrations, balances, notification classification, contrast, motion, date pickers, receipt scanner, language resolution, and all v3 screens.

Not yet verified in this build environment: signed release AAB (R8 output and per-ABI size), real device/emulator rendering and performance, TalkBack, system *Remove animations* toggle, and live bank notification delivery.

## Changelog

### 3.0.0-dev (current)

- Complete v3 cash-book UI across Beranda, Catat, Buku, Dompet, Perlu dicek, Rencana, Laporan, Pengaturan, Onboarding, Lock screen, and Receipt OCR scanner.
- Room database version 4 with `MIGRATION_3_4` adding `isConfirmed` on `accounts`. Unconfirmed notification-created accounts are excluded from total balance until confirmed.
- Added 3-way notification classifier (`NotificationDecisionEngine`), `TransferMatcher` (5-minute window, up to Rp10.000 fee difference), `ReviewScreen` (**Perlu dicek**), and 7-day recoverable dismissed alerts.
- Added device default language support (`AppLanguage.MODE_SYSTEM`, **Follow device** / **Ikuti perangkat**) and Material date pickers across date inputs.
- Removed legacy v2 saving challenges and badges (preserving historical transaction rows) and deleted unused v2 screens (`DashboardScreen.kt`, `TransactionsScreen.kt`, `LockerSpeedDialMenu.kt`).
- Optimized APK size and runtime: replaced `material-icons-extended` with `LedgerIcons.kt`, added `localeFilters` (`en`, `id`, `in`), enabled R8 minification and resource shrinking for `release`, and moved heavy derived Flow computations to `Dispatchers.Default`.
- Reached 153 passing unit and Robolectric tests.

### Earlier v3 foundation work

- Data model v3 (`accounts`, `transfers`, `pending_events`, `accountId` on transactions, default "Dompet" account) and `MIGRATION_2_3`.
- Backup format 2 with backward-compatible restore of format 1.
- Rewritten `AGENTS.md`, `DESIGN.md`, and `docs/v3-alur.md`.
- Disabled Android Auto Backup (`allowBackup="false"`), removed `INTERNET` permission, migrated PIN storage to salted PBKDF2 hash with progressive lockout, and removed simulated bank connection data.

### 2.2.5 (November 2026)

- Matte slate and forest green theme, solid surfaces, and corrected light and dark contrast.
- Removed floating action buttons so they no longer cover amounts.
- Hardened notification listener allowlist, filtering, and 120-second deduplication.

### 2.2.0

- On-device spending forecasts, 4-month comparison charts, PDF statements, Indonesian and English, Rupiah and Dollar, and two-step delete confirmation.
