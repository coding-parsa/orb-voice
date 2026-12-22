# Orb v1.1.0 — Visual Polish: Palette, Glass & Living Themes

## Summary
Owner-facing visual polish after v1.0.0. Version 1.1.0 (versionCode 18) redesigns
the default Orb theme and the product color palette, adds a frosted-glass
treatment to the microphone box and keys, separates every microphone-box hero
scene from its keyboard backdrop, and makes the themed scenes feel more alive
(articulated walking camel and cows, pulsing orb, plus richer ambient keyboard
scenes).

## Requirements / acceptance checks
1. **New product palette + redesigned Orb theme**
   - Replace the old coral/magenta/violet app palette with a cohesive new
     default (`Aurora`: mint, teal, sky blue and indigo).
   - Offer selectable app palettes (`Aurora`, `Ember`, `Forest`, `Ocean`,
     `Graphite`) with light and dark color schemes; palette applies across the
     app and the default Orb keyboard theme.
   - Orb default keyboard theme has a deep glass palette, pearlescent pulsing
     orb hero, orbital ring and aurora curtains; preview/swatch and keyboard
     palette follow the chosen app palette.
   - Default keyboard accent is `Mint`; existing installs migrate the old
     default coral accent once. Picking a new app palette updates the accent
     when it is still the previous palette default, preserving custom accents.
   - Filled gradient buttons use deeper brand gradients with >= 4.5:1 white
     text contrast on every palette.
2. **Distinct/complementary mic-box and keyboard scenes for all 30 themes**
   - `drawThemeScene(..., micBox = true)` renders the hero in the mic box;
     `drawKeyboardScene(...)` renders a different complementary composition
     behind the keys. No theme duplicates its focal subject between the two.
   - Rewritten keyboard backdrops: Orb ambient curtains, Ink bamboo, Porcelain
     lattice/willow, Midnight Milky Way/constellations, Sand dunes/grass,
     Meadow hills/seeds, Campfire pines/tent, Aquarium coral/caustics, City
     lit facades/light trails, Rain window/bokeh, Autumn leaves/acorns,
     Sakura petals/torii, Ocean swells/moon shimmer, Aurora shafts/pines,
     Fireflies meadow/grass, Snow drifts/ice crystals, Zen rock garden,
     Neon light bars/rain, Candy confetti, Jungle canopy leaves/mist,
     Lantern garlands, Mandala rays/sparkles, Birds V-formation, etc.
3. **Frosted-glass/blur treatment with readability**
   - Keyboard backdrop and photo background blur on Android 12+ (API 31+);
     older versions fall back to stronger tinted scrims.
   - Tinted glass scrim behind keys, translucent glass keys with top sheen,
     highlight border and higher opacity text surfaces; suggestion strip has a
     glass backing; Glass rim/brush border and top sheen on the mic box.
   - Mic box scene stays crisp under the glass coat so animated details remain
     visible; helper/status/quote copy remains readable in dark and light
     themes and on busy scenes.
4. **Richer living animation**
   - Sand camel: four legs step individually in a diagonal gait with knee/foot
     lift, neck/head bob, tail swish, ground shadow, and a subtle breathing
     pulse on the Orb hero.
   - Meadow cows: four individually stepping legs, walking bob, tail swish,
     ear flick, chewing mouth.
   - Other ambient scenes keep twinkling/star/particle/rain/leaf/ember motion.
5. **Compatibility & release**
   - All 30 themes and 30 key sound WAVs remain; no ads/analytics/cloud/accounts;
     no new permissions or capabilities.
   - Version 1.1.0 / versionCode 18; CI artifact name and verify script updated;
     docs/CHANGELOG/README/checklist updated.

## Implementation map
- `ui/theme/OrbTheme.kt`: 5 `OrbAppPalette` brands + light/dark schemes and
  deeper `buttonBrush` for readable CTA gradients.
- `data/SettingsRules.kt`, `data/SettingsStore.kt`: `OrbAppPalette`,
  `OrbKeyboardAccent.MINT` default, persisted palette, one-time accent
  migration, reset follows current palette default.
- `ui/app/SettingsScreen.kt`, `i18n/OrbTranslations.kt`: Appearance palette
  picker with brand dots, live preview/swatch follow palette, 7-locale labels.
- `ui/ime/KeyboardThemeSpecs.kt`: Orb palette per app palette, default accent
  pairing, preview colors.
- `ui/ime/KeyboardThemeScene.kt`: glass mic box, rewritten distinct
  `drawKeyboardScene`, articulated camel/cow helpers, brand-tinted Orb scenes.
- `ui/ime/OrbKeyboardScreen.kt`: blurred theme/photo backdrop, glass scrim,
  glass keys/sheen/borders, glass suggestion strip and mic rim.
- `ui/OrbVisuals.kt`: brand-aware mark/mic/button/glow visuals.

## Verification (2026-12-22)
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
  :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease`
  passes: **240 JVM tests, 0 failures, 0 errors** (9 native cases skipped
  without host lib); host-engine run **240/240, 0 skipped**
  (`NativeBridgeHostTest` 9/9); Android lint **0 errors / 30 warnings**.
- Script tests: `test_gen_catalog.py` 13, `test_keyboard_data.py` 3,
  `test_check_apk_16k.py` 15 tests pass.
- `scripts/verify-apk.sh` passes debug + release APKs (version 1.1.0, code 18;
  dual ABI, 16 KB alignment, v1+v2+v3, 71 dictionaries, 72 quote decks, no
  models/archives, only expected permissions); `jarsigner` verifies the AAB.
- Artifacts:
  - Release APK: `app/build/outputs/apk/release/app-release.apk` —
    **13,233,984 bytes**, SHA-256
    `c2edaa6670e72da037a0ead5fab6d3a1da73b90395b79b5fad115b2e58506562`
  - Debug APK: **25,591,188 bytes**, SHA-256
    `369dff300a16e535221c661ef16563bc0915fb7560bfb34aa4edd6869506f8fc`
  - Play AAB: **15,517,494 bytes**, SHA-256
    `5ce5dab044bfb735586e7c2210b26e2b6480aa0ef5c3156825a314d3cd988481`
- **Physical phone (Redmi Note 10 Pro, Android 13, versionCode 18):** phone
  was unlocked this round. Installed release APK over v1.0.0, verified on
  device: new Aurora Home/Settings palette, palette picker switching to Ember
  (live app + Orb preview/accent), light theme Porcelain glass keyboard with
  readable dark text, dark Orb glass keyboard with crisp hero orb and distinct
  aurora keyboard backdrop, Warm Sand camel in the mic box with distinct dune
  keyboard backdrop (two frames 0.6 s apart confirmed mic-box animation),
  Persian RTL helper/quote copy, gradient CTA readable in model sheet.
  MIUI reverts the system default IME to Gboard after `adb install -r`; Orb
  was re-selected with `adb shell ime set` and worked normally.

## Google Play
No Play Console credentials/private upload key are present in this workspace;
publication was not performed. Signed AAB is ready for upload.

## Known limits
- True backdrop blur (`RenderEffect`) requires Android 12+; API 26–30 use the
  scrim fallback instead. Physical visual checks were performed on API 33.
