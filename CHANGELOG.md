# Changelog

All notable changes to Orb Voice are documented in this file. The project follows
[Semantic Versioning](https://semver.org/).

## [1.4.0] - 2026-12-27

Gboard-matched keyboard grid and symbol pages, plus the Google search-bar Enter
fix. Version `1.4.0`, versionCode 22. First production-signed store release
(APK/AAB signed with the private production key, certificate `16de3a4a…d9f7ca`).

Release artifacts (production-signed by the `v1.4.0` tag CI, attached to the
GitHub Release; local `scripts/build-release.sh` builds the same production-signed
pipeline with environment-dependent byte hashes):
- `orb-voice-v1.4.0.apk`, **12,651,674 bytes**, SHA-256
  `c1b8a6793e3327a61cc07d5a26cba43b0c9e6e0ece7a5307750444921da7da13`
- `orb-voice-v1.4.0.aab`, **14,940,455 bytes**, SHA-256
  `3f47174f7f3dcbfb521b5d1d2e409b964f64719d79d9f9ac019ec3d9953f43a4`
- `SHA256SUMS` for both files (`sha256sum -c SHA256SUMS` passes on the downloaded
  GitHub Release assets).

### Fixed
- **Enter key in the Google search bar:** Google reports
  `TYPE_TEXT_FLAG_MULTI_LINE` together with `imeOptions=0x10000003`
  (`IME_ACTION_SEARCH`). `EnterKeyPolicy` now honors explicit `Search`/`Go`
  actions on multiline fields while keeping `Send`/`Done`/`Next`/unspecified
  multiline fields as newline; the Enter key face/accessibility label is now
  action-aware (`Search`, `Send`, `Go`, `Done`, `Next`, `Return`) with
  localized labels and resets to `Return` when the editor detaches.
- **Google search bar Enter now shows the Search magnifier** and performs
  `IME_ACTION_SEARCH`; verified on the physical Redmi Note 10 Pro.

### Changed
- **Gboard-matched key grid (all 25 layouts):** new pure `KeyGridGeometry`
  implements Gboard's column model: 4.36 dp side margins and horizontal gaps,
  fixed column unit widths, centered shorter rows (e.g. English row 2),
  multi-column Shift/Backspace (1.5 columns with Shift; 1 column for caseless
  layouts), and the Gboard bottom row weights `?123 1.5 / Emoji 1 / Globe 1 /
  Space 4 / . 1 / Enter 1.5`. Standard vertical metrics match Gboard measured
  on 1080×2400 @440 dpi: 40.6 dp letter keys, 41.8 dp bottom row, 9.8 dp
  vertical gap (50.4 dp row pitch); Compact/Tall scale around Standard. Key
  rows sit at the same bottom-anchored screen positions as Gboard (10.2 dp
  bottom padding).
- **Persian main layout matches Gboard:** 11/11/10 rows
  (`ضصثقفغعهخحج` / `شسیبلاتنمکگ` / `ظطزژرذدپوچ`) with 1-column Backspace;
  popups still cover Arabic/Urdu variants.
- **Gboard symbol pages and numeric keypad:** `?123` symbol page, extra
  symbols page, and numeric page (tall `+ - * /` operator column, 1–9 grid,
  right column `% / Space / Backspace`, bottom `ABC ، !?# 0 = . Enter`) with
  Gboard page navigation (`=\<` ↔ `?123`, `12⏎34` ↔ `!?#`, `ABC` returns to
  letters). Localized digits/Persian punctuation are preserved (Persian digits,
  `،`, `؟`, `؛`, `«»`, `٪` popup on `%`).
- **Android 15/16 IME edge-to-edge inset:** on API 35+ the keyboard content is
  padded above the gesture/navigation bar so bottom-row keys are not swallowed
  by the system Back gesture (verified in the API 30/35/36 emulator matrix).
- **Kept Orb identity:** voice/quote bar, glass themes, fonts, icons, colors,
  suggestions, emoji, dictation and swipe behaviors are unchanged.
- **Device test refreshed for the current keyboard:** `ImeFlowDeviceTest` now
  long-presses the globe key for the language fan and waits for the spacebar
  language label instead of the removed v0.2 language chip; typing assertions
  are case-insensitive for auto-capitalized fields.

### Verification
- Local: **259 JVM tests, 0 failures, 0 errors**; `scripts/test-host-engine.sh`
  **259/259** tests pass (`NativeBridgeHostTest` 9/9); lint **0 errors / 37
  warnings**; `scripts/test_release_scripts.sh`, `python3
  scripts/test_store_docs.py`, `python3 scripts/test_gen_catalog.py`,
  `python3 scripts/test_keyboard_data.py`, `python3
  scripts/test_check_apk_16k.py` pass; `scripts/build-release.sh --offline
  --console=plain` built production-signed APK+AAB and passed
  `scripts/verify-apk.sh` + `scripts/verify-release-artifacts.sh` and
  `sha256sum -c dist/SHA256SUMS`.
- Physical Redmi Note 10 Pro (Android 13, 1080×2400 @440 dpi): Gboard reference
  screenshots captured for English/Persian/symbols/numeric; Orb key-grid row
  borders align within ≤1 px (`1711/1850/1988/2127` vs Gboard
  `1712/1850/1989/2128`) and key centers within ≤2 px horizontally; Google
  search bar shows the magnifier Enter key; symbol page toggles and numeric
  input (`1+2`) verified, then cleared and keyboard restored to Persian.

## [1.3.0] - 2026-12-22

Final quote content cleanup: removed religious figures/content and culled bad
machine translations (especially Persian). Version `1.3.0`, versionCode 21.

Release artifacts:
- `orb-voice-v1.3.0.apk`, **12,581,530 bytes**, SHA-256
  `214c0acfe5b90f26d91a22056dc81aa974419e8fc9fb5150867932aceb40d0ca`
- `orb-voice-v1.3.0.aab`, **14,880,747 bytes**, SHA-256
  `c03b54eed8bcda7b22252a881d74edd8a9d4e25a2f65dc259f53e6f343e11809`

### Changed
- **Religious figures/content removed across all 72 quote decks:** blocked
  prophets/founders/theologians/saints/mystics and spiritual teachers
  (Muhammad, Jesus, Buddha, Rumi, Khalil Gibran, Aquinas, Augustine, Mother
  Teresa, Dalai Lama, Lao Tzu, Meister Eckhart, Al-Ghazali, Maimonides,
  Patanjali, Nagarjuna, Bodhidharma, Dogen, Swami Vivekananda, Ramana
  Maharshi, Ramakrishna, Krishnamurti, Blavatsky, Steiner, Swedenborg, Böhme,
  Calvin, Martin Luther, Merton/Bonhoeffer/Tillich/C.S. Lewis, etc.) including
  localized variants, plus quotes with religious/preachy content (God, prayer,
  scripture, church/mosque/temple, clergy, afterlife, sin/salvation, religion/
  faith/spiritual, etc.) in the major languages/scripts.
- **Persian translation quality pass:** complete line-by-line naturalness review
  of the remaining Persian deck removed 1,207 awkward/unintelligible machine
  translations and broken Persian sentences (5,403 -> 3,560); poetry/clichés
  remain excluded.
- **Catalog totals:** 140,683 -> **125,711** curated quotes (14,972 removed: 5,340 by religious author, 8,425 religious
  content, 1,207 additional Persian quality review). English 8,625; Spanish 11,441; German 6,320; Portuguese 4,990;
  French 4,650; Arabic 4,603; Turkish 4,542; Russian 4,547; Ukrainian 4,652;
  Chinese 4,236; Japanese 4,573; Korean 4,423; Hindi 4,222; Urdu 4,486; Hebrew
  4,826; Dutch 4,516; Polish 4,576; Indonesian 4,306; all additional decks
  345–500 each.
- Updated `NOTICE`, `assets/licenses/NOTICE.txt`, `res/raw/notices.txt` and the
  `QuoteCatalogTest` quality/regression checks.

### Verification
- Local: **250 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **250 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 30 warnings**; script tests pass; `verify-apk.sh` passes debug
  (24,453,803 bytes, SHA-256
  `b54c45fb1673b211bf62fd95ba3eaa6ab4faced6c5936fea17451be0ef506f1d`) and
  release APKs; `jarsigner` verifies the AAB.
- Physical: release v1.3.0 installed via adb on Redmi Note 10 Pro (Android 13,
  versionCode 21); visual smoke blocked by the phone PIN lock screen.

## [1.2.0] - 2026-12-22

Seamless theme loops, cleaner ping-pong camel/cows, and automatic language
pinning when downloading model packs. Version `1.2.0`, versionCode 20.

Release artifacts:
- `orb-voice-v1.2.0.apk`, **13,233,985 bytes**, SHA-256
  `c01aac4b46ad0068404aefe44a9751f6565d1873483fa52da1a62a9eb7862a96`
- `orb-voice-v1.2.0.aab`, **15,533,206 bytes**, SHA-256
  `ccc09b545dde79f3c5a999ef74b3b211c00ea172f219fec9ff1bf8fcf8df4c82`

### Changed
- **Seamless loop animation clock:** replaced the 24 s 0→1 repeating theme
  clock with a monotonic frame clock, so all theme animations keep running
  without snapping back at 24 s; traveling particles now wrap offscreen or fade
  smoothly at their own loop edges.
- **Camel & cows:** Warm Sand camel restored to the clean compact silhouette
  (removed stray long tail/ear strokes) with four individually stepping legs
  and a smooth left→right→left ping-pong walk that mirrors when turning around;
  Meadow cows also patrol back and forth with direction flip.
- **Shooting stars & other loops:** Galaxy/Midnight shooting stars use a hidden
  gap + sin fade in/out; cat crosses offscreen; butterflies, ZEN leaf and
  JUNGLE bird ping-pong; seeds, maple leaves, rain droplets, bubbles and beach
  foam fade at wraps; constellation lines breathe smoothly; tiny drifting dots
  and Porcelain curls use offscreen margins.
- **Model download language pinning:** single-language packs pin their language
  automatically after download; multi-language packs ask **Add languages to
  your keyboard?** with per-language checkboxes (already pinned shown, up to 5
  pins, preselect all that fit or primary only) and pin the chosen languages
  after verification. Installed packs with no pinned language are repaired
  once on launch so English + already-downloaded Persian both appear in the
  globe cycle. Translations added in en/fa/ar/tr/es/fr/de.

### Verification
- Local: **249 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **249 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 30 warnings**; script tests pass; `verify-apk.sh` passes debug
  (25,551,619 bytes, SHA-256
  `144919ddea7962f9ab94c3dd2a48b819305a7fd32f264899342d28b52e2fdf8f`) and
  release APKs; `jarsigner` verifies the AAB.
- Physical: release v1.2.0 (versionCode 20) installed over v1.1.1 on Redmi Note
  10 Pro (Android 13): Warm Sand 30 s frame montage confirmed camel
  left→right→left across the old 24 s reset point; multi-language language
  picker dialog verified; single-language pack started download without a
  dialog and cancel cleaned up.

## [1.1.1] - 2026-12-22

Touch-typing polish: word suggestions are now OFF by default and, when
enabled in Settings, appear in a strip above the microphone box without ever
shrinking or moving the mic box. Version `1.1.1`, versionCode 19.

Release artifacts:
- `orb-voice-v1.1.1.apk`, **13,234,010 bytes**, SHA-256
  `72a223b7e69c2a66ebd6880222aac0b7c72635b322d55a411422f87f8d5aaf29`
- `orb-voice-v1.1.1.aab`, **15,517,979 bytes**, SHA-256
  `a3e3f96c9f670055e3e59e3d44ae5b9f9f12b51d00e1f46666d53fb95516ba36`

### Changed
- **Word suggestions default OFF:** `suggestionsEnabled` now defaults to false
  (including reset), with a one-time migration that turns it off for existing
  installs; users can still enable it in Settings → Keyboard typing.
- **No mic-box jump/shrink:** the microphone box stays a constant 92 dp for
  touch typing; the optional suggestion strip (word suggestions, composing/CJK
  candidates, spell hint) now sits ABOVE the mic box. When suggestions or
  autocorrect are enabled, the strip's 34 dp height is reserved so the mic box
  and keys never move while typing. Only the emoji panel keeps the compact bar.
- **Copy:** Settings toggle description updated across all 7 locales to say
  suggestions appear in a strip above the microphone box.

### Verification
- Local: **242 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **242 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 30 warnings**; script tests pass; `verify-apk.sh` passes debug
  (25,280,479 bytes, SHA-256
  `078247630b8166bf70af1ee9cdbfbb2d75dd587ee469a1db18da0d2dc9dec33a`) and
  release APKs; `jarsigner` verifies the AAB.
- Physical: release v1.1.1 (versionCode 19) installed over v1.1.0 on Redmi
  Note 10 Pro (Android 13): migration turned suggestions off, typing showed no
  suggestions with full mic box, enabling the setting showed `the / ten / tea`
  in a strip above the full-size mic box without moving keys or mic box.

## [1.1.0] - 2026-12-22

Visual polish release: new product palette, redesigned Orb default theme,
frosted-glass keys/mic box, distinct mic-box vs keyboard scenes for all 30
themes, and living scene details. ARM Android 8.0+, non-debuggable R8-minified
build signed with the repository key. Installs as `io.github.codingparsa.orb`,
version `1.1.0`, versionCode 18.

Release artifacts:
- `orb-voice-v1.1.0.apk`, **13,233,984 bytes**, SHA-256
  `c2edaa6670e72da037a0ead5fab6d3a1da73b90395b79b5fad115b2e58506562`
- `orb-voice-v1.1.0.aab`, **15,517,494 bytes**, SHA-256
  `5ce5dab044bfb735586e7c2210b26e2b6480aa0ef5c3156825a314d3cd988481`

### Changed
- **New palette system & Orb redesign:** replaced the old coral/magenta/violet
  palette with a default **Aurora** identity (mint, teal, sky, indigo) plus
  selectable **Ember, Forest, Ocean, Graphite** app palettes, each with matching
  light/dark schemes and brand gradients. Settings → Appearance has a palette
  picker; the default Orb keyboard theme (palette, preview, scene and swatch)
  follows it; default accent is now Mint with a one-time migration from the
  old coral default. Filled CTA buttons use deeper gradients with verified
  >= 4.5:1 white-label contrast.
- **Distinct mic-box and keyboard scenes:** every one of the 30 themes now
  renders a complementary keyboard backdrop different from the microphone-box
  hero (e.g., Sand keeps the camel + sun in the mic box while the keyboard shows
  dunes/grass/ripples; Orb keeps the orb hero in the mic box while the keyboard
  shows ambient aurora curtains/stars; Porcelain mic blossoms/waves/clouds vs
  keyboard lattice/willow; Rain clouds/ripples vs window bokeh/droplets; Ocean
  jellyfish vs moonlit swells; Neon sun/grid vs light bars/rain, etc.).
- **Frosted glass & readability:** keyboard/photo backdrop blur on Android
  12+ with tinted scrim fallback on older APIs; translucent glass keys with top
  sheen and rim highlights; glass suggestion strip; glass mic box with cream
  sheen/rim while keeping the hero scene crisp; helper/quote/status copy stays
  readable in dark and light themes.
- **Living animation details:** articulated camel with four individually
  stepping legs, knee/foot lift, neck/head bob, tail swish and ground shadow;
  cows with individual leg gait, tail swish, ear flick and chewing; breathing
  orb hero; richer ambient keyboard scenes (bamboo, porcelain willow/lattice,
  Milky Way/constellations, coral/caustics, tent/embers, lantern garlands,
  torii/petal breeze, rock garden, neon rain/light bars, confetti, etc.).
- **Translations:** added palette/picker strings and labels across all 7 app
  locales (en/fa/ar/tr/es/fr/de); fixed Persian Graphite label.

### Verification
- Local: **240 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **240 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 30 warnings**; script tests pass; `verify-apk.sh` passes debug
  (25,591,188 bytes, SHA-256
  `369dff300a16e535221c661ef16563bc0915fb7560bfb34aa4edd6869506f8fc`) and
  release APKs; `jarsigner` verifies the AAB.
- Physical: **Redmi Note 10 Pro (Android 13)** was unlocked and visually
  exercised with release v1.1.0 (versionCode 18 installed over v1.0.0): Aurora
  Home/Settings, Ember palette switch, light Porcelain glass keyboard, dark
  Orb glass keyboard, Warm Sand camel mic box vs dune keyboard backdrop,
  Persian RTL text, readable gradient CTA. Animation confirmed across frames;
  MIUI reverted default IME after `adb install -r` and Orb was re-selected.

## [1.0.0] - 2026-12-22

First stable release: final hardening, security/privacy audit and signed Play
AAB. ARM Android 8.0+, non-debuggable R8-minified build signed with the
repository key for update continuity. Installs as `io.github.codingparsa.orb`,
version `1.0.0`, versionCode 17.

Release artifacts:
- `orb-voice-v1.0.0.apk`, **13,201,230 bytes**, SHA-256
  `294a84ef0233f8da9099c0ba2e6a9e251f8d61b21f825f97323bb5db3d6b0ade`
- `orb-voice-v1.0.0.aab`, **15,465,075 bytes**, SHA-256
  `0c289f1b18254c35ef8da1eb68613ae1ac751a067960f53d912ac5ae5a8dcd89`

### Hardening
- Added explicit `backup_rules.xml` and `data_extraction_rules.xml` excluding
  all app data from cloud backup/device transfer; manifest references both plus
  `allowBackup=false`.
- Accent color now applies to all 30 animated themes with computed readable
  `onAccent`; added palette contrast tests for every theme.
- Added zero-size Canvas guards in scene renderers; replaced deprecated
  `quadraticBezierTo` with `quadraticTo`.
- Cleared Lint warning for intentional IME lifecycle owner and unused color
  resource; fixed Compose modifier ordering/int-state hint.
- Built signed `app-release.aab` for Google Play upload (same key as APK);
  added `docs/PLAY_RELEASE.md` with upload/signing/privacy checklist.
- Google Play publication itself was not possible here because no Play Console
  account/service-account credentials or private upload key are present.

### Verification
- Local: **235 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **235 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 31 warnings**; script tests pass; `verify-apk.sh` passes debug
  (25,231,320 bytes, SHA-256
  `b7cfb1c574375e6b39615d74d83fd5794c0a3dc3fd7ffc772a7bd4645ee4101e`) and
  release APKs; `jarsigner` verifies the AAB.
- Physical: release v1.0.0 installed via adb on Redmi Note 10 Pro (Android 13,
  versionCode 17); visual smoke blocked by PIN lock screen.

## [0.3.3] - 2026-12-22

30 animated keyboard themes, mic-box scenes, full-keyboard backdrops and
theme-matched key sounds. Pre-release, ARM Android 8.0+, non-debuggable
R8-minified build signed with the committed pre-release key. Installs as
`io.github.codingparsa.orb`, version `0.3.3`, versionCode 16.

Release artifact: `orb-voice-v0.3.3.apk`, **13,200,081 bytes**, SHA-256
`1ec9ca001695774db7270d0541b78d76696edbc8175b234dd59da2257aa4a226`.

### Changed

- **30 animated themes** (legacy keys preserved): default **Orb Signature**
  (cosmic aurora, glowing orb, rotating orbit rings, stardust), Ink, Porcelain,
  Midnight Blue, Warm Sand (desert/camel), High Contrast, plus Nature Meadow
  (sun/clouds/hills/grass/grazing walking cows/butterflies), Campfire (pines,
  flickering flames, logs, embers, smoke; side flames in mic box), Aquarium
  (light rays, sand, seaweed, swimming fish, bubbles; water/fish visible through
  translucent keys), City Traffic (skyline windows, street lights, scrolling
  road, driving cars), Cozy Cat (jumping cat chasing butterfly, yarn, paw
  prints), Rainy Window (clouds, rain, sliding droplets, ripples, lightning),
  Autumn Leaves, Cherry Blossom, Deep Ocean (jellyfish, rays, fish), Galaxy
  (nebula, ringed planet, shooting star), Northern Lights, Firefly Forest,
  Winter Snow (snowy pines, cozy cabin/smoke, snowflakes), Zen Koi Pond
  (ripples, circling koi, bamboo, lily pad, drifting leaf), Beach Waves,
  Coffee Break (cup/steam/beans/bokeh), Neon Cyberpunk (perspective grid, neon
  sun), Candy Clouds, Tropical Jungle (waterfall, leaves, vines, bird,
  fireflies), Volcano Lava, Circuit Pulse, Floating Lanterns, Meditation
  Mandala, Dawn Birds.
- **Rendering:** `KeyboardThemeSpecs` provides per-theme palettes/previews/sound
  mappings; `KeyboardThemeScene.kt` draws procedural Compose Canvas scenes from
  a shared 24 s `InfiniteTransition` clock (state read inside draw). Same scene
  renders inside the rounded **microphone box** (`MicBoxThemeScene`, with
  readability scrim + glass sheen below quote transitions/text) and across the
  **full keyboard** (`KeyboardThemeBackdrop`, behind translucent keys) so fish
  swim between keys, cars drive behind City keys, leaves/snow/petals/light
  rays/lanterns span the board, etc. Keys are translucent for scene themes
  (except High Contrast); gradient/photo background overrides still work with
  reduced scene alpha.
- **Theme-matched key sounds:** generated 30 short mono 22.05 kHz WAVs
  (`res/raw/theme_<key>.wav`, ~153 KB total) locally with no external audio
  assets; `OrbImeService` loads them in a `SoundPool` and
  `ImeController.onTypingFeedback` passes the active theme; playback respects
  ringing mode; key click sound remains OFF by default. Subtitle updated to
  "Play the active theme's key sound while typing (silent mode is respected)."
- **Settings:** Theme picker now shows a live animated preview of the selected
  theme plus horizontal theme chips with gradient swatch dots (30 localized
  labels added for all 7 app locales).
- Added `docs/specs/orb-v0.3.3-animated-themes.md`.

### Verification

- Local: **234 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **234 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 35 warnings**; script tests pass; `verify-apk.sh` passes for
  debug (25,230,025 bytes, SHA-256
  `3e35ba28ffbc574d3d2db2490bb0728135738622449137b7e1b8f1ab0e92fd62`) and
  release APKs (30 theme WAVs bundled).
- New coverage: 30+ unique theme keys/labels round-trip, ORB default/fallback,
  and all 30 `theme_<key>.wav` files exist.
- **Physical phone:** release v0.3.3 (versionCode 16) installed via adb on
  Redmi Note 10 Pro (Android 13); visual smoke test was blocked by the phone
  PIN lock screen.

## [0.3.2] - 2026-12-22

Massive multilingual quote content pass across all 72 canonical keyboard
languages. Pre-release, ARM Android 8.0+, non-debuggable R8-minified build
signed with the committed pre-release key. Installs as
`io.github.codingparsa.orb`, version `0.3.2`, versionCode 15.

Release artifact: `orb-voice-v0.3.2.apk`, **13,006,939 bytes**, SHA-256
`e5b9c45fa3d3ce3e4dcfb02c0e1221b8730c435c983d6491ae7ef72250289f6c`.

### Changed

- **Quote content overhaul — 72 decks, 140,683 quotes total (previously 20 decks
  with 4-9 quotes in most languages and nothing in 52 keyboard languages):**
  - English **10,051** (Sagius CC BY 4.0 public-domain philosophers upgraded to
    4,069 with stronger modern readability filters; plus 5,982 reputable-author
    historical quotes from `m-ric/english_historical_quotes`, MIT; archaic
    fragments, profanity, URLs and low-credibility authors filtered; deduped
    and shuffled).
  - Persian **5,403**: existing curated prose + filtered MaralGPT Persian
    quotes (MIT) + 4,964 curated core quotes localized to Persian with localized
    author names; all Latin fragments, literal escapes, poetry authors
    (Hafez/Saadi/Rumi/Khayyam/Ferdowsi/Attar/Nizami/Saib) and self-help
    clichés removed; punctuation normalized; three corrupt hybrid rows fixed.
  - Spanish **12,391** (Sagius + INNER ATLAS/Wikiquote sourced visible records
    + localized core), German **7,102**, Portuguese **5,611**, French **5,236**,
    Italian **5,061**.
  - Arabic 4,994; Turkish 4,987; Hebrew 4,986; Ukrainian 4,979; Urdu 4,977;
    Polish 4,969; Korean 4,964; Hindi 4,964; Russian 4,949; Japanese 4,943;
    Dutch 4,918; Indonesian 4,819; Chinese 4,649.
  - All **52 additional keyboard languages** now have their own deck (500 or
    ~374-499 after script filtering): af, am, as, az, ba, be, bg, bn, bs, cs,
    da, el, et, fi, gu, hr, hu, hy, is, ka, kk, km, kn, ku, ky, lo, lt, lv, mk,
    ml, mn, mr, ms, my, no, or, pa, ro, si, sk, sl, sq, sr, sv, ta, te, tg, th,
    tk, tt, uz, vi.
  - Quality filters: clean complete modern sentences 25-175 chars, no
    literal escapes/URLs/profanity, one `text<US>author` per line, dedupe by
    normalized text, non-Latin script check (reject leftover Latin text),
    RTL punctuation normalization, localized author names, deterministic
    shuffle. `QuoteCatalog` lazy per-language loading unchanged.
  - `scripts/verify-apk.sh` updated to expect all **72** quote decks. NOTICE,
    `assets/licenses/NOTICE.txt` and bundled `res/raw/notices.txt` now credit
    Sagius (CC BY 4.0), m-ric (MIT), INNER ATLAS/Wikiquote (CC BY-SA 4.0),
    nassimjp (MIT) and MaralGPT (MIT), and transparently note localized core
    translations.

### Verification

- Local: **232 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **232 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 35 warnings**; script tests pass; `verify-apk.sh` passes for
  debug (24,969,889 bytes, SHA-256
  `4a2d25c671845cd14c6501442b18260dac5f14b410c95e6f988584dc81310ecc`) and
  release APKs (checks 72 quote decks).
- New coverage: every catalog language resolves to a non-empty deck; dense
  thresholds for en/fa/18 major languages and >=300 for all 52 additional
  decks; clean line format/no duplicates/no escapes; Persian no-Latin/banned-
  poetry guard.
- **Physical phone:** release v0.3.2 installed on Redmi Note 10 Pro (Android
  13, versionCode 15); visual smoke test was blocked by the PIN lock screen, so
  UI behavior relies on the unchanged v0.3.1 UI plus the new asset tests.
- **Honest limit:** 5,000-20,000 genuinely original, human-reviewed quotes do
  not exist in clean public sources for all 72 languages; major languages now
  reach ~4.6k-12.4k, and minority keyboards receive 374-500 filtered
  localizations of the curated core rather than machine-generated filler.

## [0.3.1] - 2026-12-22

Whole-bar mic surface, localized recording status, inline author/BiDi, backspace
boost bar and optional default-off autocorrect. Pre-release, ARM Android 8.0+,
non-debuggable R8-minified build signed with the committed pre-release key.
Installs as `io.github.codingparsa.orb`, version `0.3.1`, versionCode 14.

Release artifact: `orb-voice-v0.3.1.apk`, **7,424,645 bytes**, SHA-256
`5f1cc8ced48ead97652088a4d07e4bcc85fb50fd5a8b323e761e51b6558f9e92`.

### Changed

- **Whole voice/quote bar is the mic button.** Removed the 58 dp mic bubble and
  `VoiceBubble`; the full-width/height rounded bar now handles tap anywhere
  (hands-free), hold anywhere (push-to-talk; release stops), tap/hold while
  recording (stop) and fan-collapse while fan is open. Clickable children
  (support slide, separate voice-language bubbles) keep their own clicks via
  unconsumed-down gesture handling. Surface tint/border reflects
  pressed/recording/loading/finishing (recording follows mic level). Quotes and
  helper text are centered with almost the full bar width; “Fan side” replaces
  the old “Voice bubble side” label for the fan/quick-bubble side.
- **Recording/status copy localized to keyboard language.** `voice_hints.txt`
  extended to 15 US-separated fields for 20 languages adding
  listening/speakNow/finishing/composing/loadingEngine/loadingModel/problem/
  retry/touchReady/addModel; `VoiceHint`/`VoiceHintCatalog` parse them and
  `VoiceBar` uses them for recording, loading, finishing, error/retry,
  touch-ready and add-model states, with app-UI fallback for uncurated
  languages. “Tap the bubble…” wording changed to “Tap here…”.
- **Inline author + auto-fit quotes.** Author is appended after the quote with a
  non-breaking space in accent color (no dash, no separate author line).
  `TextMeasurer` auto-fits quote+author from preferred 12.5–14.5 sp down to
  10.5 sp within 4 lines (3 compact) and the slide height, so long quotes stay
  readable with author visible.
- **BiDi fixes for Persian.** `TextStyle(textDirection = Rtl)` is used for RTL
  quote/helper/support text so trailing Persian punctuation sits on the left of
  centered sentences. `BidiText.isolateLatinRuns` wraps Latin/digit phrases
  (grouping spaces between Latin words) in LRI…PDI inside RTL copy, keeping
  “Orb” intact in Persian support/helper text and keeping mixed authors in
  order; transcript direction is detected from content. Cleaned three corrupt
  Persian deck rows (hybrid Latin fragments/literal `\r\n`) and added a test
  blocking Latin fragments in the Persian deck.
- **Backspace boost bar.** Holding Backspace shows a thin bar at the bottom of
  the key; dragging left fills it 0–100% over 4 steps
  (`BackspaceRepeat.boostProgress`) matching the existing deletion acceleration.
- **Optional non-destructive Autocorrect toggle.** Settings → Keyboard typing
  now has an **Autocorrect** toggle, default **OFF**; it never rewrites text.
  When ON, a misspelled word after space shows the existing tappable
  `Maybe: …` chip (tap to apply; ignoring twice learns the typed word). When
  OFF, no hint/chip appears and words are learned normally. Translated in all
  7 app locales.

### Verification

- Local: **231 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **231 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 35 warnings**; script tests pass; `verify-apk.sh` passes for
  debug (17,769,608 bytes, SHA-256
  `2ce546fa30da4b84fcb6a9d1bfed270b521eeddb638564352f61c96e424694a8`) and
  release APKs.
- New coverage: 20-language status/helper translations, BiDi Latin-run
  isolation/idempotence/RTL detection, backspace boost progress boundaries,
  Persian deck no-Latin/escape guard, autocorrect default-off/no-hint and
  optional on/hint behavior.
- **Physical Redmi Note 10 Pro (Android 13):** whole-bar rounded mic surface
  (no bubble) rendered; Persian recording overlay showed localized status
  (`دارم گوش می‌دم…` / `حالا حرف بزن · برای پایان بزن یا رها کن`); inline author
  in accent color with Persian period on left of centered quote; backspace
  hold/drag showed filling boost bar at bottom of key; Settings showed
  Autocorrect OFF by default and Fan side labels.

## [0.3.0] - 2026-12-22

Centered keyboard-language copy, language chip removal, full-bar quote
transitions, language-specific symbols/digits and smart typing flow.
Pre-release, ARM Android 8.0+, non-debuggable R8-minified build signed with the
committed pre-release key. Installs as `io.github.codingparsa.orb`, version
`0.3.0`, versionCode 13.

Release artifact: `orb-voice-v0.3.0.apk`, **7,405,291 bytes**, SHA-256
`f6c1ad20e7536f033323bb770001c568055544b9c2b4ed50e9db8c3dfb2fb83d`.

### Changed

- **Helper, support and quotes: keyboard language + centered.** The first-use
  helper, periodic support request and quote slides all use the active
  keyboard language and are center-aligned (text, author and support CTA). Quote
  authors are shown only in accent color; the `—` prefix was removed. Support
  slide/CTA strings now come from `voice_hints.txt` per keyboard language (app
  UI fallback for uncurated languages).
- **Language chip removed.** The circular `EN`/`FA` shortcut beside the mic is
  gone. The language/Orb-settings fan opens by **long-pressing the globe key**
  (short tap still cycles pinned languages).
- **Quote transitions cover the full voice bar.** `QuoteBarEffectOverlay` is
  rendered as the bottom layer of the voice-bar section, with text, quick
  bubbles and the mic drawn above it, so the 24 transition effects span the full
  width/height and pass behind the mic. The bar is clipped so effects do not
  bleed into the keys.
- **Language-specific symbols & digits.** `symbolsRows`/`symbolsBottomRow`
  accept the keyboard language and digit preference:
  - Persian/Urdu/Arabic/Sorani show `؟ ، ؛ ٪ «»` with `،` bottom-row comma
    (long-press `,`); English/French/Spanish symbol pages no longer include
    Persian punctuation.
  - Persian/Urdu digits `۱۲۳۴۵۶۷۸۹۰`, Arabic/Sorani `١٢٣٤٥٦٧٨٩٠` by default;
    long-press offers the other digit script.
  - Spanish adds `¿¡`; Russian/Ukrainian add `№`; non-RTL pages use `‰`/`§`
    instead of Arabic `٪`/`؛` while keeping all ASCII punctuation reachable.
  - New Settings → Keyboard typing **Persian digits** toggle, default **ON**
    (`keyboard_persian_digits`), switchable to English digits; translated in
    all 7 app locales.
- **Smart typing flow (Gboard-style):**
  - Space in the symbols panel inserts a space, returns to letters and resets
    to symbol page 0 (auto-capitalization from the punctuation is preserved).
  - Enter in the symbols panel performs the action/newline and returns to
    letters on page 0.
  - Double-space period now also auto-capitalizes the next sentence; sentence
    punctuation `.!?؟` already schedules Shift and continues to do so from
    symbol keys.
  - Long-press commune/digit popups, shift double-tap caps lock,
    hold-to-repeat/accelerating backspace, suggestions/personal model, swipe
    (optional), emoji recents/search and mixed voice+typing remain.
- Added spec `docs/specs/orb-v0.3.0-centered-quotes-symbols.md`.

### Verification

- Local: **226 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **226 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 35 warnings**; script tests pass; `verify-apk.sh` passes for
  debug (17,598,044 bytes, SHA-256
  `124f1aa37b19459779ccb22540f4ed49dc41596bed9c6624f93363d33f9050f6`) and
  release APKs.
- New coverage: language-specific symbols (English excludes `؟،؛٪«»`, Persian
  has them + Persian digits by default and English digits when toggled),
  Arabic-Indic/Urdu digits, Spanish inverted punctuation, long-press digit
  alternates, symbols+space returning to letters, symbols+Enter returning,
  double-space auto-capitalization, Persian digit input, Persian-digits setting
  default/setter/reset.
- **Physical Redmi Note 10 Pro (Android 13):** helper/quotes centered in FA and
  EN with author accent only; no language chip; long-press globe opens the
  EN/FA/settings fan; FA symbols show `؟ ، ؛` + Persian digits and `؟` + space
  returns to letters; EN symbols have no Persian punctuation; Settings shows
  Persian digits toggle ON; screen-recorded transition frames show lightning
  spanning the full voice bar behind the mic. 48-hour helper expiry remains
  unit-tested.

## [0.2.9] - 2026-12-22

Localized helper + first-2-days helper hint. Pre-release, ARM Android 8.0+,
non-debuggable R8-minified build signed with the committed pre-release key.
Installs as `io.github.codingparsa.orb`, version `0.2.9`, versionCode 12.

Release artifact: `orb-voice-v0.2.9.apk`, **7,404,005 bytes**, SHA-256
`e49baadceb97ac1fe2dec0e64ee46947a638a60da8d8a938f3af4f89877a8ec9`.

### Changed

- **Voice helper text uses the active dictation language:** added
  `assets/keyboard/voice_hints.txt` with native-script helper strings for 20
  languages (en, fa, ar, tr, es, fr, de, ru, it, pt, zh, ja, ko, hi, ur, he,
  nl, pl, uk, id; aliases ar-*/zh-*/ja-* supported). Fallback is the app UI
  string for languages without a curated hint.
- **Helper only during the first 2 days after first use:** `ImeController`
  stores `helper_first_seen_at` in private prefs on first initialization;
  `HelperHintRules` allows the 3.2 s helper only when
  `0 <= now - firstSeenAt <= 48h`. After 48 hours the helper never appears and
  the quote slideshow (if enabled) starts immediately. On each active language
  change within the first 2 days, the helper briefly reappears in that
  language.
- Natural Persian helper wording: `نگه دار تا حرف بزنی · %s` and
  `یه بار بزن شروع می‌شه، باز بزن تموم می‌شه` (replacing the awkward
  “دست‌آزاد / تپ کن” copy; app-UI Persian fallback strings updated too).
- **No more empty gap above the keys:** keyboard header height is constant at
  92 dp for keys/symbols. When suggestions/hints/composing are shown, the
  34 dp suggestion strip + 58 dp voice bar fill it; otherwise the voice bar
  expands to 92 dp and touches the keys, giving quotes an 84 dp readable block
  (up to 4 lines, 12.5–14.5 sp) with no app-resize jump.
- **Slower, readable quote rotation:** dwell time is now **15–22 seconds**
  scaling with quote length (`15000 + 40 ms/char`, capped at 22000), up from
  8 s; support slide 15 s.
- `verify-apk.sh` allows the new `assets/keyboard/voice_hints.txt` asset.

### Verification

- Local: **220 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **220 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 35 warnings**; script tests pass; `verify-apk.sh` passes for
  debug (17,923,874 bytes, SHA-256
  `34bc8cf6886fd6305dc3ffca91a42fc3297e589f8863d18039e3d8be9ff2f09f`) and
  release APKs.
- New coverage: helper translations for all 20 languages/aliases, malformed
  hint lines ignored, and 2-day window boundaries (0, 24 h, 48 h, 48 h + 1 ms,
  clock rollback).
- **Physical Redmi Note 10 Pro (Android 13):** English helper copy in English;
  Persian keyboard with English app UI shows natural Persian helper copy
  (`نگه دار تا حرف بزنی · فارسی` / `یه بار بزن شروع می‌شه، باز بزن تموم می‌شه`);
  idle voice/quote bar fills the old strip gap with larger 4-line quotes;
  typing shows suggestions strip while total keyboard height stays stable;
  quote rotation with longer dwell observed. 48-hour expiry was unit-tested,
  not physically waited.

## [0.2.8] - 2026-12-22

Toolbar cleanup + heavy quote decks. Pre-release, ARM Android 8.0+,
non-debuggable R8-minified build signed with the committed pre-release key.
Installs as `io.github.codingparsa.orb`, version `0.2.8`, versionCode 11.

Release artifact: `orb-voice-v0.2.8.apk`, **7,402,544 bytes**, SHA-256
`480de4bc3258f7ae307af838db5d82bf78bea864969f63a7bc6007136d4e5ec1`.

### Removed

- **Cursor arrows, clipboard button and in-keyboard clipboard action strip.**
  System text selection/copy/paste and finger cursor dragging already cover
  this; removing them frees the whole voice-bar width for quotes.

### Changed

- **Quote decks rebuilt as heavy prose/aphorism collections (no poetry):**
  - English: **4,222** quotes from *Sagius Philosopher Quotes*
    (`gmalmeida/philosopher-quotes`, CC BY 4.0), public-domain authors who
    died ≤1955 (Nietzsche, Schopenhauer, William James, Emerson, Thoreau,
    Seneca, Plato, Schopenhauer, Freud, etc.), filtered to ≤170 chars,
    deduplicated and shuffled.
  - Persian: **490** prose/translation aphorisms from
    `nassimjp/pashto-quotes-dataset` (MIT), filtered to remove classical
    poetry (Hafez, Saadi, Rumi, Khayyam, Ferdowsi…), Pashto text, unknown
    authors and self-help/business clichés; keeps Nietzsche, Schopenhauer,
    Goethe, Tolstoy, Dostoevsky, Camus, Sartre, Freud, Jung, Yalom, Rollo May,
    Marcus Aurelius, Seneca, Socrates, Plato, Spinoza, Bacon, Montaigne, etc.
  - Other language decks trimmed to prose/proverbs/aphorisms only (no
    classical poems/haiku/ghazals).
- **Per-language `.txt` quote assets** under `assets/keyboard/quotes/<lang>.txt`
  with lazy loading per active keyboard language; adaptive 2–3 line typography
  (10–13 sp) in a 50 dp block.
- Attribution added to `NOTICE`, `assets/licenses/NOTICE.txt` and bundled
  `res/raw/notices.txt`.

### Verification

- Local: **218 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **218 tests, 0 failures, 0 errors, 0 skipped** with host engine; lint
  **0 errors, 33 warnings**; script tests pass; `verify-apk.sh` passes for
  debug (17,578,836 bytes, SHA-256
  `49d3cfea6af7bf1ee892b150c327564a6ebde85bc738d5992d4263dfce0dd8d7`) and
  release APKs (now checks 20 quote decks).
- **Physical Redmi Note 10 Pro (Android 13):** toolbar gone; Persian deck shows
  heavy prose (`نیچه`/`شوپنهاور` etc.) instead of Hafez; English deck shows
  Porphyry/Einstein/etc from the large dataset; adaptive 2–3 line quotes fit
  without overlapping the chip/mic.
- **Honest limit:** 5,000–10,000 genuinely high-quality, non-duplicate,
  properly attributed quotes per language are not available from clean
  public-domain sources; English is near 5k and Persian is 490 heavy prose
  lines (27× the previous 18), without machine-generated filler.

## [0.2.7] - 2026-12-22

Physical-pass + Support screen inset fix. Pre-release, ARM Android 8.0+,
non-debuggable R8-minified build signed with the committed pre-release key.
Installs as `io.github.codingparsa.orb`, version `0.2.7`, versionCode 10.

Release artifact: `orb-voice-v0.2.7.apk`, **7,199,980 bytes**, SHA-256
`1f73350e592f4594b9f8d309f3c3609a56c25df4057c67f2c787b0c091ac517f`.

### Fixed

- **Support screen top inset:** `SupportScreen` now applies
  `statusBarsPadding()`, so the Back button and "SUPPORT ORB / Buy me a coffee"
  header no longer overlap the status bar on edge-to-edge devices.

### Verified on physical phone (Redmi Note 10 Pro, Android 13)

- Fresh install + official English (`en-ru-uk`) and Persian (`fa`) model
  downloads succeeded; auto-pinned languages worked.
- Idle helper tip fades into the original-language quote slideshow: English
  Shakespeare quotes (`To thine own self be true`, `All the world's a stage`,
  `There is nothing either good or bad…`) and Persian Hafez quotes
  (`الا یا ایها الساقی…`, `دوش دیدم که ملائک…`) aligned correctly RTL.
- Rotation observed every ~8 s; screen-recording frames confirmed a procedural
  transition effect (rising bubbles) between quotes with no overlap/crash.
- Settings shows the `Quotes & support` toggle and the `Support Orb` card;
  Support screen renders all four address cards, and **Copy address** changes
  to **Copied** for the TRON address; BNB/Ethereum/Bitcoin labels and addresses
  match `SupportInfo`.
- Top inset fix visually verified (Back chip and header clear of status bar).

### Verification

- Local: **218 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **218 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh`; lint **0 errors, 33 warnings**; script tests
  pass; `verify-apk.sh` passes for debug (17,350,188 bytes, SHA-256
  `802cdc6609d7a11bc2c68b735a8d7c7639386723c7fb2a380fac1da7670d95e6`) and
  release APKs.
- Support message-every-50-quotes counter/rule is unit-tested; the 50-slide
  physical wait was not separately completed (pending if desired).

## [0.2.6] - 2026-12-22

Idle quote slideshow, minimal transitions and optional support. Pre-release, ARM
Android 8.0+, non-debuggable R8-minified build signed with the committed
pre-release key. Installs as `io.github.codingparsa.orb`, version `0.2.6`,
versionCode 9.

Release artifact: `orb-voice-v0.2.6.apk`, **7,199,994 bytes**, SHA-256
`609034017ed9b3921027709a356cc2c5a6fc93e984519e17bccae7a1d3b65653`.

### Added

- **Original-language quote slideshow** in the idle voice-bar slot after the
  transient helper tip: **163 short quotes across 20 curated language decks**
  (`en`, `fa`, `ar`, `tr`, `es`, `fr`, `de`, `ru`, `it`, `pt`, `zh`, `ja`,
  `ko`, `hi`, `ur`, `he`, `nl`, `pl`, `uk`, `id`) in their original scripts
  with author attribution (classic/public-domain texts and proverbs; no
  wrong-language fallback, `ar-*`/`zh-*`/`yue`/`ja-*` aliases supported).
  Quotes rotate slowly (~8 s) in the active keyboard language and respect RTL.
- **24 distinct minimal procedural Canvas transitions** between quotes:
  lightning, fire, wind, rain, snow, ripple, wave, aurora, stardust, petals,
  pixels, smoke, comet, prism, ink, confetti, bubbles, feathers, circuit,
  sand, leaves, bloom, orbits and shimmer. No external animation assets or
  SDKs; consecutive slides never repeat the same effect.
- **Optional support slide every 50 quotes** (persisted counter in private
  prefs): a warm “buy me a coffee” message in the app UI language; tapping it
  opens the new **Support Orb** screen with four public donation addresses
  (TRON `USDT/TRC-20`, BNB Smart Chain `USDT/BEP-20`, Ethereum `ETH/ERC-20`,
  Bitcoin `BTC`) with one-tap **Copy address** buttons. No wallet integration,
  network calls, tracking or ads.
- **`Quotes & support` Settings toggle** (default on) to disable the idle
  quote/support slot; Support screen is also reachable from Settings via a
  Support card.
- All new UI copy translated across the 7 app UI locales.

### Verification

- Local: **218 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **218 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh` (`NativeBridgeHostTest: tests=9 skipped=0
  failures=0 errors=0`); lint **0 errors, 33 warnings**; script tests (13 + 3 +
  15) pass; `verify-apk.sh` passes for debug (17,533,729 bytes, SHA-256
  `5e25bcfd827534829b99966f9c2516662752069c9841e90b064e0fa72f934128`) and
  release APKs (updated to allow `assets/keyboard/quotes.json`).
- New coverage: quote catalog parsing/163 quotes/20 languages/aliases/safe
  malformed data, 24 non-repeating transition effects, support-every-50 rule,
  settings `quotesEnabled`, and exact owner donation addresses/labels.
- **Physical v0.2.6 pass pending:** the phone disconnected during the final
  build. Quote slideshow/transition rendering, support slide after 50 quotes
  and the Support screen copy flow are build/unit-verified and remain owner
  checks in `docs/REAL_DEVICE_CHECKLIST.md`.

## [0.2.5] - 2026-12-22

Keyboard chrome, Enter and symbols polish release. Pre-release, ARM Android
8.0+, non-debuggable R8-minified build signed with the committed pre-release
key. Installs as `io.github.codingparsa.orb`, version `0.2.5`, versionCode 8.

Release artifact: `orb-voice-v0.2.5.apk`, **7,177,258 bytes**, SHA-256
`062ecf34f77c9b25c3bfb461a2284d221766bd3ab83b7b32ddd811095d4b2e18`.

### Changed / Fixed

- **Language chip & fan:** replaced the tiny overlay badge with a 34 dp
  language circle aligned beside the 36 dp mic bubble (left of mic by default,
  mirrored right of mic when Voice bubble side = Left). Tapping it opens a
  side-anchored fan of pinned languages + Settings on the same side (right for
  right-thumb default, mirrored left in left-handed mode), arranged in one row
  for up to 3 items or two compact rows for 4–6 so all satellites stay in the
  thumb-side half even on 320 dp screens. Removed the dark scrim behind the
  fan and added a smooth fade/expand animation. No overlay permission added.
- **Transient helper copy:** idle `Hold to speak … / Tap for hands-free …`
  text now appears briefly (~3.2 s) on first show/language change and fades
  out completely; live transcript, loading/error states and no-model guidance
  remain continuously visible.
- **Cursor/clipboard tools:** moved the left/right cursor arrows and clipboard
  button from the suggestion strip into the voice bar on the side opposite the
  mic (mirrored in left-handed mode); suggestions now use the full strip width.
  Tapping clipboard opens the Copy/Cut/Paste/Select-all row in the strip;
  opening the fan, typing or hiding tools closes it.
- **Enter newline fix:** added `EnterKeyPolicy` — multiline editors always
  resolve Enter to newline even when they report `SEND`/`DONE`/unspecified
  (Telegram reports `inputType=0x24001` multiline with `DONE`), while
  single-line fields keep explicit Search/Go/Send/Next/Done actions. Failed
  editor actions fall back to newline instead of raw ENTER that closed some
  keyboards.
- **Two-page symbols:** added `KeyAction.SymbolsPage` and a `#+=` / `123`
  toggle in the symbols bottom row. Page 1 has digits + common/Persian
  punctuation; page 2 has the remaining standard ASCII punctuation plus
  currency/math/copyright symbols (`~`|•√π÷×±٪%`, `£¢€¥^°={}\`, `©®™✓[]<>؛`).
  All standard ASCII punctuation and digits are now reachable.

### Verification

- Local: **212 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **212 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh` (`NativeBridgeHostTest: tests=9 skipped=0
  failures=0 errors=0`); lint **0 errors, 32 warnings**; script tests (13 + 3 +
  15) pass; `verify-apk.sh` passes for debug (17,404,587 bytes, SHA-256
  `bd0bbbb92df5e72112491d2882eaabfd42df3f0e19f0ff3c3eccadd561f72647`) and
  release APKs.
- New coverage: side-fan geometry/mirror/no-overlap, two-page ASCII+extra
  symbols coverage, symbols page toggle, EnterKeyPolicy for multiline and all
  single-line IME actions.
- **Physical Redmi Note 10 Pro (Android 13) pass:** right and left-handed chip
  and fan placement (FA/EN/settings), no scrim, transient helper removed after
  ~3.2 s, tools/clipboard row, Enter inserts newline and keeps keyboard open,
  both symbol pages rendered/toggled, Telegram EditorInfo inspected and fixed.

## [0.2.4] - 2026-12-22

Typing-fluency and voice-insertion bug-fix release. Pre-release, ARM Android
8.0+, non-debuggable R8-minified build signed with the committed pre-release
key. Installs as `io.github.codingparsa.orb`, version `0.2.4`, versionCode 7.

Release artifact: `orb-voice-v0.2.4.apk`, **7,160,880 bytes**, SHA-256
`e170c489627f2343777eebf2a741b1ca7d78b6d97add113af32535e842136bff`.

### Fixed

- **No more automatic word replacement.** `finishCurrentWord` now always
  commits exactly what was typed; the Settings "Autocorrect" toggle was
  removed and legacy `autocorrectEnabled=true` prefs are ignored. Suspicious
  words only get the non-destructive `Maybe: …` hint (explicit tap required).
- **No accidental swipe completions.** Swipe typing is off by default
  (`keyboard_swipe_v2` pref, existing installs default off). When enabled it
  requires >18 dp movement to start and >=72 dp accumulated travel; shorter
  finger jitter falls back to the originally pressed key instead of decoding a
  wrong word.
- **Dropped touches in key gaps/edges.** `nearestHitBoxIndex` maps any touch
  inside the keyboard area to the nearest key, eliminating dead zones between
  keys and padding. Keys without alternate popups plus Space/Enter/Shift/
  Backspace fire on pointer-down for immediate feedback; Backspace deletes
  immediately and then repeats with drag acceleration; popup keys still wait
  for release so long-press works.
- **Typing lag / key grid recomposition.** Key rows and callbacks are stable
  remembered Compose state (`KeyGridRows`, `KeyCallbacks`), swipe centers are
  precomputed, and the pointer loop no longer recomputes rect centers per
  gesture.
- **Suggestion speed.** `SuggestionEngine` now uses a sorted prefix index
  (binary search prefix range) and reusable DP row buffers for bounded
  Damerau-Levenshtein scans, and skips typo scans for 1-2 character prefixes.
- **Voice dictation copying instead of inserting.** `ImeController` now adopts
  a non-null `InputConnection` delivered in `onStartInputView`/`onWindowShown`
  (and lazily in `ensureCaptureEditor`), keeping wrapper identity stable so a
  live field is recognized at finish. `OrbEditor.finish` treats null cursor
  queries as unknown and tolerates case-only composing-span changes; only a
  stale connection or visibly moved/replaced span falls back to clipboard.

### Verification

- Local: **209 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **209 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh` (`NativeBridgeHostTest: tests=9 skipped=0
  failures=0 errors=0`); lint **0 errors, 32 warnings**; script tests (13 + 3 +
  15) pass; `verify-apk.sh` passes for debug (17,311,484 bytes, SHA-256
  `1696650be58f080c451336819c55488ee4a18d33edc1e7fa40f5e03d882b4fff`) and
  release APKs.
- New coverage: gap/edge hit mapping, swipe jitter thresholds, legacy
  autocorrect pref no-rewrite, `OrbEditor` null cursor queries and
  case-transformed composing spans, plus all prior personal-model/typing tests.
- **Physical Redmi Note 10 Pro (Android 13) pass:** tap in gap between `q`/`w`
  inserted `q`; 40 rapid taps (`q`×20, `e`×20) in 1.47 s inserted all 40 chars;
  Backspace drag hold deleted 41 chars; `teh ` stayed unchanged with
  `Maybe: the`; dictation in Google Messages inserted `Hello world, this is a
  voice typing test.` with no `Copied` banner.

## [0.2.3] - 2026-12-21

Personal-learning release (Phase 1) for the touch keyboard. Pre-release, ARM
Android 8.0+, non-debuggable R8-minified build signed with the committed
pre-release key. Installs as `io.github.codingparsa.orb`, version `0.2.3`,
versionCode 6.

Release artifact: `orb-voice-v0.2.3.apk`, **7,160,872 bytes**, SHA-256
`3aec6e4a690b48e172837d68340eda345b250eb2d39c91df7e764fb4498ab364`.

### Added

- **Bounded private personal language model** (`PersonalLanguageModel`,
  `PersonalLanguageCodec`, `KeyboardRecentsStore`):
  - up to **10,000 words** per language with display text, frequency and
    recency;
  - up to **20,000 word bigrams** from typed text and voice transcripts;
  - up to **2,000 rejected spell hints**;
  - legacy 200-word `user_words_*` prefs are migrated once on first load;
  - encoded in a compact versioned private-pref string
    (`personal_model_v1_<dictId>`), snapshot writes batched every 1 s and
    flushed on keyboard hide/destroy so typing never blocks on serialization.
- **Context-aware suggestions**: personal word matches and personal bigram
  predictions are merged with base dictionary suggestions and ranked by
  personal frequency + previous-word bigram context (stable base order for
  ties). Typed words and adjacent token pairs from dictation transcripts feed
  the model (bundled dictionary words only feed bigram context, not the custom
  word list).
- **Non-annoying hint feedback**: a word with a pending hint is no longer
  persisted as a personal word before the user decides; ignoring the same
  hint twice suppresses that `(original, suggestion)` pair and learns the
  typed word as intentional; tapping the hint records acceptance and updates
  context to the corrected word. Personal words/bigrams also directly suppress
  false hints for known collocations.
- **Context resets** on editor attach/detach, language switch, Enter,
  sentence-end punctuation, paste/cut and backspacing past the current word;
  password fields never learn or show suggestions; typed learning respects
  the suggestions toggle; word learning now accepts words of length ≥ 2.

### Verification

- Local: **204 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **204 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh` (`NativeBridgeHostTest: tests=9 skipped=0
  failures=0 errors=0`); lint **0 errors, 32 warnings**; script tests (13 + 3 +
  15) pass; `verify-apk.sh` passes for debug (17,261,553 bytes, SHA-256
  `2fcd1a1c212bac69ed90ee612553e0eb4862a9e7d68711032d65e92e9218e666`) and
  release APKs.
- New coverage: `PersonalLanguageModelTest` (normalization, word/bigram
  bounds & eviction, context ranking, rejection threshold/acceptance,
  snapshot/codec round-trip, malformed data, duplicate merging) and controller
  tests for >200 learned words, bigram-ranked suggestions, bigram hint
  suppression, ignored-twice suppression + intentional learning, accept-fix
  flow, and context resets.
- **Physical v0.2.3 pass** on Redmi Note 10 Pro (Android 13, release APK
  updated over v0.2.2):
  - legacy `user_words_en` migration preserved the previously learned `zxqv`
    suggestion for prefix `zxq`;
  - typing `wrold ` showed `Maybe: world`; ignoring twice suppressed the hint
    and learned `wrold`; after hiding the keyboard, force-stopping and
    relaunching, prefix `wro` ranked personal suggestion `wrold` first and
    `wrold ` produced no hint.
- Phase 2 (tiny downloadable neural reranker on top of this model) remains
  future work; voice-transcript learning and password-field exclusions are
  covered by JVM tests rather than a separate physical pass.

## [0.2.2] - 2026-12-21

UX and input-feel release for the v0.2 keyboard. Pre-release, ARM Android 8.0+,
non-debuggable R8-minified build signed with the committed pre-release key.
Installs as `io.github.codingparsa.orb`, version `0.2.2`, versionCode 5.

Release artifact: `orb-voice-v0.2.2.apk`, **7,144,480 bytes**, SHA-256
`35c88a499efe832e26d4ab16aec632635f97759e61ac4887f7018437a4128bfd`.

### Fixed

- **Removed the `Inserted` pill and the voice-bubble jump after dictation.**
  Finishing dictation no longer shows a banner (the inserted text is the
  feedback), and the banner is no longer placed inside the voice bar row, so the
  bubble never shifts/flies away and back. `Copied` remains as a non-layout
  overlay for the lost-field clipboard fallback.
- **Globe key showed every language of an installed pack.** The cycle now uses
  only the user's **pinned languages** (max 5), so installing `en-ru-uk` no
  longer scrolls through Russian/Ukrainian unless they are pinned.
- **Fast typing dropped touches.** The key grid now tracks every pointer
  independently (multi-touch rollover), triggers each pointer's key on its own
  release and renders pressed highlights/swipe trails in a draw-only overlay
  instead of recomposing the key grid on every tap.
- **Backspace at high speed / long text.** Holding Backspace repeats as before;
  sliding the finger left while holding accelerates deletion from 75 ms down to
  19 ms per character (`BackspaceRepeat` + tests).

### Changed

- **Autocorrect is off by default** (new `keyboard_autocorrect_v2` pref so
  existing installs also default to off) and never rewrites words automatically
  unless the user explicitly enables it. After a suspicious word, an underlined
  `Maybe: …` hint appears in the suggestion strip; tapping it safely replaces the
  last word, typing ignores it. Moving the cursor cancels it safely.
- **Local learning from the user, tiny and private:** words learned from typed
  text (space/enter/suggestions) **and from dictation transcripts** are stored in
  a bounded private list (max 200 per language, no ML model/CPU overhead), skipped
  for bundled dictionary words and password fields. Learned colloquial/unique
  words feed suggestions and are never autocorrected.
- **Voice language mode:** default **Follow keyboard** — the globe key switches
  both touch typing and dictation language together. **Separate bubbles** is an
  optional Settings mode showing up to 5 small colored voice-language bubbles
  next to the voice button for independent dictation/typing languages.

### Verification

- Local: **195 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **195 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh` (`NativeBridgeHostTest: tests=9 skipped=0
  failures=0 errors=0`); lint **0 errors, 31 warnings**; script tests (13 + 3 +
  15) pass; `verify-apk.sh` passes for debug (17,245,155 bytes, SHA-256
  `3ba4b2af4133d38108ad092e866713ad4409b57e08831867f715b8c1459eb75f`) and
  release APKs.
- New unit coverage: non-destructive spell hint/apply/cursor safety, voice-word
  learning + password exclusion, Sync/Separate voice-language routing, Backspace
  drag acceleration, and all locale maps still complete.
- **Physical v0.2.2 pass completed** on 2026-12-21 after the phone reconnected
  (release APK v0.2.2 on Redmi Note 10 Pro, Android 13):
  - No `Inserted` pill and no bubble jump: accent bubble pixel bounds stayed
    `1530–1627` (idle) / `1529–1628` (recording) / `1530–1627` (after stop);
    real microphone dictation inserted `The Lord World this is a voice typing
    test.` with no banner.
  - Globe key cycled only pinned EN/FA (RU/UK displayed in Settings but not in
    the cycle); **Follow keyboard** changed layout and voice together; **Separate
    bubbles** showed FA/EN quick bubbles, tapping EN changed dictation only, and
    the globe changed typing layout only.
  - Fast typing: 20 rapid taps in 690 ms inserted all 20 characters. A new
    instrumentation test
    (`app/src/androidTest/.../TouchRolloverDeviceTest.kt`) injected overlapping
    two-finger taps and passed on-device (both `A` and `S` registered, `OK (1
    test)`).
  - Backspace hold (1.5 s, from 80 chars): stationary hold deleted 13 chars;
    dragging left deleted 35 chars, confirming acceleration.
  - Autocorrect off by default: `teh ` stayed untouched with an underlined
    `Maybe: the` chip; tapping fixed it to `the `; continuing to type `q` left
    `teh q` untouched. Typed word `zxqv` was learned locally and suggested after
    typing `zxq` (voice-transcript learning and password exclusion are covered
    by JVM tests, not separately spoken physically).

## [0.2.1] - 2026-12-21

Bug-fix release for the v0.2.0 keyboard. Pre-release, ARM Android 8.0+, non-debuggable
R8-minified build signed with the committed pre-release key. Installs as
`io.github.codingparsa.orb`, version `0.2.1`, versionCode 4.

Release artifact: `orb-voice-v0.2.1.apk`, **7,144,492 bytes**, SHA-256
`91a8047abd0f208f882334c54ef1e4098b213a5739215648e0713b1759a507fa`.

### Fixed

- **Typing/emoji could write nothing in the field.** When an app delivered the
  `InputConnection`/`EditorInfo` only in `onStartInputView` (or after a keyboard
  view restart), the keyboard editor was never attached and key/emoji actions were
  silently ignored. `OrbImeService`/`ImeController` now pass and re-attach the
  current connection and `EditorInfo` on both `onStartInputView` and
  `onWindowShown` (verified on the physical Redmi Note 10 Pro: Persian taps now
  insert `سیب`, emoji inserts/deletes, etc.).
- **Downloaded model not recognised as active.** Downloading the first pack from
  **Models** only stored the file without pinning a language, so the keyboard
  stayed on "No active language / No voice model yet" even though the pack was
  installed. First-pack installs now auto-pin the pack's first language, and the
  same repair runs once on launch for existing installs with installed packs but
  no pinned language (`SettingsRules.ensureActive` + tests).
- **Layout label said "Arabic / Persian".** The space bar/hint now show the active
  language's native name (`فارسی`, `العربية`, …) and the hint shows the native
  language name in non-English UI copy.
- **Voice bubble position.** The bubble is now on the **right** by default
  (right-thumb friendly) and can be moved left in
  **Settings → Keyboard appearance → Voice bubble side**.

### Added

- **App UI localization (7 UI languages):** English, فارسی, العربية, Türkçe,
  Español, Français, Deutsch. Follows the phone language by default (`System`) and
  can be changed live in **Settings → App language** (RTL layouts for Persian and
  Arabic, LTR physical keyboard keys). Human-written, conversational copy
  (e.g. Persian: «حرف بزن. خودش تایپ می‌کنه.»، «کادر تمرین»، «صدات مال خودته»).
  `OrbStringsTest` verifies every locale map has the same key set and resolves
  device/override locales. The keyboard screen, Home, Models, Settings, dialogs
  and voice/card hints are localized; model-pack names from the official catalog
  remain in English.
- **Physical/knowledge polish:** settings for `Voice bubble side`, App language
  dialog with native names, localized enum labels (themes, accents, gradient
  presets, heights, fonts), and localized ImeController card/banner messages.

### Verification

- Local: **190 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **190 tests, 0 failures, 0 errors, 0 skipped** through
  `scripts/test-host-engine.sh` (`NativeBridgeHostTest: tests=9 skipped=0
  failures=0 errors=0`); lint **0 errors, 31 warnings**; script tests
  (`test_gen_catalog.py` 13, `test_keyboard_data.py` 3, `test_check_apk_16k.py`
  15) pass; `verify-apk.sh` passes for both debug (17,277,776 bytes, SHA-256
  `4a050fd975bb5d4d7dc18df8eaa25b4913155171c049252da6163a66c1edae8c`) and
  release APKs.
- Physical **Redmi Note 10 Pro (Android 13)**: fresh install from GitHub release
  + Persian pack; auto-pin repaired existing install to 4/4 setup ready; Persian
  layout taps insert text (`سیب`), Persian string/keyboard hints/RTL app UI
  verified live, voice bubble on right recorded with Persian live label, voice
  JNI engine still loads, release-build scroll performance remains smooth.
- Pending owner checks remain in [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md)
  (v0.2.1 emulator CI run, Photo Picker background on device, cross-app/reboot/
  rotation, all 25 layouts on device, skin-tone picker on device).

## [0.2.0] - 2026-12-21

Voice-first full keyboard release + model download and performance fixes.
**Pre-release for ARM phones (`arm64-v8a` and `armeabi-v7a`), Android 8.0+ (API 26+).**
The release APK is a non-debuggable, R8-minified build signed with the committed
public pre-release key (`keystore/orb-prerelease.jks`), installing as
`io.github.codingparsa.orb`, version `0.2.0`, versionCode 3.

Local release artifact: `app/build/outputs/apk/release/app-release.apk`,
**7,095,334 bytes**, SHA-256
`ba5e884cdd7b3741b26d466cf9394aee0ab1247dc16454c41ffdbb0f07a14db0`.

### Fixed

- **Model downloads failed at the very end for 15 of 38 packs (including Persian `fa`).**
  The v0.1.1 catalog pinned sizes/SHA-256 from Hugging Face metadata while the app
  downloaded the different bytes served by the pinned GitHub raw URLs
  (`Download is incomplete` / `Checksum mismatch` after reaching 100%).
  `scripts/gen_catalog.py` now downloads/validates the exact pinned files (cached
  and gzip/TZF-checked) and computes the real sizes/SHA-256 into
  `app/src/main/assets/catalog.json`. Corrected packs: `uz`, `fa`, `ar`, `id-ms`,
  `zh`, `tr-az`, `hi-mr-ur`, `pl-cs-sk`, `bg-sr-hr-bs-sl-mk`, `vi`, `kk-ky`,
  `th-lo`, `ku`, `tt-ba`, `tg`. Added generator tests (`scripts/test_gen_catalog.py`)
  and pinned regression values in `CatalogTest`.
- **App scroll lag.** The shipped APK is now a non-debuggable, R8-minified,
  resource-shrunk release build signed with the pre-release key; model progress
  updates are coalesced (`DownloadProgressRules`, 500 ms poll) and Compose models
  are annotated `@Immutable`/`@Stable`. On the physical Redmi Note 10 Pro
  (Android 13), `dumpsys gfxinfo` during repeated flings improved from 14.29%
  janky / 90th pct 36 ms (old debuggable Models scroll) to: Home 2.67% / 22 ms,
  Models 2.05% / 13 ms, Settings 3.52% / 17 ms.
- **Home header overlapping the status bar** on the edge-to-edge layout; added
  status-bar padding. The v0.2 keyboard no longer runs idle animation loops.

### Added

- **Voice bubble bar + full touch keyboard.** Compact voice bar (44 dp bubble,
  language chip, live transcript/hint) above complete key rows. Hold the bubble
  to dictate and release to finish, or tap for hands-free start/stop; language
  chip still fans pinned languages + settings circle.
- **All 94 catalog languages (99 entries) typeable** via 25 layouts (Latin,
  Cyrillic, Arabic/Persian/Urdu, Hebrew, Greek, Georgian, Armenian, Ethiopic,
  Devanagari, Bengali, Gurmukhi, Gujarati, Odia, Tamil, Telugu, Kannada,
  Malayalam, Sinhala, Thai, Lao, Khmer, Myanmar, Hangul, Japanese, Chinese),
  with shift/caps, secondary pages, long-press popups, RTL layouts and auto case.
- **CJK composition:** Hangul 2-set jamo composition, Japanese romaji→kana +
  kana→kanji candidates (compact JMdict-derived data), Chinese pinyin→
  simplified/traditional Hanzi candidates (compact CC-CEDICT-derived data) and
  localized CJK punctuation.
- **Suggestions, autocorrect and swipe typing for every language** with 71
  bundled offline dictionaries, user-word learning in-session, grapheme-safe
  backspace, double-space period, smart Enter labels/actions (Send/Search/Go/
  Done/Next/Newline), `?123` symbols layer, clipboard actions (copy/cut/paste/
  select all), cursor left/right keys, key previews and optional key click sound.
- **Emoji picker:** 1,923 Unicode emojis with categories, English + Persian
  keyword search, recents, skin-tone long-press variants, and version filtering
  to the device emoji font.
- **Mixed voice + touch typing:** typing/emoji/backspace while recording commits
  the current voice segment, applies the key, and automatically resumes
  dictation in the same language. Inline compact error/no-model/permission
  banners never block typing.
- **In-app keyboard customization** (Settings → Keyboard appearance / Keyboard
  typing): 6 themes (Orb, Ink, Porcelain, Midnight Blue, Warm Sand, High
  Contrast), 7 accent colors, theme/gradient presets/photo background via Android
  Photo Picker, 3 key fonts, Compact/Standard/Tall height, key click sound,
  suggestions/autocorrect/swipe/double-space toggles, typing-language override
  and reset appearance.
- **Offline keyboard assets** (~8.2 MB uncompressed JSON): `emoji.json`,
  `cjk_zh.json`, `cjk_ja.json`, 71 `dicts/*.json`; generated by
  `scripts/gen_emoji.py` and `scripts/gen_keyboard_data.py`, validated by
  `scripts/test_keyboard_data.py`; notices added to `NOTICE`/`res/raw/notices.txt`.
- **Release build + stable pre-release signing:** `release` build type with R8
  minification/resource shrinking and committed pre-release keystore; updated
  `scripts/verify-apk.sh` to accept debug or release APKs and verify assets,
  permissions, dual ABIs, 16 KB alignment and v1+v2+v3 signatures. CI builds and
  verifies both APKs, runs script tests and the updated device IME flow
  (typing/symbols/emoji/dictation).

### Verification

- Local: **185 JVM tests, 0 failures, 0 errors, 9 skipped** without native lib;
  **185 tests, 0 failures, 0 errors, 0 skipped** (including the 9 `NativeBridgeHostTest` cases) through `scripts/test-host-engine.sh`
  (`NativeBridgeHostTest: tests=9 skipped=0 failures=0 errors=0`); lint **0 errors,
  31 warnings**; `test_gen_catalog.py` 13 tests, `test_keyboard_data.py` 3 tests,
  `test_check_apk_16k.py` 15 tests; `gen_catalog.py --check` up to date (38 packs);
  `verify-apk.sh` passes on both debug (17,372,423 bytes, SHA-256
  `05e9334b24090fe83b0cd578d2770634ec4d18accb45e9d89ffce38c0b1b9e99`) and release
  APKs.
- Physical **Redmi Note 10 Pro (Android 13)**: Persian `fa` download verified and
  installed; typing/suggestions/backspace, symbols, emoji panel + search mode,
  Latin/Persian layouts, swipe (`صف `), hold/tap voice recording + transcription
  from the release APK, mixed voice+typing auto-resume, language fan, Midnight
  theme live application, and release-build scroll performance measured above.
- **Pending:** v0.2 emulator CI run (workflow updated), photo-picker background
  end-to-end, cross-app/reboot/offline/rotation owner checks in
  [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md).

## [0.1.1] - 2026-12-21

Installability and runtime-verification fix release. **Debug-signed, Android 8.0+
(API 26+), now for both `arm64-v8a` and `armeabi-v7a` phones.** Physical-phone
microphone, haptics and cross-app keyboard checks remain owner checks (see
[`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md)); automated
emulator runtime tests now exercise real package install, the packaged JNI
engine, the Orb IME UI in an edit field and a full dictation start/stop cycle.

Release asset: `orb-voice-v0.1.1-debug.apk`, **13,976,293 bytes**, SHA-256
`ce216d84e9c181f4f1589bc7d0ff7835adddc03254a84db1e0c3c150a3249475` (built and
runtime-tested in CI run
[`50782504093`](https://github.com/coding-parsa/orb-voice/actions/runs/50782504093)).

### Verification

- Local host: `120 tests, 0 failures, 0 errors, 9 skipped` without the native
  library; `scripts/test-host-engine.sh` gives `120 tests, 0 failures,
  0 errors, 0 skipped` with the real TinyASR engine; lint `0 errors,
  28 warnings`; 15 tests for `scripts/check_apk_16k.py`; `scripts/verify-apk.sh`
  passes (versionCode 2, `0.1.1-debug`, dual ABI, 16 KB alignment, v1+v2+v3).
- CI run 50782504093 (all jobs green): verify job + `NativeBridgeDeviceTest`
  and `ImeFlowDeviceTest` on **API 35** (`arm64-v8a`, 4 KB pages, 15.9 s /
  38.5 s), **API 36** (`arm64-v8a`, 16 KB pages, 17.6 s / 52.0 s) and **API 30**
  (`armeabi-v7a`, 4 KB pages, 23.5 s / 33.8 s). Emulators ran headless with
  `-no-audio`; dictation start/stop and idle recovery were verified, not
  physical-microphone speech capture.

### Fixed

- **32-bit ARM support (`armeabi-v7a`) alongside `arm64-v8a`.** The previous
  `arm64-v8a`-only APK could be rejected by Android with “App not installed as
  package appears to be invalid” on 32-bit-only phones. TinyASR is now built for
  `armv7-linux-androideabi` with NEON enabled (matching the NDK and TinyASR's
  ARM kernels), and CMake links both ABIs.
- **16 KB page-size compatibility for both ABIs.** `-Wl,-z,max-page-size=16384`
  is now applied to every ABI because NDK r27 only applies it to 64-bit ABIs;
  `scripts/check_apk_16k.py` now verifies both ELF64 AArch64 and ELF32 ARM
  `PT_LOAD` alignment as well as ZIP alignment and uncompressed `.so` storage.
- **Compose IME host crash on older Android.** `OrbImeService` now installs the
  `ViewTreeLifecycleOwner`, `ViewModelStoreOwner` and `SavedStateRegistryOwner`
  on the `InputMethodService` window decor (Compose resolves its window
  recomposer from the content root), fixing a crash when opening the keyboard on
  API 30.
- **APK signing.** Debug APK is signed with v1 (JAR) + v2 + v3 schemes; static
  verification forces the v1 check with `--min-sdk-version 23` and asserts all
  three are verified.

### Added

- **On-device runtime tests** (CI emulator matrix):
  - `NativeBridgeDeviceTest` loads the packaged JNI library and the seeded
    `en-ru-uk` model + Silero VAD on a real Android image, asserts the expected
    ABI/page size, lists languages and transcribes the reference WAV.
  - `ImeFlowDeviceTest` (UiAutomator) selects the Orb IME in a debug-only host
    edit field, verifies the keyboard UI, language fan open/collapse, language
    switching, starts and stops a real dictation cycle and checks that no error
    cards appear.
  - CI matrix: API 35 (`arm64-v8a`, 4 KB pages), API 36 16 KB (`arm64-v8a`,
    16 KB pages), API 30 (`armeabi-v7a` via ARM translation, 4 KB pages).
  - Device logs, logcat, screenshots, UI/Window/InputMethod dumps uploaded as
    workflow artifacts.
- `scripts/verify-apk.sh` asserts version `0.1.1-debug` / versionCode 2, both
  ABIs, 16 KB alignment and v1+v2+v3 signatures.

## [0.1.0] - 2026-12-19

First public pre-release. **Debug-signed, ARM64 only, Android 8.0+; real-device
hardware checks are still pending** (see
[`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md)).

### Added

- **Orb keyboard (IME)** (`OrbImeService`): a single large gradient microphone
  orb, a language chip and a live transcript pill, rendered with Jetpack Compose
  inside the input method — no floating overlay, accessibility service or
  "display over other apps" permission.
  - Tap the orb to start/stop dictation and compose TinyASR's live transcript
    into the focused field, with separator-aware leading/trailing spaces.
  - Tap the language chip to fan out up to five pinned language circles plus a
    settings circle on an arc; the active language has a highlighted ring.
  - Live voice-level glow and arcs while listening; auto-stop at 30 / 60 / 120 s
    (default 60 s); optional haptic feedback.
  - Safe mid-recording lifecycle handling: captured input connection, stale
    session tokens ignored, finalize on keyboard hide/field change, and
    clipboard fallback with a `Copied` banner when the original field is gone.
  - Inline error cards with Retry / Open Models / Grant microphone.
- **Companion app** (Home, Models, Settings) with the bespoke Orb palette
  (coral / magenta / violet, dark ink and light porcelain), bundled Outfit
  typeface and hand-drawn `OrbIcons`.
  - Live setup checklist for microphone permission, enabling/selecting Orb
    Voice, and installing a model; "Start with English" downloads `en-ru-uk`.
  - **Models**: all 38 official TinyASR packs (37 current + legacy `en-fa`) are
    searchable by pack, language name or code, with download progress, cancel,
    retry, remove, detail sheet, pin/unpin and storage totals.
  - On-device download verification: exact compressed size and SHA-256 from the
    bundled `catalog.json`, gzip caps, TZF magic check, atomic install and
    cleanup on failure. The Silero VAD helper downloads automatically with the
    first pack. Only one model pack stays resident in the engine.
  - **Settings**: language fan management (max 5 pinned, active language),
    auto-stop, haptics, System/Light/Dark theme, remove-all, privacy statement,
    About, and "Licenses & notices" with the GPL-3.0, Silero MIT and Outfit OFL
    texts.
- **Native engine**: pinned [`dkaraush/tinyasr`](https://github.com/dkaraush/tinyasr)
  at `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (C API version 9), built from
  source into `libtinyasr_jni.so` with a UTF-8-safe JNI bridge and host test
  build.
- **Licensing**: GPL-3.0-or-later `LICENSE`, `NOTICE`, bundled third-party
  notices and full license texts under `assets/licenses/` and `res/raw/`.
- **Project docs and tooling**: README, architecture overview, spec, real-device
  checklist, catalog generator/checker, host engine test script, APK static
  verifier, logo/wordmark/mockup generator, GitHub Actions CI workflow.

### Verification

- 120 JVM unit tests (111 pass + 9 host-only tests skipped without a native
  library); with the host library and real TinyASR model all 120 pass.
- Real-engine host test transcribes the bundled reference WAV through
  `liborb_tinyasr_jni.so` built from the pinned upstream commit.
- `lintDebug` passes; `assembleDebug` produces the `arm64-v8a` debug APK with no
  bundled models; static APK checks pass.
- Real-device install, microphone capture, IME insertion, haptics and lifecycle
  behavior are **not yet verified**; see the checklist.

### Known limitations

- Debug-signed pre-release; no production signing config or Play Store release.
- `arm64-v8a` only; Android 8.0 (API 26) or newer.
- App UI is English only. Spoken language must be chosen manually (no `tinylid`
  auto-detection).
- No audio-file transcription, accounts, sync or cloud processing.
