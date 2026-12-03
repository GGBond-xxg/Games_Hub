# Release storage optimization

Initial measurements below used a local 1.3.9 (139) build. This optimization is included
in 1.3.10 (140); see `VALIDATION_1_3_10.md` for the final release checks.

## Findings and change

- The screenshot reports installed storage, not process RAM. The original ARM64 APK
  is 33,452,081 bytes. Its DEX files expand to 54,974,676 bytes, and native libraries
  expand to 77,386,928 bytes. System compilation adds further installed storage.
- Release builds previously did not enable code/resource shrinking. Enable R8 with
  the default optimized Android rules and resource shrinking. Unused dependency
  classes, including large icon collections, are removed automatically.
- LibretroDroid 0.13.2's AAR has an empty `proguard.txt`. Preserve its small Java/Kotlin
  package, whose names, fields and constructors are referenced by JNI.
- No emulator, game, save, setting, controller handler, UI layout, library dependency,
  application ID or version was removed or changed. Native packaging stays unchanged.

## Measurements

Bytes below are exact; MB uses decimal units.

| Item | Published 1.3.9 | Optimized local build |
|---|---:|---:|
| ARM64 APK | 33,452,081 | 19,270,344 |
| ARM32 APK | 30,735,432 | 16,553,695 |
| Uncompressed DEX (either ABI) | 54,974,676 | 3,865,652 |
| Xiaomi 15 system-reported app size | 180 MB (user screenshot) | 110 MB |
| Xiaomi 15 system-reported total | 181 MB (also verified before install) | 111 MB |

The installed figure is a snapshot after overwrite installation and launch; Android
may change compiled-code/cache sizes subsequently. No user data or cache was cleared.

## Validation

- `gradlew.bat clean assembleDebug assembleRelease testDebugUnitTest --max-workers=1`
  with a 4 GB Gradle JVM heap: successful. Release R8 and `lintVitalRelease` passed.
- 71 unit tests: 69 passed, 2 live API tests skipped because no test key was supplied;
  zero failures/errors.
- All native-library ZIP entries match the old APK byte-for-byte by SHA-256:
  10 for ARM64 and 9 for ARM32. All three i18n assets and four legal assets match.
  The generated baseline profile assets change as expected with optimized DEX.
- `check_i18n_keys.py`: 640 synchronized keys. No visible strings changed.
- Both APK signatures verify and retain certificate SHA-256
  `5cfa24f9c6b674b42771579d862983b4914b674433805d322e4b8d527e9f8610`.
- Xiaomi 15 / Android 17: `adb install -r` successful without uninstall/reset.
  Cold launch succeeds; the launcher displays branding, favorites, recent/Android
  tabs, R1 and footer actions. No new app crash appears in the crash log.
- Scope: no full gameplay, ARM32 device, or phone/tablet multi-theme regression was
  run for this build. Native payload equality and JNI keep rules reduce compatibility
  risk but do not replace gameplay regression.

Reference: [Android's R8 configuration guidance](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization).
