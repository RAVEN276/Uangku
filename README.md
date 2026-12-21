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
| Legacy v2 cleanup (removed challenges, badges, unused v2 screens, `ExpressiveComponents.kt`, `ExpressiveShapeTokens`, and 6 unused PNGs in `public/assets/aistudio/`) | Done in this workspace |
| Explicit `Loading`/`Failed` states with Retry (all data screens) and `fontScale = 2f` / `w600dp` Robolectric tests | Done, verified 2026-12-21 |
| Full JSON backup v3 (`FullBackupCodec`: all Room tables including `isConfirmed` and `pending_events`, plus app settings; excludes PIN credentials) | Done, backward compatible with v1/v2, verified 2026-12-21 |
| APK size and runtime optimization (`LedgerIcons`, `localeFilters`, `useLegacyPackaging = true`, `isCrunchPngs = true` on release, `flowOn(Dispatchers.Default)`) | Applied; debug APK (`32.77 MB` / `31.25 MiB`) and R8 (`1` dex, `4.22 MB` raw) verified 2026-12-21 before backup v3 |
| Signed release AAB/APK, post-backup-v3 `minifyReleaseWithR8`, real device/emulator QA, TalkBack, keyboard overlap, Remove Animations, live bank notifications, JSON picker round-trip on device | Not run |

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
- Exports multi-page PDF statements, CSV, and full JSON backups (format 3 including accounts with `isConfirmed`, notification queue, and app settings; backward compatible with formats 1 and 2; PIN credentials stay on device).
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
- Multi-page PDF statements, Excel-ready CSV, and full JSON backup (format 3 via `FullBackupCodec` covering all Room tables including `accounts.isConfirmed` and `pending_events`, plus app settings such as nickname, onboarding state, dark theme, dynamic color, language, currency, USD rate, notification listener toggle, muted packages, goal-to-account links, goal target dates, and goal/bill reminder toggles; formats 1 and 2 still restore).
- JSON restore validates the whole file before replacing data in a single database transaction and updates live app preferences immediately. Screen-lock credentials (PIN hash/salt, lockout counters, and biometric toggle) are intentionally excluded so backup files in Downloads never expose a 4-digit PIN hash.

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

- Replaced `material-icons-extended` with 19 lazy-cached vector icons in `LedgerIcons.kt`, and removed unused v2 files (`DashboardScreen.kt`, `TransactionsScreen.kt`, `LockerSpeedDialMenu.kt`, `ExpressiveComponents.kt`).
- Added `localeFilters += listOf("en", "id", "in")`, reducing `resources.arsc` from `0.82 MiB` to `0.16 MiB`.
- Enabled R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), and PNG crunching (`isCrunchPngs = true`) for `release` builds with keep rules in `app/proguard-rules.pro`.
- Moved derived flow calculations in `FinanceViewModel.kt`, `BookViewModel.kt`, and `PlanViewModel.kt` off the main thread via `flowOn(Dispatchers.Default)`, reused `Calendar` instances during filtering, and avoided calling `extractDueDay` twice per bill.

Measured universal **debug** APK comparison:

| Metric | Before | After |
| :--- | :--- | :--- |
| APK file size on disk | `62.68 MB` (`59.78 MiB`) | `32.77 MB` (`31.25 MiB`) |
| Total compressed payload | `59.76 MiB` (`62.66 MB`) | `32.08 MB` (`30.59 MiB`) |
| Total uncompressed payload | `102.81 MiB` | `74.71 MB` (`71.25 MiB`) |
| `classes.dex` (compressed / uncompressed) | `9.93 MiB` / `39.65 MiB` | `6.27 MiB` / `16.50 MiB` |
| Native `.so` (4 ABIs in APK) | `41.07 MB` (stored raw) | `18.35 MB` (compressed via `useLegacyPackaging = true`) |
| `resources.arsc` | `0.82 MiB` | `0.16 MiB` |

Note: payload row breakdowns above were measured prior to adding `HomeViewModel`, `WalletViewModel`, and `LedgerStatusCard` (debug APK size on disk updated to `32.77 MB` on 2026-12-21). The remaining size in the universal debug APK comes from unminified debug bytecode (`12.00 MB` compressed / `31.52 MB` raw across 12 `.dex` files; shrunk by R8 in `release` to `1` `.dex` of `4.22 MB` raw) and the bundled offline ML Kit OCR native library (`libmlkit_google_ocr_pipeline.so`, `18.35 MB` compressed across 4 ABIs: `x86_64`, `x86`, `arm64-v8a`, `armeabi-v7a`). It is kept bundled so receipt scanning stays 100% offline without network permission. When distributing a **release Android App Bundle (AAB)**, Google Play delivers only one ABI per device (about `4.69 MB` compressed for `arm64-v8a`, `3.68 MB` for `armeabi-v7a`).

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

Last run on **2026-12-21**:
- `./gradlew :app:testDebugUnitTest --console=plain`: **174 / 174** passed across `26` suites (`0` failed, `0` errors, `0` skipped), including 6 tests for `FullBackupCodec` v3, read from `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- `compile_applet` (debug build after full backup v3): `BUILD SUCCESSFUL`.
- Earlier on 2026-12-21 (before adding `FullBackupCodec` v3): `./gradlew :app:assembleDebug --console=plain` produced `app-debug.apk` at `32,770,289` bytes (`32.77 MB` / `31.25 MiB`), and `./gradlew :app:minifyReleaseWithR8 --console=plain` produced `1` `classes.dex` (`4,215,340` bytes = `4.22 MB` / `4.02 MiB` raw).

Not run in this build environment: signed release AAB/APK (requires `my-upload-key.jks` and signing env vars), `minifyReleaseWithR8` after backup v3, real device/emulator rendering and performance, TalkBack, soft keyboard behavior, system *Remove animations* toggle, live bank notification delivery, and Android file-picker JSON export/import on a physical device.

## Changelog

### 3.0.0-dev (current)

- Complete v3 cash-book UI across Beranda, Catat, Buku, Dompet, Perlu dicek, Rencana, Laporan, Pengaturan, Onboarding, Lock screen, and Receipt OCR scanner.
- Room database version 4 with `MIGRATION_3_4` adding `isConfirmed` on `accounts`. Unconfirmed notification-created accounts are excluded from total balance until confirmed.
- Upgraded JSON backup/restore to format 3 (`FullBackupCodec` + `SettingsViewModel`): exports and restores all Room tables (including `isConfirmed` and `pending_events`) plus app settings, goal links, and reminder toggles while keeping PIN credentials strictly on the device; backward compatible with v1 and v2.
- Added 3-way notification classifier (`NotificationDecisionEngine`), `TransferMatcher` (5-minute window, up to Rp10.000 fee difference), `ReviewScreen` (**Perlu dicek**), and 7-day recoverable dismissed alerts.
- Added device default language support (`AppLanguage.MODE_SYSTEM`, **Follow device** / **Ikuti perangkat**) and Material date pickers across date inputs.
- Added explicit `Loading` and `Failed` states (with cause and Retry action) via `HomeViewModel`, `WalletViewModel`, `ReviewViewModel.state`, and `LedgerStatusCard`, matching `BookScreen`, `BudgetScreen`, and `ReportScreen`.
- Removed legacy v2 saving challenges and badges (preserving historical `INCOME` transaction rows), deleted unused v2 files (`DashboardScreen.kt`, `TransactionsScreen.kt`, `LockerSpeedDialMenu.kt`, `ExpressiveComponents.kt`), removed unused `ExpressiveShapeTokens`, and deleted 6 unused PNGs in `public/assets/aistudio/`.
- Updated bottom navigation and rail to flat Buku Kas style with a `3.dp` indicator bar (`Lead` + `Trail` springs), full day-month-year due dates on recurring bills, and a single-row language selector (`System`/`Sistem`, `Indonesia`, `English`).
- Optimized APK size and runtime: replaced `material-icons-extended` with `LedgerIcons.kt`, added `localeFilters` (`en`, `id`, `in`), enabled `useLegacyPackaging = true`, added R8 minification, resource shrinking, and PNG crunching for `release`, and moved heavy derived Flow computations to `Dispatchers.Default`.
- Reached 174 / 174 passing unit and Robolectric tests on 2026-12-21 (`26` suites), including `fontScale = 2f`, `w600dp`, and `FullBackupCodec` v3 tests.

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
