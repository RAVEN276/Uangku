<div align="center">
  <br />
  <img src="https://raw.githubusercontent.com/google/material-design-icons/master/png/action/account_balance_wallet/materialicons/48dp/2x/baseline_account_balance_wallet_black_48dp.png" width="96" height="96" alt="Uangku Logo" />

  # Uangku: Personal Finance Manager for Android
  ### Offline-first multi-account ledger with notification review, receipt OCR, and on-device forecasting

  [![Version](https://img.shields.io/badge/version-3.0.0--dev-2438A6.svg?style=for-the-badge)](https://github.com/RAVEN276/Uangku)
  [![Platform](https://img.shields.io/badge/platform-Android_7.0+-blue.svg?style=for-the-badge)](https://developer.android.com)
  [![Architecture](https://img.shields.io/badge/architecture-MVVM_%2B_Compose-slate.svg?style=for-the-badge)](https://developer.android.com/jetpack/compose)
</div>

---

## Status of version 3.0

Version 3.0 (`3.0.0-dev`, `versionCode 300`) is a complete rewrite in the cobalt-yellow-ink visual language (`DESIGN.md`, `docs/v3-alur.md`). All screens, local font integration, cleanup, and R8/APK optimization passes are complete in the codebase.

| Area | State |
| :--- | :--- |
| Data model v3 and Room schema v4 (`accounts`, `transfers`, `pending_events`, `isConfirmed`) | Done, migrations 2 to 3 and 3 to 4 tested |
| Design tokens (light and dark, cobalt-yellow-ink, `dynamicColor` off by default), `LedgerCard`, `LedgerHeaderBand`, `LedgerBoard`, `LedgerPrimaryButton`, `LedgerSecondaryButton`, `LedgerChip`, `AmountText`, `LedgerRow`, `LedgerDatePicker`, `LedgerIcons` | Done, covered by contrast, motion, and component tests |
| Fonts (`big_shoulders.ttf` variable font for display on API 26+ with `plus_jakarta_sans.ttf` API 24-25 fallback; `atkinson_hyperlegible_next.ttf` for body and `tnum` list numerals) | Done; `big_shoulders.ttf` does not include `tnum` in `GSUB` |
| Onboarding (3-step flow), PIN/biometric lock screen, device-language sync | Done, covered by unit and Robolectric tests |
| Beranda, Catat sheet (expense, income, transfer), and Buku (day groups, search, filter, edit, delete with Undo) | Done, covered by unit and Robolectric tests |
| Dompet (accounts, unconfirmed badge, negative balance warning, balance reconciliation, manual transfers) | Done, covered by unit and Robolectric tests |
| Perlu dicek (`ReviewScreen`) and 3-way notification decision engine + `TransferMatcher` | Done, covered by unit and Robolectric tests |
| Rencana (budgets, savings goals, recurring bills with local reminders), Laporan, Pengaturan | Done, covered by unit and Robolectric tests |
| Receipt OCR scanner (updated cobalt-yellow-ink UI, bundled offline ML Kit model) | Done, covered by unit and Robolectric tests |
| Legacy v2 cleanup (removed challenges, badges, unused v2 files, `ExpressiveComponents.kt`, `ExpressiveShapeTokens`, unused PNGs, and legacy backup methods in `FinanceViewModel.kt`) | Removed in this workspace; verify GitHub sync if deleted files remain on `main` |
| Explicit `Loading`/`Failed` states with Retry (all data screens) and `fontScale = 2f` / `w600dp` / wide Robolectric tests | Done, covered in test suite |
| Full JSON backup v3 (`FullBackupCodec`: all Room tables including `isConfirmed` and `pending_events`, plus app settings and both notification toggles; excludes PIN credentials; clears stale goal/bill prefs on every restore including v1/v2) | Done, backward compatible with v1/v2 |
| Local notifications for auto-recorded transactions, transfer replacement, and "Perlu dicek" queue (`TransactionNotifier`, separate `"Catatan otomatis"` channel, `VISIBILITY_PRIVATE`, Settings toggles, Android 13+ permission request on enable) | Done |
| APK size, unused resource, and R8 optimization (`LedgerIcons`, `localeFilters`, `useLegacyPackaging = true`, `isCrunchPngs = true`, removed unused `inter.ttf`/`ic_wallet_logo.png`/`ic_wallet_source.png`, tightened `app/proguard-rules.pro`, `flowOn(Dispatchers.Default)`) | Done; `minifyReleaseWithR8` reduced `classes.dex` from `4,252,608` to `4,022,100` bytes (`-5.4%`) on 2026-12-22 |
| Signed release AAB/APK, runtime QA of R8 release build, real device/emulator QA (including `Big Shoulders` visual balance and API 24-25 fallback), Roborazzi PNG recording, TalkBack, keyboard overlap, Remove Animations, live bank notifications, JSON picker round-trip on device | Not run |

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

The UI follows a cobalt-yellow-ink visual language in both light and dark themes (`dynamicColor` defaults to `false`). Read `DESIGN.md` for palette, contrast ratios, typography, radii, and motion springs, and `docs/v3-alur.md` for screen flows.

Key visual and product rules:

- Palette: cobalt (`#2438A6` header and primary actions in light; high-contrast `#9DADF5` accent in dark with cobalt header band), yellow (`#F4B81E` for attention and **Perlu dicek**, always paired with dark ink text), ink (`#12182B` light / `#F3F2EC` dark) for `2dp` borders and one hard-offset shadow per screen, green for income, and red for over-budget or destructive states.
- Typography: bundled local variable font `Big Shoulders` (`res/font/big_shoulders.ttf`, `wght` `700`/`800`/`900` with `opsz` `32`/`48`/`60` on API 26+, `plus_jakarta_sans.ttf` fallback on API 24-25) for display titles and hero balances, paired with `Atkinson Hyperlegible Next` (`res/font/atkinson_hyperlegible_next.ttf`, supports OpenType `tnum`) for body text, labels, and list numerals.
- Indonesian copy is formal and addresses the user as **Anda**.
- Savings challenges and badges from v2 are removed; historical `INCOME` rows created in v2 are left untouched.
- Accounts discovered from notifications are created automatically as unconfirmed until the user approves them.
- Bento cards, gradients, decorative blur, and 32.dp rounding from v2 are retired.
- Destructive actions offer a short Undo (**Batalkan**) window instead of blocking confirmation dialogs.

## Key features

### Bank and e-wallet notification reader
- Reads only an allowlist of Indonesian bank and e-wallet apps: BCA (myBCA, BCA mobile), Mandiri (Livin'), BNI (Mobile, wondr), BRI (BRImo), BSI, CIMB Niaga, Bank Jago, SeaBank, blu by BCA, Neobank, Jenius, Allo Bank, Permata, Danamon, OCBC, Bank Mega, GoPay, OVO, DANA, ShopeePay, and LinkAja.
- Classifies incoming alerts into three outcomes: auto-record, **Perlu dicek** (needs review), or dismiss (OTP, promotions, balance-only notices).
- Matches outgoing and incoming alerts as transfers with `TransferMatcher` and deduplicates repeated events.
- Keeps dismissed alerts recoverable for 7 days.
- Posts local notifications via `TransactionNotifier` on a separate `"Catatan otomatis"` channel (Indonesian/English, user currency) after database writes succeed for auto-recorded income, expense, and transfers (cancelling matched income/expense alerts so only one transfer alert appears), plus a single fixed-ID alert for **Perlu dicek** (counting `OPEN` events and unconfirmed accounts, silent on decrease, cancelled when empty). Auto-record alerts use `VISIBILITY_PRIVATE` with lockscreen versions hiding amounts and account names; **Perlu dicek** alerts never show amounts, account names, or raw notification text. Manual entries, duplicates, and dismissed alerts never trigger notifications. Both toggles default to on in Settings (requesting `POST_NOTIFICATIONS` on Android 13+ when turned on) and are included in JSON backup v3.

### Receipt OCR
Google ML Kit Text Recognition runs completely offline using the bundled model. Receipt images are never uploaded.

### Budgets, savings targets, and recurring bills
Category and daily budgets with numeric remaining indicators, savings targets, and recurring bill reminders with local notifications.

### Reports and forecasting
Monthly breakdown, 4-month comparisons, dominant categories, 7-day local forecast (Holt's Double Exponential Smoothing), and 0 to 100 health score. Transfers are excluded from income and expense totals.

### Export and backup
- Multi-page PDF statements, Excel-ready CSV, and full JSON backup (format 3 via `FullBackupCodec` covering all Room tables including `accounts.isConfirmed` and `pending_events`, plus app settings such as nickname, onboarding state, dark theme, dynamic color, language, currency, USD rate, notification listener toggle, auto-record/review notification toggles, muted packages, goal-to-account links, goal target dates, and goal/bill reminder toggles; formats 1 and 2 still restore).
- JSON restore validates the whole file before replacing data in a single database transaction, clears stale goal/bill preference keys on every successful restore (including v1 and v2 backups without `settings`), updates live app preferences immediately, and refreshes the **Perlu dicek** notification count. Screen-lock credentials (PIN hash/salt, lockout counters, and biometric toggle) are intentionally excluded so backup files in Downloads never expose a 4-digit PIN hash.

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

- Replaced `material-icons-extended` with lazy-cached vector icons in `LedgerIcons.kt`, and removed unused v2 files (`DashboardScreen.kt`, `TransactionsScreen.kt`, `LockerSpeedDialMenu.kt`, `ExpressiveComponents.kt`).
- Removed unused resources: `res/font/inter.ttf` (`66,592` bytes raw), `res/drawable/ic_wallet_logo.png` (`397` bytes), and `res/drawable/ic_wallet_source.png` (`397` bytes).
- Added `localeFilters += listOf("en", "id", "in")`, keeping `resources.arsc` at `162,528` bytes (`0.16 MiB`).
- Enabled R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), and PNG crunching (`isCrunchPngs = true`) for `release` builds. Tightened `app/proguard-rules.pro` to rely on official consumer rules shipped by Room, Biometric `1.1.0`, and ML Kit `16.0.1` instead of broad `-keep ... { *; }` directives.
- Moved derived flow calculations in `FinanceViewModel.kt`, `BookViewModel.kt`, and `PlanViewModel.kt` off the main thread via `flowOn(Dispatchers.Default)`, reused `Calendar` instances during filtering, and avoided calling `extractDueDay` twice per bill.

Measured sizes on **2026-12-22** (after cobalt-yellow-ink rewrite, `big_shoulders.ttf` variable font, unused resource cleanup, and tightened `proguard-rules.pro`):

| Metric | Value |
| :--- | :--- |
| Release R8 `classes.dex` (`minifyReleaseWithR8`, before ProGuard cleanup) | `4,252,608` bytes (`1` dex) |
| Release R8 `classes.dex` (`minifyReleaseWithR8`, after ProGuard cleanup) | `4,022,100` bytes (`1` dex, `-230,508` bytes / `-5.4%`) |
| Universal debug APK (`assembleDebug`, after cleanup) | `32,874,586` bytes (before cleanup: `32,874,890` bytes; incremental `compile_applet` APK: `33,171,044` bytes) |
| Debug APK payload (compressed / raw) | `32,299,669` bytes / `75,172,929` bytes |
| Debug `classes*.dex` (compressed / raw) | `12,062,328` bytes / `31,656,428` bytes |
| Native `.so` across 4 ABIs (compressed / raw) | `18,354,971` bytes / `41,071,052` bytes |
| `resources.arsc` | `162,528` bytes |
| `res/font/` total (compressed / raw) | `186,682` bytes / `380,860` bytes (`big_shoulders.ttf`, `atkinson_hyperlegible_next.ttf`, `plus_jakarta_sans.ttf`) |

The remaining size in the universal debug APK comes mainly from the bundled offline ML Kit OCR native library (`libmlkit_google_ocr_pipeline.so`, `18.35 MiB` compressed across 4 ABIs: `x86` `4.85 MiB`, `x86_64` `4.67 MiB`, `arm64-v8a` `4.48 MiB`, `armeabi-v7a` `3.51 MiB`) and unminified debug bytecode. `abiFilters` is intentionally left open so `x86_64` emulators continue to run; distributing a **release Android App Bundle (AAB)** through Google Play delivers only one ABI per device.

## Technical specifications

| Component | Stack |
| :--- | :--- |
| Language | Kotlin 2.2.10 (Coroutines and Flow) |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3 |
| Fonts | Local offline TTF: `big_shoulders.ttf` (variable, API 26+), `plus_jakarta_sans.ttf` (API 24-25 fallback), `atkinson_hyperlegible_next.ttf` (`tnum`) |
| Architecture | MVVM, Repository, `StateFlow` |
| Storage | Room 2.7.0 (KSP, schema exported to `app/schemas`, database version 4) and SharedPreferences |
| Vision | Google ML Kit Text Recognition 16.0.1 (bundled offline model) |
| Security | AndroidX Biometric 1.1.0, salted PBKDF2 PIN hash with lockout |
| Testing | JUnit 4.13.2, Kotlin Coroutines Test 1.10.2, Robolectric 4.16.1, Roborazzi 1.59.0 |
| Build | AGP 9.1.1, Gradle 9.3.1, KSP 2.3.5, JDK 21 |
| Android | Compile SDK 36.1, target SDK 36, minimum SDK 24 (Android 7.0) |

## Build and verification

Requirements: JDK 21, Android SDK 36.1, and `debug.keystore` in the project root for debug signing. For signed release builds, set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (defaults to `my-upload-key.jks` at the project root).

```bash
./gradlew :app:compileDebugKotlin     # compile
./gradlew :app:testDebugUnitTest      # unit and Robolectric tests
./gradlew :app:assembleDebug          # universal debug APK
./gradlew :app:bundleRelease          # release AAB (requires release keystore)
```

Last run on **2026-12-22** (after cobalt-yellow-ink theme rewrite across all screens, `big_shoulders.ttf` integration, unused resource removal, and `proguard-rules.pro` cleanup):
- `./gradlew :app:testDebugUnitTest --console=plain`: **191 / 191** passed across `29` suites (`0` failed, `0` errors, `0` skipped), read from `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- `compile_applet`: `Build succeeded - the applet is compiled`.
- `./gradlew :app:compileDebugKotlin --rerun-tasks --console=plain`: no Kotlin compiler errors or warnings. Note: KSP2 (`2.3.5`) logs a harmless headless `AWT-EventQueue-0 NullPointerException` (`FileDocumentManager.getInstance`) during build; plugin versions were left unchanged for compatibility.
- Merged debug manifest check: no `android.permission.INTERNET` entry (`NO_INTERNET_IN_MERGED_MANIFEST`).
- `./gradlew :app:minifyReleaseWithR8 --console=plain`: `1` `classes.dex` at `4,022,100` bytes (down from `4,252,608` bytes before ProGuard cleanup).

Not run in this build environment: signed release AAB/APK (requires `my-upload-key.jks` and signing env vars), runtime testing of the R8-minified release build (ML Kit OCR, BiometricPrompt, Room), real device/emulator rendering and performance (including visual sizing of condensed `Big Shoulders` at `28sp`/`38sp` and the API 24-25 fallback), Roborazzi PNG recording (`finalizeTestRoborazziDebug SKIPPED`), TalkBack, soft keyboard overlap, system *Remove animations* toggle, live bank notification delivery, and Android file-picker JSON export/import on a physical device.

## Changelog

### 3.0.0-dev (current)

- Rewrote the visual theme across all screens and shared components to the **cobalt-yellow-ink** design language (`LedgerCard`, `LedgerHeaderBand`, `LedgerBoard`, `LedgerPrimaryButton`, `LedgerSecondaryButton`, `LedgerChip`, `LedgerStatusCard`, cobalt switches, `2dp` ink borders, hard offset shadow on one primary element per screen, styled `Snackbar`, and `BasicAlertDialog` wrappers): Beranda, Buku, Rencana, Dompet, Perlu dicek, Onboarding, Laporan, Pengaturan (and dialogs), Layar Kunci, and Pindai Struk. Light and dark themes both ship; `dynamicColor` defaults to `false`.
- Integrated the uploaded variable font `BigShoulders-VariableFont_opsz,wght.ttf` as `app/src/main/res/font/big_shoulders.ttf` with `FontVariation.Settings` (`wght` `700`/`800`/`900` and `opsz` `32`/`48`/`60`) on API 26+, keeping `plus_jakarta_sans.ttf` as the API 24-25 fallback and `atkinson_hyperlegible_next.ttf` for body text and `tnum` list numerals.
- Removed unused resources (`res/font/inter.ttf`, `res/drawable/ic_wallet_logo.png`, `res/drawable/ic_wallet_source.png`) and unused `Surface` import in `SettingsScreen.kt`.
- Tightened `app/proguard-rules.pro` by removing redundant broad `{ *; }` rules that duplicated Room, Biometric `1.1.0`, and ML Kit `16.0.1` consumer rules, reducing R8 release `classes.dex` from `4,252,608` to `4,022,100` bytes (`-5.4%`).
- Room database version 4 with `MIGRATION_3_4` adding `isConfirmed` on `accounts`. Unconfirmed notification-created accounts are excluded from total balance until confirmed.
- Upgraded JSON backup/restore to format 3 (`FullBackupCodec` + `SettingsViewModel`): exports and restores all Room tables (including `isConfirmed` and `pending_events`) plus app settings, goal links, and reminder toggles while keeping PIN credentials strictly on the device; backward compatible with v1 and v2.
- Added 3-way notification classifier (`NotificationDecisionEngine`), `TransferMatcher` (5-minute window, up to Rp10.000 fee difference), `ReviewScreen` (**Perlu dicek**), and 7-day recoverable dismissed alerts.
- Added device default language support (`AppLanguage.MODE_SYSTEM`, **Follow device** / **Ikuti perangkat**) and Material date pickers across date inputs.
- Added explicit `Loading` and `Failed` states (with cause and Retry action) via `HomeViewModel`, `WalletViewModel`, `ReviewViewModel.state`, and `LedgerStatusCard`, matching `BookScreen`, `BudgetScreen`, and `ReportScreen`.
- Removed legacy v2 saving challenges and badges (preserving historical `INCOME` transaction rows), deleted unused v2 files (`DashboardScreen.kt`, `TransactionsScreen.kt`, `LockerSpeedDialMenu.kt`, `ExpressiveComponents.kt`), removed unused `ExpressiveShapeTokens`, and deleted unused PNGs in `public/assets/aistudio/`.
- Added local notifications (`TransactionNotifier`) on a separate `"Catatan otomatis"` channel for auto-recorded income, expense, and transfer replacements (with `VISIBILITY_PRIVATE` lockscreen privacy) and a single fixed-ID alert for **Perlu dicek** (`OPEN` events + unconfirmed accounts, silent on decrease, cancelled when empty).
- Fixed `SettingsViewModel.importFullBackupJson` so stale goal/bill preference keys are cleared on every successful restore, including v1/v2 backups without `settings`.
- Removed unused legacy backup JSON methods from `FinanceViewModel.kt`.
- Verified **191 / 191** passing unit and Robolectric tests across `29` suites on 2026-12-22.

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
