# GameHub 1.3.10 validation

Release: `1.3.10`, versionCode `140`; application ID remains `com.bond.md3elauncher`.

## Changes

- Enable release R8 code optimization/resource shrinking, preserving LibretroDroid's
  JNI-facing package. All original emulator libraries remain byte-identical.
- Allow MIUIX's compact settings buttons to grow vertically with their text.
  M3/Glass dimensions, callbacks, controller shortcuts, preview and grid behavior
  are unchanged.
- Background: [storage measurements](VALIDATION_STORAGE_OPTIMIZATION.md) and
  [MIUIX text/width/font-scale verification](VALIDATION_MIUIX_TEXT_HEIGHT.md).

## Final release checks

- `gradlew.bat clean assembleDebug assembleRelease testDebugUnitTest --max-workers=1`
  with `-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8`: successful.
  Includes R8 and `lintVitalRelease`.
- 71 unit tests: 69 passed, 2 opt-in live API tests skipped; no failures/errors.
  Update version comparison, ABI selection and metadata validation tests pass.
- i18n: 640 keys synchronized; no added or changed visible strings.
- Both APKs report versionCode 140 / versionName 1.3.10, correct package and ABI,
  and are not debuggable. Signatures verify with the existing certificate SHA-256:
  `5cfa24f9c6b674b42771579d862983b4914b674433805d322e4b8d527e9f8610`.
- All native entries match published 1.3.9 by SHA-256 (10 ARM64, 9 ARM32), as do
  the three translation and four legal assets.
- Xiaomi 15 / Android 17: `adb install -r` succeeds, installed version is 1.3.10
  (140), and cold launch succeeds. No uninstall or user-data reset was performed.
- The same UI fix was visually checked on this phone at approximately 647 dp and
  1101 dp landscape widths, including 130% font scale. See the linked MIUIX report.
  Full gameplay, ARM32 hardware and all-theme/controller regression were not run.

## Release assets

| Asset | Bytes | SHA-256 |
|---|---:|---|
| GameHub-v1.3.10-arm64.apk | 19,270,356 | `4962387d9b76c73d8b28eb8570f1d930aad320a7a82104bb4816f4374f18e999` |
| GameHub-v1.3.10-arm32.apk | 16,553,707 | `f2fff769aa6b1791fb38983554a2a7bcfe63c80564cba94ff483e96351d5a9c1` |

`SHA256SUMS.txt` accompanies the APKs. The local release mapping is retained for
diagnosing obfuscated stack traces. APK naming follows the existing updater's
`GameHub-v<version>-arm64.apk` / `arm32.apk` contract.
