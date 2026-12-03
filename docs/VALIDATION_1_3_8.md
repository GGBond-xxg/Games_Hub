# GameHub 1.3.8 validation

Release: **1.3.8 / 138**. Package remains `com.bond.md3elauncher`.

## Changes

- White-background four-color circular launcher icon, matching monochrome alpha
  for Android themed icons, and preserved glass alternates in `artwork/icons/`.
- Left brand button invokes the existing previous-category (L1) callback.
  Favorites remains a separate circular star tab; R1 and physical controller
  mappings are unchanged.
- Circular press feedback and 35dp artwork inside the 40dp MIUIX button
  (29.75dp inside the 34dp M3/Glass button).
- No changes to game storage, emulator behavior, artwork migration, right-side
  previews or the four-column grid limit.

## Checks

- `clean assembleDebug assembleRelease testDebugUnitTest --tests
  com.bond.md3elauncher.system.ReleaseParserTest` passed. All three updater parser
  tests passed; release lint checks remained enabled.
- Final-code device tests on the connected Xiaomi 15 / Android 17 passed:
  `BrandNavigationTest` and `LauncherIconTest`: **OK (3 tests)**.
- Navigation covers M3, Glass and MIUIX, light/dark themes, and 640dp/1100dp
  landscape widths. It verifies independent favorites selection, the brand
  previous-category callback, R1, and brand/favorites ordering.
- Instrumentation ran in a temporary separate application with a distinct
  provider authority; temporary packages were removed after validation.
- All **640** localization keys are synchronized across English, Simplified
  Chinese and Traditional Chinese. The advisory hardcoded-text scan reported
  no new findings in the modified active UI.
- `git diff --check` passed.

## Release packages

- `GameHub-v1.3.8-arm64.apk`: ARM64 only.
- `GameHub-v1.3.8-arm32.apk`: ARM32 only.
- Both are non-debuggable release packages, versionCode 138 / versionName 1.3.8,
  with the existing release certificate SHA-256:
  `5cfa24f9c6b674b42771579d862983b4914b674433805d322e4b8d527e9f8610`.
- Asset names match the in-app updater contract. `SHA256SUMS.txt` accompanies
  the packages; GitHub's asset digests are checked when publishing.
- The ARM64 release APK successfully updated the connected phone from 1.3.7 to
  1.3.8 using `adb install -r`, without uninstalling or resetting app data, and
  the updated application started successfully.
- ARM32 runtime testing was not available. The width checks simulate phone and
  tablet density on one physical device, rather than a second physical tablet.
