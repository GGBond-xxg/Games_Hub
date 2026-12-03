# MIUIX settings button text height

## Fix

The settings page constrained compact actions to exactly 34 or 36 dp. MIUIX
0.9.5-rc03 supplies a taller button text style than M3; after content padding,
the available text height clipped descenders such as the `g` in `Manage`.

`settingsActionHeight` now treats those heights as minimums in MIUIX, allowing
the native button to accommodate its text and padding. Nine existing settings
actions use the helper. M3 and Glass retain their previous fixed heights.
Callbacks, controller handling, strings and the release version are unchanged.

## Checks

- Source verification: project's cached MIUIX 0.9.5-rc03 Button/TextStyles source,
  button documentation/demo and the existing theme/adapters.
- `gradlew.bat clean assembleDebug assembleRelease --max-workers=1` with a 4 GB
  JVM heap: successful, including release shrinking and `lintVitalRelease`.
  An initial `:app:compileDebugKotlin` failure (`Unresolved reference 'ThemeStyle'`)
  was corrected by adding the missing import before the successful clean build.
- i18n: all 640 keys synchronized; no new visible strings. The advisory hardcoded
  text scan reports existing entries outside this change. `git diff --check` passes.
- Signed release APK overwritten on Xiaomi 15 / Android 17 without data reset.
  MIUIX dark, English, original 520 density / 1.0 font scale: before/after screenshot
  inspection confirms `Manage` now displays its complete descender. Its text bounds
  grew from 65 px to the natural 74 px while surrounding text stayed unchanged.
- Phone-width landscape: 660 density (about 647 dp wide), default font scale;
  scrolled the settings list into view and confirmed complete `Open`/`Manage` text.
  Tapping `Manage` opens app management; Back returns to settings.
- Tablet-width landscape: 388 density (about 1101 dp wide), font scale 1.3;
  both labels remain complete. This is simulated logical width on the same phone,
  not a separate tablet. Device density and font scale restored to 520 / 1.0.
- UI layout/constraint changes only; A/B/L3/R3 routing, preview and grid code untouched.
  No full controller/gameplay or all-theme regression was run for this focused fix.

These initial checks used the local 1.3.9 build with storage optimization. Both changes
are included in 1.3.10 (140); see `VALIDATION_1_3_10.md` for final release checks.
