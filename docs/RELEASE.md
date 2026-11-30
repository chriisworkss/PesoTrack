# Release and APKs

Run `assembleDebug` to produce `app/build/outputs/apk/debug/app-debug.apk`. Verify signing and package metadata before distribution. GitHub Actions uploads the debug APK when the verification job succeeds.

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug keys are local to each environment. If an installed build has a different signing certificate, back up its ledger before uninstalling or changing installers.

For a production build, provision a dedicated release key outside the repository and use Android Studio's Generate Signed Bundle / APK flow or a private CI signing configuration. Keep key material and passwords in approved secret storage. Verify the signed artifact with `apksigner verify --verbose`, test a signed upgrade that preserves the ledger, and publish signed artifacts only after release review. No production signing configuration or Play publication is included.
