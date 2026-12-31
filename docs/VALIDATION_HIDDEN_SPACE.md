# Android hidden-space validation

The hidden space contains Android apps only. Settings and per-app artwork/metadata remain
shared; ROM content stays in the main space. Membership changes affect GameHub lists and do
not uninstall apps. The active space is transient; a new Activity starts in the main space.

## Build and automated checks

- `gradlew.bat clean assembleDebug`: passed.
- Same-signature debug/test packaging and `assembleRelease`: passed, including R8 and release
  vital lint. Existing compile SDK 37.2 / AGP 9.2 compatibility and deprecation warnings remain.
- `AndroidSpaceTest` and `SpaceSwitchSequenceTest`: 6 unit tests passed, including the exact
  1,000 ms boundary, timeout reset, five-press threshold, main-space exclusion and restoration.
- Initial phone-width device run: 32 tests passed across hidden-space UI, isolated persistence/backup,
  existing game-detection UI and brand navigation.
- Initial tablet-width device run: 13 tests passed across hidden-space UI and isolated persistence/backup.
- Header revision: 13 phone-width tests passed (hidden-space UI and brand navigation), plus
  12 tablet-width hidden-space tests. These cover inactive hidden Logo/L1, explicit Back exit,
  compact header and all three themes; brand navigation also exercises light/dark and both widths.
- New UI tests cover M3, Glass and MIUIX, hidden favorites/recent filtering, management exclusion,
  move-in/move-back, empty-state adding, main-space batch game detection, settings navigation, launch,
  favorite and reorder callbacks. Tests use fake apps and isolated preferences/files.
- Both i18n scripts ran: 659 translation keys synchronized; no hardcoded-text reports in changed
  active UI files. `git diff --check` passed.

## Connected device checks

- Installed the same-signature ARM64 release APK over the existing installation.
- Native Android L1 events entered hidden space after five presses. Main-space Logo clicks use
  the same sequence. Hidden-space Logo/L1 activations are inert; the Back button returns directly
  to the main space. Ordinary main-space preceding activations still navigate tabs.
- Both spaces use the same Logo size, matching the favorites circle in each theme. The hidden
  header groups Logo, circular icon-only Back and add on the left, with status and R1 on the right.
  It has no space label or platform tabs. Hidden management has no game detection and uses compact
  Hide/Restore action text; main-space detection remains available.
- Temporarily moved one installed game into hidden space: it appeared in the hidden library and
  disappeared from main-space app management. Removed its hidden membership afterward.
- Confirmed the empty-state UI at original phone density 560 and tablet density 320. Restored 560.
- Confirmed a cold start opens the main space. After the header revision, repeated native L1 and
  Logo clicks kept the hidden space open; tapping Back returned to main. Left the device in main.
- Package name and release signing identity remain unchanged. v1.4.0 uses version code 142.
