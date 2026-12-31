# v1.4.1 validation

Package `com.bond.md3elauncher`, version `1.4.1`, version code `143`.

## Changes

- Hidden-space secondary header action exits to main only on library pages. Settings, app
  management and artwork editing instead show a Hidden games icon that resets nested pages,
  selection actions and search through the existing tab-selection routine.
- Hidden-space R1 navigation contains Android and Recent only. Library list/grid stars and
  favorite controller actions are omitted; main favorites and stored favorite membership remain
  unchanged. Management retains Hide/Restore and its B action.
- Logo, secondary action and add share the theme's header icon size. MIUIX uses the existing
  `GlassTabRowDefaults.Height` from the project's 0.9.5-rc03 dependency.
- MIUIX game detection uses primary/onPrimary colors, a larger icon and the same header size.
  Other theme detection colors are unchanged. Hidden space still has no game-detection entry.

## Validation

- Gradle wrapper clean debug/release and Android test packaging passed. Release R8 and vital
  lint passed; existing compile SDK 37.2/AGP 9.2 and deprecated API warnings remain.
- Unit suite: 77 tests, zero failures/errors, two optional live API tests skipped without a key.
- 660 translation keys synchronized across all three languages. No advisory hardcoded-text
  findings in changed active UI files. Git whitespace checks passed.
- UI regression coverage includes secondary-icon switching from settings, management and
  editing, shared icon dimensions, list/grid and Recent without stars, launch/reorder, manual
  Hide/Restore, main-space detection and brand navigation across the three themes.
- Connected phone regression run: 35 tests passed across hidden-space UI, detection, brand
  navigation and isolated persistence/backup.
- Tablet-width density 320: 16 hidden-space UI and persistence tests passed. Original device
  density 560 was restored afterward.
- Same-signature ARM64 release installed in place on the connected device. Native screen taps
  confirmed Settings/management -> Hidden games -> main-space Back navigation. MIUIX detection
  was visually checked in light and dark system modes; original automatic night mode restored.

## Distribution

- ARM64 and ARM32 use the original signing identity and package name; version code increases
  from 142 to 143 for in-place updates.
- Release assets follow the existing updater naming convention, with SHA256SUMS.txt.
