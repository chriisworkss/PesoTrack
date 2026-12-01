# PesoTrack

PesoTrack is an offline-first personal expense tracker and budget planner for Android. It uses Philippine pesos and runs without an account, ads, subscription, or a network connection.

## What you can do

- Check or hide dashboard amounts and open transaction editors from quick actions.
- Use date-grouped transactions, monthly budget statuses, and date-range spending charts.
- Follow an optional setup checklist on a fresh installation.

- Record income, expenses, and transfers, then search, filter, edit, or undo a deletion.
- Manage cash, GCash, Maya, bank, savings, and other wallets with opening balances, icons, colors, and history.
- Set overall or category limits for monthly and custom date ranges, and track spending, overspending, and daily allowance.
- Track savings goals and contributions, manage bills and recurring income, and review financial activity in charts and a calendar.
- Export transaction CSVs and monthly PDFs, and make or restore versioned local backups.
- Choose light, dark, or system appearance, customize date and currency preferences, and optionally secure the app with a PIN and Android biometrics.

## Screenshots

The Android 16 emulator screenshots use a synthetic ledger.

<p>
  <img src="docs/screenshots/home-light.png" alt="PesoTrack dashboard in light mode" width="225">
  <img src="docs/screenshots/home-dark.png" alt="PesoTrack dashboard in dark mode" width="225">
  <img src="docs/screenshots/transactions-dark.png" alt="Transactions grouped by date with category icons" width="225">
</p>
<p>
  <img src="docs/screenshots/budgets-dark.png" alt="Monthly budget overview and category limits" width="225">
  <img src="docs/screenshots/insights-dark.png" alt="Spending trend and category donut chart" width="225">
  <img src="docs/screenshots/more-dark.png" alt="Grouped settings and ledger navigation" width="225">
</p>


## Install and build

PesoTrack supports Android 8.0 and later. Install the APK from the matching [GitHub Releases](https://github.com/chriisworkss/PesoTrack/releases) page. The v0.2.0 release APK updates the debug-signed v0.1.0 release in place. The Android installer matches the signing certificate of an installed copy. For development, use JDK 21, Android SDK Platform 36, and Build Tools 36.0.0. Set the SDK path in an ignored `local.properties` file or through Android Studio.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Linux and macOS, use `./gradlew`. A debug build is suitable for installation and testing. See [release instructions](docs/RELEASE.md) for signing and distribution.

## Architecture and privacy

Kotlin, Jetpack Compose and Material 3 render a Navigation Compose UI. An Android ViewModel exposes local ledger and settings flows. Room and SQLite store financial records, DataStore keeps preferences, and WorkManager handles scheduled activity. Monetary amounts are integer centavos. See [architecture](ARCHITECTURE.md) and [privacy](PRIVACY.md).

The next priorities are physical-device QA, accessibility review, and performance testing with large ledgers. See the [roadmap](ROADMAP.md) and [next session handoff](NEXT_SESSION.md). Future [grocery integration](docs/GROCERY_INTEGRATION.md) has a private/public data boundary and a catalog interface.
