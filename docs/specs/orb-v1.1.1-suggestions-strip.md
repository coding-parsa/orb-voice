# Orb v1.1.1 — Optional Suggestions Strip Above the Mic Box

## Summary
Owner feedback on touch typing: word suggestions were on by default and their
appearance shrank the microphone box from 92 dp to 58 dp and made it jump,
which looked broken. v1.1.1 turns word suggestions OFF by default (with a
one-time migration for existing installs) and moves the optional suggestion
strip ABOVE the microphone box while keeping the mic box at a constant 92 dp.

## Requirements / acceptance checks
1. **Default OFF:** `AppSettings.suggestionsEnabled` defaults to `false`;
   `resetKeyboardAppearance` resets it to `false`; new and existing installs get
   word suggestions off after the one-time `keyboard_suggestions_v2_migrated`
   migration in `SettingsStore.load()`.
2. **Still available via Settings:** Settings → Keyboard typing → **Word
   suggestions** toggle enables it explicitly and persists the choice after the
   migration. Copy now explains the strip sits above the microphone box
   (updated in all 7 app locales).
3. **Mic box never shrinks for suggestions:** `voiceBarHeightDp` is always
   92 dp for keys/symbols panels (only the emoji panel keeps its compact
   58 dp bar). The suggestion strip is rendered as the first child of the
   keyboard column, above `VoiceBar`; when suggestions or autocorrect are
   enabled its 34 dp height is reserved even while empty so the mic box and
   keys stay completely still while typing. Composing/CJK candidates/spell
   hints also use that top strip instead of shrinking the mic box.
4. **No regressions:** default typing produces no word suggestions; enabling
   the setting shows up to three suggestions above the mic box; composing text
   still displays; password fields still hide suggestions; all prior features,
   themes, sounds and permissions are unchanged.

## Implementation map
- `data/SettingsRules.kt`: `suggestionsEnabled = false` default/reset.
- `data/SettingsStore.kt`: default read false + one-time off migration.
- `ui/ime/OrbKeyboardScreen.kt`: constant 92 dp mic box for keys/symbols;
  optional suggestion strip moved above `VoiceBar`; reserved strip height when
  suggestions/autocorrect enabled so mic box/keys never move.
- `ui/app/SettingsScreen.kt`, `i18n/OrbTranslations.kt`: updated toggle copy in
  en/fa/ar/tr/es/fr/de.
- Tests: `SettingsRulesTest` (default off, explicit enable/disable, reset);
  `KeyboardControllerTest` (off by default, enable restores suggestions, tests
  for suggestion features explicitly enable the setting).

## Verification (2026-12-22)
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
  :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease`
  passes: **242 JVM tests, 0 failures, 0 errors** (9 native cases skipped
  without host lib); host-engine run **242/242, 0 skipped**
  (`NativeBridgeHostTest` 9/9); Android lint **0 errors / 30 warnings**.
- Script tests: `test_gen_catalog.py` 13, `test_keyboard_data.py` 3,
  `test_check_apk_16k.py` 15 pass.
- `scripts/verify-apk.sh` passes debug + release APKs (1.1.1, code 19, dual
  ABI, 16 KB alignment, v1+v2+v3, only expected permissions); `jarsigner`
  verifies the AAB.
- Artifacts:
  - Release APK: **13,234,010 bytes**, SHA-256
    `72a223b7e69c2a66ebd6880222aac0b7c72635b322d55a411422f87f8d5aaf29`
  - Debug APK: **25,280,479 bytes**, SHA-256
    `078247630b8166bf70af1ee9cdbfbb2d75dd587ee469a1db18da0d2dc9dec33a`
  - Play AAB: **15,517,979 bytes**, SHA-256
    `a3e3f96c9f670055e3e59e3d44ae5b9f9f12b51d00e1f46666d53fb95516ba36`
- **Physical phone (Redmi Note 10 Pro, Android 13, versionCode 19 installed
  over v1.1.0):** verified the implicit suggestions migration turned the toggle
  off; typing Persian on the touch keyboard showed no word suggestions and the
  mic box stayed full height; enabling **Word suggestions** in Settings shows
  the copy "Show up to three suggestions in a strip above the microphone box";
  typing `teh` in English showed `the / ten / tea` in a glass strip above the
  full-size mic box with keys and mic box in the same screen position. Toggle
  was turned back off after the check.
