# PesoTrack development guide

- Keep PesoTrack native Kotlin and Compose. Package is `com.chriisworkss.pesotrack`.
- Treat every monetary amount as integer centavos. Transfers affect wallet balances and are excluded from income, expense, and budget totals.
- Keep user data local. Use Android Storage Access Framework for user-initiated exports and restores. Never commit device data, backups, logs with real financial records, or signing secrets.
- Store and review Room schema JSONs. Add explicit tested migrations when the schema changes. Preserve existing financial records.
- Keep scheduled posting idempotent and transactional. Test retries, month ends, and leap years when changing scheduling.
- Run `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest`. Run `connectedDebugAndroidTest` on a ready device. Record actual results in NEXT_SESSION.md.
- Review staged files before committing. Use conventional commits and normal fast-forward pushes to the configured origin.
- Update ARCHITECTURE.md for material design changes. Update NEXT_SESSION.md with the last verified build, tests, and prioritized remaining work.
