# Privacy

PesoTrack stores financial records in its local Android app sandbox. It requests no internet permission and requires no sign-in. It includes no advertising, analytics collection, bank integration, or automatic financial uploads.

Exports and backups are user-initiated via Android's system file picker. The selected provider may save the output locally or sync it according to that provider's settings. CSVs, PDFs, and JSON backups are unencrypted and can contain financial information. Android cloud backup and device transfer for app data are disabled.

An optional app PIN is verified using a salted PBKDF2-derived value protected by an Android Keystore HMAC key. Five failed attempts temporarily pause PIN verification. An enrolled strong Android biometric can be enabled as an alternative. The app lock protects access through the app interface and blocks screen capture when enabled. Room data uses ordinary SQLite storage inside the Android sandbox.

Notification permission is requested only when the user enables reminders. Reminders can be delayed by Android and omit financial details. The About screen opens the GitHub repository in another app when requested.
