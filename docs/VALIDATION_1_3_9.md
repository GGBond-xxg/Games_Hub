# GameHub 1.3.9 validation

Release: **1.3.9 / 139**. Package remains `com.bond.md3elauncher`.

## Change

Glass favorites and category tabs now have a 1.25dp outline. Selected tabs use
the theme primary color at 80% opacity; other tabs use the outline color at 70%.
This makes their boundaries visible on pale glass backgrounds. M3 and MIUIX
styling, button dimensions, navigation callbacks and controller mappings remain
unchanged. No storage or emulator behavior changed.

## Validation

- `clean assembleDebug assembleRelease testDebugUnitTest --tests
  com.bond.md3elauncher.system.ReleaseParserTest` passed with one worker and a
  2GB JVM heap. All three updater parser tests passed; release lint remained
  enabled.
- All 640 localization keys remain synchronized; no UI strings were added.
- `git diff --check` passed.
- Glass light-mode appearance was inspected on the connected Xiaomi 15 after
  installing the border change. The favorites circle and category outlines are
  visible, and selected favorites uses the theme-colored outline.
- The existing instrumented navigation suite compiled, but could not complete
  for this change: the phone blocked opening the test activity with
  `MIUILOG- Permission Denied Activity`. Temporary test packages were removed.
  This is not recorded as a passing automated regression run. Dark mode and
  tablet-width runtime verification remain incomplete for this change.
- During the initial border-change build, `:app:packageRelease` failed with
  `java.lang.OutOfMemoryError: Java heap space` at a 1GB heap. Raising the build
  heap to 2GB resolved it; the final 1.3.9 build passed.

## Release packages

- ARM64 and ARM32 release APKs contain their respective native ABI only, are
  non-debuggable, and declare versionCode 139 / versionName 1.3.9.
- Both match the existing release certificate SHA-256:
  `5cfa24f9c6b674b42771579d862983b4914b674433805d322e4b8d527e9f8610`.
- The ARM64 APK successfully updated the connected phone from 1.3.8 to 1.3.9
  using `adb install -r`, preserving data, and the app opened successfully.
- Release asset names match the updater contract:
  `GameHub-v1.3.9-arm64.apk`, `GameHub-v1.3.9-arm32.apk` and `SHA256SUMS.txt`.
  Uploaded sizes and SHA-256 digests are checked before publishing as latest.
- ARM32 runtime testing was not available.
