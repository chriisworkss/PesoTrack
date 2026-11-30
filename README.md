# PesoTrack

PesoTrack is an offline-first personal expense tracker and budget planner for Android. It uses Philippine pesos and runs without an account, ads, subscription, or a network connection.

## What you can do

- Record income, expenses, and transfers, then search, filter, edit, or undo a deletion.
- Manage cash, GCash, Maya, bank, savings, and other wallets with opening balances, icons, colors, and history.
- Set overall or category limits for monthly and custom date ranges, and track spending, overspending, and daily allowance.
- Track savings goals and contributions, manage bills and recurring income, and review financial activity in charts and a calendar.
- Export transaction CSVs and monthly PDFs, and make or restore versioned local backups.
- Choose light, dark, or system appearance, customize date and currency preferences, and optionally secure the app with a PIN and Android biometrics.

## Screenshots

Dashboard screenshots from an Android 16 emulator showing synthetic test data in light and dark mode.

<p>
  <img src="docs/screenshots/home-light.png" alt="PesoTrack light dashboard with wallet balance and monthly spending" width="260">
  <img src="docs/screenshots/home-dark.png" alt="PesoTrack dark dashboard with wallet balance and monthly spending" width="260">
</p>


## Install and build

PesoTrack supports Android 8.0 and later. For development, use JDK 21, Android SDK Platform 36, and Build Tools 36.0.0. Set the SDK path in an ignored `local.properties` file or through Android Studio.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Linux and macOS, use `./gradlew`. A debug build is suitable for installation and testing. See [release instructions](docs/RELEASE.md) for signing and distribution.

## Architecture and privacy

Kotlin, Jetpack Compose and Material 3 render a Navigation Compose UI. An Android ViewModel exposes local ledger and settings flows. Room and SQLite store financial records, DataStore keeps preferences, and WorkManager handles scheduled activity. Monetary amounts are integer centavos. See [architecture](ARCHITECTURE.md) and [privacy](PRIVACY.md).

The next priorities are physical-device QA, accessibility review, and performance testing with large ledgers. See the [roadmap](ROADMAP.md) and [next session handoff](NEXT_SESSION.md). Future [grocery integration](docs/GROCERY_INTEGRATION.md) has a private/public data boundary and a catalog interface.
