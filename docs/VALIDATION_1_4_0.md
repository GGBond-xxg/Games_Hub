# v1.4.0 validation

Version: `1.4.0` / `versionCode 142`. Package: `com.bond.md3elauncher`.

## Scope

- Main-space Android game detection uses Android game metadata, a scan icon before the clock,
  and a batch selection dialog with individual selection, select all/none and cancel.
- Android-only hidden space uses persisted membership, shared settings and artwork, and
  independent library ordering. Main-space app sources exclude hidden members; original tags,
  favorites and recent data remain available when an app is restored. ROMs stay in the main space.
- Main-space Logo/L1 five-press entry requires adjacent gaps of at most one second. Hidden
  Logo/L1 is inert, while the circular Back icon returns immediately to main.
- Hidden header: Logo, Back icon and add icon on the left; status and R1 on the right. Hidden
  app management has no game detection, and its membership action labels are Hide/Restore.
- Existing launch, favorite, reorder, preview and four-column grid behavior is retained.

## Checks

- Gradle wrapper: `clean assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest`.
- Unit results: 77 tests, zero failures/errors, two optional live API tests skipped without a key.
- Connected phone: 32 tests passed across hidden-space UI, isolated persistence/backup,
  main-space detection and brand navigation. Tablet density 320: 13 hidden-space UI and
  persistence tests passed; original density 560 was restored. UI tests cover M3, Glass and MIUIX.
- All 659 translation keys are synchronized across English, Simplified and Traditional Chinese.
  The advisory hardcoded-text check has no reports in changed active UI files.
- Build warnings remain for compile SDK 37.2 with AGP 9.2 and existing deprecated APIs.

## Distribution

- Both ARM64 and ARM32 release APKs retain the existing application ID and signing identity.
- Asset names follow the in-app updater contract: `GameHub-v1.4.0-arm64.apk` and
  `GameHub-v1.4.0-arm32.apk`, with SHA-256 checksums in `SHA256SUMS.txt`.
- The version code increases from 141 to 142 so existing installations can update in place.
- The same-signature ARM64 release was installed over the device installation; installed package
  reports version 1.4.0 / 142. Final release UI was inspected on the connected phone.
- The test package was uninstalled and generated device QA screenshots were removed; application
  data, settings and installed games were preserved.
