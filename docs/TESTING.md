# Testing

| Command | Coverage |
| --- | --- |
| `assembleDebug` | Debug APK and Android packaging |
| `testDebugUnitTest` | Centavo parsing, reconciliation, transfer exclusion, filters, month boundaries, budgets, allocations, recurrence, backup validation, and CSV escaping |
| `lintDebug` | Android static analysis |
| `assembleDebugAndroidTest` | Android test APK build |
| `connectedDebugAndroidTest` | Room CRUD and persistence, recurrence concurrency, restore integrity, exports, PIN verification, and Compose navigation with a transaction entry |

The Room database starts at version 1. The instrumentation suite creates and reopens a real SQLite file. Add a migration fixture audit with the first schema upgrade.

Before distributing a production build, check physical-device biometrics, external file picker paths, reminder delivery under power restrictions, accessibility with TalkBack and larger fonts, and performance under a large ledger. Record actual command results in [NEXT_SESSION.md](../NEXT_SESSION.md).
