# Testing

| Command | Coverage |
| --- | --- |
| `assembleDebug` | Debug APK and Android packaging |
| `testDebugUnitTest` | Centavo parsing, reconciliation, transfer exclusion, filters, month boundaries, budgets, allocations, recurrence, backup validation, and CSV escaping |
| `lintDebug` | Android static analysis |
| `assembleDebugAndroidTest` | Android test APK build |
| `connectedDebugAndroidTest` | Room CRUD and persistence, recurrence concurrency, restore integrity, exports, PIN verification, and Compose entry, editors, navigation, and balance privacy |

The Room database starts at version 1. The instrumentation suite creates and reopens a real SQLite file. Add a migration fixture audit with the first schema upgrade.

Before distributing a production build, check physical-device biometrics, external file picker paths, reminder delivery under power restrictions, accessibility with TalkBack and larger fonts, and performance under a large ledger. Record actual command results in [NEXT_SESSION.md](../NEXT_SESSION.md).

## Upgrade and layout checks

On a disposable emulator, install the v0.1.0 GitHub release and enter synthetic transactions and budgets. Install the updated signed APK with `adb install -r`. Confirm that the records still match and setup stays hidden. Use a separate fresh-install fixture to check the first-wallet action and persistent dismissal.

Review light and dark themes, then test a narrow display with larger text. Check that tab labels fit, bottom-sheet buttons remain reachable, and the app header keeps add actions away from the ledger and chart content. Use synthetic records for public screenshots.
