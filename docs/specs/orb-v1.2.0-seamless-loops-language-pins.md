# Orb v1.2.0 — Seamless Theme Loops & Language Pinning

## Summary
Three owner-reported polish issues fixed in v1.2.0 (versionCode 20):
1. Theme animations no longer snap back to the start every 24 s or teleport
   moving elements (camel, cows, shooting stars, rain, leaves, bubbles, etc.).
2. The Warm Sand camel returns to the cleaner v0.3 silhouette (no stray long
   tail/ear strokes) and now walks smoothly left → right → left → right.
3. Downloading a model pack now pins its languages: single-language packs pin
   automatically, multi-language packs ask which languages to add to the
   keyboard, and older installs with an unpinned downloaded pack are repaired.

## Requirements / acceptance checks
1. **Continuous looping theme clock:** `rememberThemeTime` is now a monotonic
   frame clock (1 unit ≈ 24 s) instead of a 0..1 repeating animation, so
   trigonometric motion never resets and traveling elements wrap on their own
   seamless schedules.
2. **Camel & cows back-and-forth:** `patrol()` ping-pong path + facing direction:
   - Sand camel draws the compact original silhouette (body, two humps, neck,
     head, four individually stepping legs, ground shadow) and mirrors via
     `scale(scaleX = direction)` at path ends; no tail/ear stray lines.
   - Meadow cows walk along ping-pong paths and flip facing direction at ends.
3. **Shooting stars & other loops:** Galaxy and Midnight shooting stars have a
   hidden gap + `sin(p * PI)` fade-in/out; cat crosses offscreen; butterfly,
   ZEN leaf and JUNGLE bird ping-pong; MEADOW seeds, ZEN keyboard leaves,
   BEACH foam lines, rain droplets and rising bubbles fade at wraps; PET/ink
   dots and Porcelain curls use offscreen margins; Midnight constellation lines
   breathe with sin instead of resetting.
4. **Model download language pinning:**
   - Single-language pack download calls `installAndPin` with its language
     (pinned after verification; if installed already, pinned immediately).
   - Multi-language pack download opens **Add languages to your keyboard?**
     with checkboxes per language, already-pinned languages shown as Pinned,
     defaults all unpinned languages if they fit the remaining slots else the
     primary language, disables extra selections at `MAX_PINNED = 5`, and
     `Download & add` / `Download` applies selected pins after verification.
   - If all pin slots are used, single-language downloads also show the picker
     note instead of silently failing to pin.
   - One-time migration `installed_primary_pin_v1` pins the primary language of
     each installed pack that currently has no pinned language (fixes already
     downloaded Persian and similar packs on existing installs).
   - New/updated strings translated in en/fa/ar/tr/es/fr/de.

## Implementation map
- `ui/ime/KeyboardThemeScene.kt`: monotonic `rememberThemeTime`, `patrol()`
  helper, clean ping-pong camel + cows, shooting-star fades, loop edge/smoothing
  fixes across scenes.
- `data/PackPinRules.kt`: pure picker/default-selection/migration rules.
- `data/ModelManager.kt`: list-based `installAndPin`, pending pin list applied
  after install, installed-primary migration.
- `ui/app/ModelsScreen.kt`: `PinLanguagesDialog`, download routing for card and
  detail sheet, updated copy.
- `i18n/OrbTranslations.kt`: new picker/button copy and updated detail hint.
- Tests: `PackPinRulesTest` (picker/limits/migration/all packs),
  `ThemeLoopTest` (patrol continuity/reversals + edge fade), plus existing 242.

## Verification (2026-12-22)
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
  :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease`
  passes: **249 JVM tests, 0 failures, 0 errors** (9 native cases skipped
  without host lib); host-engine run **249/249, 0 skipped**
  (`NativeBridgeHostTest` 9/9); Android lint **0 errors / 30 warnings**.
- Script tests: `test_gen_catalog.py` 13, `test_keyboard_data.py` 3,
  `test_check_apk_16k.py` 15 pass.
- `scripts/verify-apk.sh` passes debug + release APKs (1.2.0, code 20); signed
  AAB verified with `jarsigner`.
- Artifacts:
  - Release APK: **13,233,985 bytes**, SHA-256
    `c01aac4b46ad0068404aefe44a9751f6565d1873483fa52da1a62a9eb7862a96`
  - Debug APK: **25,551,619 bytes**, SHA-256
    `144919ddea7962f9ab94c3dd2a48b819305a7fd32f264899342d28b52e2fdf8f`
  - Play AAB: **15,533,206 bytes**, SHA-256
    `ccc09b545dde79f3c5a999ef74b3b211c00ea172f219fec9ff1bf8fcf8df4c82`
- **Physical phone (Redmi Note 10 Pro, Android 13, v1.2.0 installed over
  v1.1.1):** Warm Sand mic-box montage at 0/10/20/30 s showed the clean camel
  walking right, turning at the right edge, and walking left (mirrored) across
  the old 24 s reset boundary with no teleport/shrink. Models tab: tapping
  Download on English, Spanish, Italian & Portuguese opened the picker with
  English Pinned and ES/IT/PT selected (`Download & add`); Cancel worked.
  Single-language Greek pack Download started immediately without a dialog and
  Cancel returned to Not installed. Reset appearance restored Aurora/System/
  Orb/Mint.
