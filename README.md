<div align="center">
  <br />
  <img src="https://raw.githubusercontent.com/google/material-design-icons/master/png/action/account_balance_wallet/materialicons/48dp/2x/baseline_account_balance_wallet_black_48dp.png" width="96" height="96" alt="Uangku Logo" />

  # Uangku: Personal Finance Manager for Android
  ### Offline-first ledger for several accounts, with notification reading and on-device forecasting

  [![Version](https://img.shields.io/badge/version-3.0.0--dev-156A46.svg?style=for-the-badge)](https://github.com/RAVEN276/Uangku)
  [![Platform](https://img.shields.io/badge/platform-Android_7.0+-blue.svg?style=for-the-badge)](https://developer.android.com)
  [![Architecture](https://img.shields.io/badge/architecture-MVVM_%2B_Compose-slate.svg?style=for-the-badge)](https://developer.android.com/jetpack/compose)
</div>

---

## Status of version 3.0

Version 3.0 is a ground-up rewrite and is **not released yet**. The branch `v3` holds the work in progress. The table says what exists today.

| Area | State |
| :--- | :--- |
| Data model v3 (accounts, transfers, pending events, migration 2 to 3) | Done, covered by unit tests |
| Backup format 2 (accounts, transfers) and restore of format 1 | Done |
| Design direction (`DESIGN.md`) and flows (`docs/v3-alur.md`) | Written, awaiting build |
| Design tokens (light and dark), `AmountText`, `LedgerRow`, navigation shell, Dompet screen | Done, covered by unit and screenshot tests |
| Beranda and the Catat sheet (expense, income, transfer between own accounts) | Done, covered by unit and screenshot tests; not run on a device |
| Buku (entries by day, search, filters, edit, delete with Undo) | Done, covered by unit and screenshot tests; not run on a device |
| Rencana (budgets, savings goals held in their own accounts, recurring bills) | Done, covered by unit, database, and screenshot tests; not run on a device |
| Reports screen (4-month comparison, 7-day forecast) and receipt scanning | Not reachable for now, see below |
| Notification classifier rework (income, expense, transfer, promo) | Waiting for real notification samples |
| Device and TalkBack testing | Not done |

Until it is rebuilt, Pengaturan is still the v2.2.5 screen running on the v3 data model, inside the new navigation shell. Beranda, Buku, Rencana, and Dompet are new.

Rebuilding Beranda and Buku removed the only entry points to four v2.2.5 features: receipt scanning, the 4-month comparison, the 7-day forecast with health score, and the budget alert banner. Their code is still in the project. They return with the reports screen.

## What Uangku does

Uangku keeps a cash ledger on your phone. Records are stored locally in Room, and every calculation runs on the device. The app contains no network code and does not request the `INTERNET` permission.

- Records income and expense by hand, from receipts (on-device OCR), or from bank and e-wallet notifications.
- Keeps one balance per account (cash, bank, e-wallet) and a total across them.
- Treats a move between your own accounts (for example ShopeePay to BCA) as a transfer, not as an expense plus an income.
- Tracks monthly totals, category budgets, savings targets, and recurring bills.
- Projects the next 7 days of spending with Holt's Double Exponential Smoothing and gives a 0 to 100 health score, both computed locally.
- Exports PDF statements, CSV, and a full JSON backup.

## Direction for 3.0

The look follows a cash-book idea: a dotted leader joins each description to its amount, amounts are right-aligned with tabular numerals, and the palette is paper, ink, and one green. Read `DESIGN.md` for the palette, type, radii, and motion, and `docs/v3-alur.md` for the screens.

Decisions already made by the owner:

- Indonesian copy is formal and addresses the user as "Anda".
- Savings challenges and badges are removed from 3.0.
- An account that first appears in a notification is created automatically and then confirmed by the user.
- A balance may go negative. The app shows a warning in text instead of blocking the entry.
- Bento cards, decorative glass, and 32.dp rounding from v2 are retired.

## Features from v2.2.5

Receipt OCR and the reports below have no entry point in the current build.

### Monthly tracking and 4-month comparison
Totals for the active calendar month recalculate and reset when a new month starts. The income and expense cards open a 4-month breakdown with averages, peak months, dominant categories, and charts.

### Bank and e-wallet notification reader
- Reads only an allowlist of Indonesian bank and e-wallet apps: BCA (myBCA, BCA mobile), Mandiri (Livin'), BNI (Mobile, wondr), BRI (BRImo), BSI, CIMB Niaga, Bank Jago, SeaBank, blu by BCA, Neobank, Jenius, Allo Bank, Permata, Danamon, OCBC, Bank Mega, GoPay, OVO, DANA, ShopeePay, and LinkAja.
- Skips ongoing and stale notifications, OTP and security alerts, promotions, and balance-only notices.
- Requires a currency marker and an action keyword, and drops duplicates within 120 seconds.
- Does not yet separate transfers between your own accounts. That is the main part of the 3.0 detection rework.

### Receipt OCR
Google ML Kit Text Recognition runs on the bundled model. Receipt images are not uploaded.

### Budgets, savings targets, recurring bills
Category and daily budgets with warnings, savings targets, and bill reminders.

### Reports and forecasting
Holt's Double Exponential Smoothing projects 7-day spending. A 0 to 100 health score uses cash reserve ratio, savings rate, and budget adherence. Unusual spending spikes raise a local alert.

### Export and backup
- Multi-page PDF statements, Excel-ready CSV, and JSON backup.
- JSON restore validates the whole file first and then replaces data in a single database transaction, so a broken file changes nothing. The PIN and preferences are not part of the backup.

### PIN and biometric lock
- 4-digit PIN stored as a salted PBKDF2 hash, plus AndroidX Biometric.
- Five wrong attempts start a lockout of 30 seconds that doubles up to 15 minutes.
- The lock protects the screen. It does not encrypt the database.

### Language and currency
Bahasa Indonesia and English, Rupiah and US Dollar with a configurable benchmark rate.

## Privacy and data

- Records stay in the app's private storage. The app uploads nothing.
- The database is not encrypted. The PIN lock only guards the screen.
- Android's system backup (Auto Backup) is turned off (`allowBackup=false`), so app data is not copied to your Google account. Moving to a new phone means exporting a JSON backup and restoring it there.
- A JSON backup file leaves the app only when you export and share it.

## Technical specifications

| Component | Stack |
| :--- | :--- |
| Language | Kotlin 2.2.10 (Coroutines and Flow) |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3 components |
| Architecture | MVVM, Repository, `StateFlow` |
| Storage | Room 2.7.0 (KSP, schema exported to `app/schemas`, database version 4) and SharedPreferences |
| Vision | Google ML Kit Text Recognition 16.0.1 |
| Security | AndroidX Biometric 1.1.0, salted PBKDF2 PIN hash with lockout |
| Testing | JUnit, Kotlin Coroutines Test, Robolectric 4.16.1, Roborazzi 1.59.0 |
| Build | AGP 9.1.1, Gradle 9.9, JDK 21 |
| Android | Compile SDK 36.1, target SDK 36, minimum SDK 24 (Android 7.0) |

## Build and verification

Requirements: JDK 21, Android SDK 36.1 (set `sdk.dir` in `local.properties`), and a `debug.keystore` in the project root for debug signing.

```bash
gradle :app:compileDebugKotlin     # compile
gradle :app:testDebugUnitTest      # unit and Robolectric tests
gradle :app:assembleDebug          # debug APK
```

At the last full run on the `v3` branch, 92 unit and Robolectric tests passed. Nothing has been run on a device or emulator yet.

## Changelog

### 3.0.0 (in development)

- Data model v3: `accounts`, `transfers`, and `pending_events` tables, an `accountId` on every transaction, and a default "Dompet" cash account.
- Migration 2 to 3 keeps existing records, assigns them to the default account, removes the leftover sandbox bank rows, and is tested against the exported v2 schema.
- Balances are computed per account from initial balance, income, expense, and transfers (fee charged to the sender), with a total that skips archived accounts.
- Backup format 2 adds accounts, transfers, and `accountId`. Format 1 files still restore.
- New Beranda, Catat sheet, Buku, Dompet, and Rencana screens.
- A savings goal keeps its money in its own account, so deposits and withdrawals are transfers. Migration 3 to 4 adds `saving_goals.accountId`; older goals offer to create their account.
- Bill reminders skip bills already paid this month and bills that are not monthly.
- Savings challenges and badges are no longer shown.
- Project rules, design direction, and flows rewritten for 3.0 (`AGENTS.md`, `DESIGN.md`, `docs/v3-alur.md`).
- Turned off Android Auto Backup and device-transfer rules, so data leaves the phone only through the JSON export.

### Fixes after 2.2.5 (included in 3.0)

- Added JSON backup export and restore in Settings.
- Removed the simulated "connect bank" flow that injected fake balances and sample transactions. A one-time cleanup deletes leftover sandbox rows from earlier installs.
- PIN is stored as a salted PBKDF2 hash. The `1234` fallback and the PIN display in Settings are gone, and old plain-text PINs migrate on first launch.
- Added a growing lockout after repeated wrong PINs and removed the unused `triggerBiometricUnlock` stub.
- Removed the `INTERNET` permission from the merged manifest.
- Turning the PIN lock on now asks for a PIN first.
- Stopped calling local storage "encrypted".
- Badge icons use Material icons instead of emoji.
- Room exports its schema to `app/schemas`.

### 2.2.5 (November 2026)

- Matte slate and forest green theme, solid surfaces, and corrected light and dark contrast.
- Removed floating action buttons so they no longer cover amounts; creation actions moved into screen headers.
- Fixed swipe-to-edit and swipe-to-delete in Transaction History.
- Hardened the notification listener with a package allowlist, ongoing and stale filtering, OTP, promo, and balance blacklists, and 120-second deduplication.

### 2.2.0

- On-device spending forecasts, 4-month comparison charts, PDF statements, Indonesian and English, Rupiah and Dollar, and a two-step delete confirmation.
