# Next session

## Current release

PesoTrack 0.2.0 is the refreshed native Android test build. The application ID is `com.chriisworkss.pesotrack`, the version code is 2, and Android 8.0 remains the minimum. The packaged APK uses the v0.1.0 GitHub release signing certificate.

## What changed

- Charcoal and cool-light themes, original financial vectors, and a revised launcher and splash.
- A dashboard with a balance mask, compact month control, quick actions, budget status, and spending trend.
- Date-grouped transactions, ranked amount sorting, bottom-sheet editors, and numeric amount inputs.
- Monthly budget overview, date-range Insights, animated charts, and grouped More navigation.
- Optional first-run guidance for setting up a wallet, recording a transaction, and creating a budget.

## Verification

- Built on December 1, 2026, using Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, JDK 21, and SDK 36.
- APK at `app/build/outputs/apk/debug/app-debug.apk`. SHA-256 `bb56cfb542e3854f7bcb448124a3e4417a94824179db2c665ee81f048fd205c4`.
- Android Build Tools verified APK signing and 16 KB ZIP alignment.
- `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest`, and `lintDebug` passed. All 10 JVM tests passed. Lint reported 0 errors and 33 warnings.
- All 9 Android tests passed on the Android 16 emulator through AndroidJUnitRunner before the compact-label adjustment. The final release APK passed the in-place upgrade and compact-layout checks.
- Installed over the released v0.1.0 APK on an AOSP Android 16 emulator with `adb install -r`. Compared every Room table before and after. Schema version 1 and all seeded records matched. The existing install skipped onboarding.
- A fresh install showed setup. The wallet editor recorded the first step as complete, and skipping setup stayed in effect after restarting the app.
- Reviewed light and dark mode with empty and populated synthetic ledgers, at 390 dp and at 320 dp with 135% text scaling. See the [screenshot gallery](README.md#screenshots).
- Last verified source commit `2d56e723748f573980afab280268657c293e39b0`.

## Follow-up

1. Test the [release APK](https://github.com/chriisworkss/PesoTrack/releases/tag/v0.2.0) over a v0.1.0 release installation on POCO F7. Check TalkBack, hardware biometrics, notifications, and document providers.
2. Profile larger ledgers and move hot filtering and aggregation into SQL as needed.
3. Plan the future grocery module with the [grocery architecture](docs/GROCERY_INTEGRATION.md). The shipped catalog interface remains reference-only.

The app lock controls access through the interface. SQLite and exported records are unencrypted. Scheduled reminders depend on Android background execution. Use the GitHub release APK for compatible updates and keep the signing key private.
