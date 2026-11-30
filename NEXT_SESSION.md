# Next session

## Current status

PesoTrack 0.1.0 is a native offline Android app. The debug build is ready for initial device testing on Android 8.0 and later.

## Completed features

- Ledger, transaction CRUD and undo, wallet balances and history, category management, and transfer reconciliation.
- Overall and category budgets, savings allocations and contributions, bills, automatic recurring entries, and generic reminders.
- Dashboard, spending analytics, financial calendar, monthly PDF and CSV export, and versioned local backup and restore.
- Light, dark, and system appearance, preference storage, PIN verification, and optional strong biometric unlock.
- Original adaptive icon and splash artwork, Gradle wrapper, GitHub Actions verification, and future grocery catalog boundary.

## Last successful build

- Verified on December 1, 2026, with Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, JDK 21, and Android SDK 36.
- APK: `app/build/outputs/apk/debug/app-debug.apk`
- SHA-256: `d30c256e349ce795b95ea5daa3161dc6d488136c5f8948b77c87e1e28c362aa3`
- Android debug signature and 16 KB ZIP alignment verified with Android Build Tools 36.0.0.
- Last stable source commit: `2da744413ab224197ff80c44fb815edc23651d14`

## Actual test results

- `assembleDebug` and `assembleDebugAndroidTest` passed.
- `testDebugUnitTest` passed all 10 tests.
- `lintDebug` passed with 0 errors and 27 warnings, primarily dependency updates and tooling recommendations.
- The AndroidJUnitRunner suite passed all 7 tests on an AOSP Android 16 (API 36) emulator via ADB, including the Compose flow. The initial Gradle-connected attempt used a Google APIs image that stalled during startup. The AOSP run completed offline.
- A synthetic expense was entered through the UI in airplane mode and verified after force-stopping and relaunching the app.
- Offline budget smoke test verified PHP 84.30 spent against a PHP 100.00 limit, the near-limit indicator, and PHP 15.70 remaining.
- No database upgrade applies to the initial Room schema. A real SQLite file was closed and reopened to verify persistence.

## Known issues and pending features

- Test the POCO F7, actual biometric authentication, external document providers, notifications under power restrictions, and TalkBack.
- Background reminders are best effort. The app lock protects access through the interface. SQLite and exported records use unencrypted local storage.
- The APK uses a debug signing key. Provision a dedicated release key before production distribution.
- Grocery shopping lists, receipt and barcode scanning, and catalog synchronization remain roadmap work. The shipped catalog interface is reference-only.

## Recommended next steps

1. Run the device checklist in [Testing](docs/TESTING.md) and confirm an upgrade preserves the ledger.
2. Profile larger ledgers and move hot filtering and aggregation into SQL as needed.
3. Follow [Release](docs/RELEASE.md) for signing. Use the [grocery architecture](docs/GROCERY_INTEGRATION.md) before adding list capture or public catalog sync.
