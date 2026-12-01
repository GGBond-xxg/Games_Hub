# MIUIX 0.9.5-rc03 integration

## Scope

- Pin UI, glass, preferences and Symbol icons to the upstream [v0.9.5-rc03 release](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc03), commit `9620ddbad3d8d23e25eb3bfc314545ba7bad595e`. This is a release candidate.
- Update Kotlin to 2.4.21 and compile SDK to 37.2 as required by the library. Keep application ID, minimum API 24, target API 36 and version 1.3.6 / 136.
- Use native Miuix glass tabs and dialogs, preference rows, cards, buttons, fields, switches, progress indicators, symbols, typography and interaction feedback. Keep launcher navigation, right preview, four-column limit and controller callbacks.
- Keep one stable popup host across theme switches. Record page content and navigation backgrounds separately from overlays to avoid recursive blur.
- Paint the root with the active theme background, including isolated pages. Use body typography for input fields instead of inheriting a surrounding control's text style. Cover M3 light/dark and dynamic/manual input contrast with rendered-pixel checks.
- Lay out each dialog action separately, including multiple buttons emitted by one slot. Expose the checked state on native preference rows.

## Build

On Windows, the clean app and instrumentation build passed with a single worker and a 1 GB Java heap:

```powershell
.\gradlew.bat clean assembleDebug assembleDebugAndroidTest `
  '-Dorg.gradle.jvmargs=-Xmx1024m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8' `
  '-Pkotlin.compiler.execution.strategy=in-process' `
  --max-workers=1 --no-parallel --no-daemon --console=plain
```

The device-validation build additionally used a local, untracked init script to select the existing release signing configuration for the debug variant. Its certificate matched the installed application before `adb install -r`; no uninstall or user-data reset was needed. No signing configuration or key was added to tracked files.

AGP 9.2.0 warns that its tested compile SDK is 37.0; compilation against 37.2 succeeds. Existing deprecation warnings remain. The Java heap limit does not include JVM native/metaspace memory. No emulator was used for final validation.

## Device validation

Device: Xiaomi 15 (24129PN74C), Android API 37, 2670 × 1200 landscape, physical density 520. Test compositions do not write launcher settings, ROMs or credentials, and inject update-check results instead of using the network.

- Phone landscape (822 × 369 dp, system night mode): instrumentation reports `OK (36 tests)`; 34 pass and two M3-only contrast cases are intentionally skipped for the other styles. The run covers editing, searching, metadata, theme switching without state loss, slider/switch actions, scrolling, update retry and back dismissal, and backup cancellation.
- M3 rendered input and placeholder contrast passes in light/dark mode with dynamic color both on and off. Screenshots confirm dark readable text on light backgrounds and light text on dark backgrounds.
- Phone screenshots of the MIUIX editor, search and long release-note dialog were inspected. The release notes scroll while actions stay visible.
- Tablet logical landscape (1335 × 600 dp via density 320, system light mode): the same suite reports `OK (36 tests)`, again 34 pass and two intentional skips. Search, edit and dialog screenshots were inspected. Physical density 520 and night mode `auto` were restored after the run.
- The real launcher was also inspected: platform tabs and Settings/Manage navigation work; list/grid switching retains the right-side preview, and tablet-width grids stop at four columns. The original list layout was restored. Footer labels use readable enabled colors; the unmarked game icon keeps its outline because upstream supplies only a filled GameConsole symbol.
- The two final footer/icon-only adjustments were rebuilt with `assembleDebug` and checked on-device; the earlier two full regression runs cover the unchanged input, dialog and preference behavior.

## Static checks and limits

- All 639 translation keys are synchronized across English, Simplified Chinese and Traditional Chinese. The advisory hardcoded-text check still reports existing legacy strings; this change introduces no new visible strings.
- `git diff --check` passes.
- A/B/L3/R3 dispatch, artwork storage/migration and the grid column limit are unchanged. No games were launched or reordered for validation.
- API < 33 uses the documented opaque glass fallback and does not construct Miuix backdrops. This compatibility path has not been run on an older physical device.

## v1.3.7 release packaging

The UI verification above initially used 1.3.6 / 136. For the requested GitHub release, the application is bumped to **1.3.7 / 137**, so existing installations can recognize and accept an update. UI implementation is unchanged from the verified commit.

- Built signed ARM64 and ARM32 release variants with one worker and a 1 GB JVM heap; release lint checks are enabled. Both APKs are non-debuggable, retain package `com.bond.md3elauncher`, minimum API 24 and target API 36, and contain only their designated native ABI.
- Both certificates match the previously installed official APK: SHA-256 `5cfa24f9c6b674b42771579d862983b4914b674433805d322e4b8d527e9f8610`.
- Release assets follow the updater's exact naming contract: `GameHub-v1.3.7-arm64.apk` and `GameHub-v1.3.7-arm32.apk`, accompanied by `SHA256SUMS.txt`. ARM32 runtime validation remains unavailable.
- Final `assembleRelease testDebugUnitTest --tests com.bond.md3elauncher.system.ReleaseParserTest` completed successfully: all three update-parser tests passed, with no failures or skips.
- The first offline run failed at `:app:lintVitalAnalyzeRelease` because `lint-gradle:32.2.0` was not cached. After downloading it, the first `:app:packageRelease` attempt failed without a specific cause; rerunning that task succeeded. Update-test compilation separately required downloading `org.json:json:20240303`. No lint checks or tests were disabled.
