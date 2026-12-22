# Orb v1.0.0 — Final Hardening & Release

## Summary
Final pre-release audit across correctness, edge cases, security and visual
polish. Version 1.0.0 (versionCode 17) is the first stable GitHub release.
The app remains fully offline for the keyboard, privacy-first (no analytics,
accounts or ads), with only microphone + catalog HTTPS download permissions.

## Audit & fixes
- **Android backup/data extraction hardening:** added explicit
  `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` excluding
  all app data from cloud backup and device transfer, referenced from the
  manifest alongside `allowBackup=false`.
- **Accent color applies to every theme:** `KeyboardThemeSpecs.palette` now
  applies the selected Accent color and computed `onAccent` contrast to all 30
  animated themes (previously new scene palettes ignored the user accent while
  the Settings picker remained visible). Scene artwork keeps its own palette
  while interactive accents/quote authors/transitions respond to the setting.
- **Theme palette contrast regression test:** every theme's key/text,
  special/text and accent/onAccent luminance contrasts are asserted.
- **Zero-size Canvas guards:** scene renderers return early when given a
  zero-sized canvas; `Path.quadraticBezierTo` replaced with `quadraticTo`.
- **Lint/cleanup:** suppressed the intentional `LifecycleRegistry.createUnsafe`
  VisibleForTests use in the IME view owner; removed an unused color resource;
  fixed Compose `Modifier` parameter ordering and int state creation in the
  quote overlay.
- **Release engineering:** built both `app-release.apk` and a signed
  `app-release.aab` (Play upload bundle) with the same repository key used by
  all v0.2+ updates so the final build installs cleanly over v0.3.x.

## Verification
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
  :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease`
  passes: **235 JVM tests, 0 failures, 0 errors** (9 native cases skipped
  without host lib); host-engine run **235/235, 0 skipped** (`NativeBridgeHostTest`
  9/9); Android lint **0 errors / 31 warnings**.
- Script tests: `test_gen_catalog.py`, `test_keyboard_data.py`,
  `test_check_apk_16k.py` pass; `verify-apk.sh` passes debug + release APKs
  (dual ABI, 16 KB alignment, v1+v2+v3 signatures, 71 dictionaries, 72 quote
  decks, no model archives, only expected permissions).
- Final artifacts:
  - Release APK: `orb-voice-v1.0.0.apk` — 13,201,230 bytes, SHA-256
    `294a84ef0233f8da9099c0ba2e6a9e251f8d61b21f825f97323bb5db3d6b0ade`
  - Debug APK: 25,231,320 bytes, SHA-256
    `b7cfb1c574375e6b39615d74d83fd5794c0a3dc3fd7ffc772a7bd4645ee4101e`
  - Release AAB (Play upload): 15,465,075 bytes, SHA-256
    `0c289f1b18254c35ef8da1eb68613ae1ac751a067960f53d912ac5ae5a8dcd89`
- **Physical phone:** release APK cannot be visually smoke-tested this round
  because the connected Redmi Note 10 Pro is on a PIN lock screen; the build
  was still installed via adb. All logic/UI-adjacent checks are covered by the
  JVM/host suites, APK verification and prior physical passes for unchanged UI.

## Google Play
No Play Console account credentials or private upload key are present in this
workspace, so store publication was not performed. The signed AAB is produced
at `app/build/outputs/bundle/release/app-release.aab` and a Play submission
checklist is in `docs/PLAY_RELEASE.md`.
