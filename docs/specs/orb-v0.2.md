# Orb v0.2 — Full Keyboard, Voice Bubble, Performance & Download Fix

## Summary
v0.2 turns Orb from a voice-only IME into a complete, voice-first keyboard:
the user can type on a full touch keyboard, send emoji, use clipboard and cursor
actions, customize the keyboard from the companion app, and keep dictating with
a Telegram-style voice bubble while typing. It also fixes the model download
failure at the end of a download and removes the scroll/UI lag in the app.

Owner decisions (accepted):
- All catalog languages are supported for touch typing, including Chinese and
  Japanese conversion input and Korean Hangul composition.
- Autocorrect, word suggestions and swipe typing target **all** supported
  languages (CJK languages use composition candidate bars rather than swipe).
- Full customization: themes, custom background image/gradient, accent color,
  key font, key sounds, haptics and keyboard height. All settings live in the
  companion app; the keyboard itself stays minimal.
- Voice bubble: press-and-hold records and release finishes; a short tap
  toggles hands-free start/stop; the language chip still fans out the pinned
  language satellites.
- Typing while dictating is supported: the user can pause speaking, type a
  word/URL/emoji with the touch keys, and continue speaking without losing the
  dictation.
- Fixing the two reported bugs is in scope: end-of-download failure and app
  scroll lag.

## Goal
1. Every catalog pack downloads and verifies successfully on a physical phone.
2. The companion app scrolls smoothly with no visible lag on the owner's phone.
3. Orb can be used as a normal, complete keyboard in any app while remaining
   voice-first and private (offline, no new permissions, no telemetry).
4. The owner confirms the acceptance checks below on the physical phone over
   USB/adb before cutting the v0.2 release.

## Non-goals
- No cloud, accounts, analytics, telemetry, accessibility service or overlay.
- No network access for keyboard features: layouts, emoji data, dictionaries
  and themes are bundled or stored locally. The only network use remains
  downloading the official TinyASR model packs.
- No Play Store release or production signing in this pass (still a
  debug-signed pre-release unless the owner provides a release keystore).
- No hand-writing recognition, voice generation/TTS, translation, GIF/sticker
  store or cloud clipboard sync.
- No visual layout editor on the keyboard itself; all customization is in the
  companion app.

## Current behavior (v0.1.1, evidence)
- `app/src/main/assets/catalog.json` listed `gzBytes`/`gzSha256` from Hugging
  Face LFS metadata, while `url` points at GitHub raw files at the pinned
  commit. 15 packs have different actual byte sizes on GitHub (e.g. `fa` is
  35,815,700 bytes on GitHub vs 35,815,690 in the catalog) and different
  SHA-256 values, so `ModelManager.handleDownloaded` → `ModelInstaller.install`
  rejects them at the very end (`Download is incomplete` / `Checksum mismatch`).
  `en-ru-uk` and the VAD helper happen to match, which is why host tests passed.
- `OrbKeyboardScreen.kt` renders only the orb stage, hint and error cards; there
  are no character keys, no emoji, no clipboard/cursor controls. Without a
  model the card occupies the keyboard and no typing is possible.
- `ImeController` owns one composing span per dictation; there is no notion of
  committing a voice segment and continuing dictation while the user types.
- App screens run inside a debuggable Compose build and recompose on every
  model-progress update (`ModelManager` writes a new `states` map every 350 ms);
  `CatalogPack`/`InstallState`/`AppSettings` are not annotated stable/immutable.
- No keyboard customization settings exist beyond theme/haptics/auto-stop.

## Proposed behavior

### 1. Catalog and download fix
- `scripts/gen_catalog.py` computes `gzBytes` and `gzSha256` from the exact
  compressed bytes served by the pinned GitHub raw URLs (cached, retried,
  gzip/TZF-validated) instead of Hugging Face metadata.
- Regenerate `app/src/main/assets/catalog.json` for all 38 packs + VAD.
- `ModelInstaller` keeps strict size + SHA-256 + bounded gunzip + TZF validation.
- Regression guard: catalog test pins the corrected `fa` size/hash (and other
  corrected packs), generator unit tests cover cache/download/validation paths,
  and a documented `scripts/verify-catalog.sh` (or `gen_catalog.py --check`) can
  verify the committed catalog against the pinned files.
- On a failed verification the UI continues to show a readable error with
  Retry; a successful install pins the language as before.

### 2. Performance
- Measure with the physical phone over adb (`dumpsys gfxinfo`, frame stats on
  Home/Models/Settings and keyboard) before and after changes.
- Reduce recomposition cost:
  - progress updates are throttled and only changed items are emitted
    (`Map<String, InstallState>` stable/immutable or per-pack state flows);
  - stable data classes annotated `@Immutable` where Compose can use them;
  - avoid recomposing the whole tab on every download tick;
  - replace heavy per-frame work in scroll containers where measurement shows
    it (e.g. avoid `Surface(onClick)` overhead in long lists if needed);
  - verify keyboard animations do not run when idle.
- Fix the build/runtime contribution where compatible with the debug-signed
  distribution and CI (e.g. only keep animations/updates that are needed).
- Acceptance: smooth fling/scroll on the owner's phone with no visible
  stutter on all three tabs and while the keyboard is open; capture adb frame
  statistics in the handoff notes.

### 3. Orb keyboard layout (minimal chrome, voice-first)
The IME always shows a complete keyboard plus a compact voice bar:

```
┌──────────────────────────────────────────────┐
│  [orb bubble]  EN ▾     live transcript/bar  │  compact voice bar
├──────────────────────────────────────────────┤
│  suggestion strip (when enabled)             │
├──────────────────────────────────────────────┤
│  q w e r t y u i o p                         │
│  a s d f g h j k l                           │
│  ⇧ z x c v b n m ⌫                           │
│  ?123  😀  [space]  .  ⏎                     │
└──────────────────────────────────────────────┘
```

- Voice bar height is compact; the orb is a bubble (not a huge 84 dp orb +
  236 dp stage). Tapping the language chip fans the pinned language circles +
  settings circle around the bubble exactly like the v0.1 fan; tapping the
  scrim/chip/bubble collapses it.
- **Voice gesture**: press-and-hold the bubble to record; release stops and
  finalizes (Telegram-style). A short tap (< 250 ms) toggles hands-free
  recording (tap to start, tap to stop). During recording the bubble glows
  with mic level and the live transcript pill is visible; the current partial
  text is composed into the focused field exactly as today.
- While recording, touch keys remain usable: pressing a character/emoji key
  commits the current live voice segment at the cursor (ending the composing
  span), inserts the key's text, and keeps the engine listening; subsequent
  speech starts a new voice segment after the inserted text using the normal
  separator rules. Backspace during dictation deletes the last character and
  continues listening. Stopping dictation commits the remaining segment. The
  transcript never lands in a different field; if the original field closes,
  the existing clipboard fallback still applies.
- **Errors never block typing**: missing model / missing mic permission /
  engine errors render as a compact dismissible banner in the voice bar or a
  small card above the keys; letter keys still work. The orb is disabled only
  when there is no active model, with the existing Open Models / Grant mic /
  Retry actions available.
- **Keys**:
  - Letters per active layout, with uppercase/lowercase; Shift (single tap
    capitalizes next letter), double-tap Caps Lock with an active indicator,
    auto-capitalization after sentence punctuation and at field start when the
    field requests it (`getCursorCapsMode`).
  - Backspace: tap deletes one character (grapheme-safe, combining marks
    handled); hold repeats; deletes composing text first.
  - Space: inserts space; double-tap inserts a period + space when enabled;
    shows current layout/language label when idle (completion label).
  - Enter: action-aware label/glyph from `EditorInfo.imeOptions` (Send, Search,
    Go, Done, Next, Return) and sends `performEditorAction` or newline for
    multiline fields; also commits any active composing text.
  - `?123` switches to numbers/symbols layer (1–0, common punctuation, math,
    brackets, currency); `ABC` returns to letters.
  - Language/globe key: cycles through installed/pinned keyboard languages;
    long-press opens the language picker/pinned fan; layout auto-follows the
    active voice language when compatible.
  - Emoji key opens the emoji panel; `ABC` returns.
  - Toolbar/clipboard key: Copy, Cut, Paste, Select all through
    `InputConnection.performContextMenuAction`/clipboard, with safe fallbacks;
    cursor left/right keys move the cursor one character.
  - Long-press on a key opens a popup with accented/alternate characters for
    that key (slide/release selection); key preview popups on press.
  - Key haptics follow the existing haptics setting; optional key click sound.
  - Keyboard keeps working in password fields (with suggestions/autocorrect
    disabled and no learning/recents), RTL fields, multiline fields, search
    actions and web inputs.
- Back: collapses an open language fan, then emoji/symbols panel/language
  picker, before Android hides the keyboard.

### 4. Languages and layouts (all catalog languages)
- Every language code in `catalog.json` maps to a touch layout and script:
  - Latin scripts: QWERTY base with per-language accent popups covering the
    catalog's Latin languages (EN, ES, IT, PT, FR, DE, NL, SV, NO, DA, IS, AF,
    ID, MS, TR, AZ, UZ-Latin, VI, PL, CS, SK, HR, BS, SL, SR-Latin, LT, LV,
    KU-Kurmanji, TK, RO, SQ, HU, FI, ET, …).
  - Cyrillic: Russian base with Ukrainian/Belarusian/Serbian/Kazakh/Kyrgyz/
    Tajik/Mongolian/Tatar/Bashkir letters via layout/popups.
  - Arabic script: Persian (FA), Arabic (AR), Urdu (UR), Sorani and regional
    variants, with RTL handling.
  - Hebrew, Greek, Georgian, Armenian, Amharic (Ethiopic).
  - Indic/Brahmic: Devanagari (HI/MR), Bengali (BN/AS), Gurmukhi (PA),
    Gujarati (GU), Odia (OR), Tamil (TA), Telugu (TE), Kannada (KN), Malayalam
    (ML), Sinhala (SI), Thai (TH), Lao (LO), Khmer (KM), Myanmar (MY).
  - Korean: 2-set Hangul layout with algorithmic syllable composition.
  - Japanese: romaji→kana composition with kana→kanji candidate conversion
    (compact bundled dictionary), for `ja`, `ja-Hira`, `ja-Kana`.
  - Chinese: pinyin composition with Hanzi candidate bar (compact bundled
    dictionary, simplified + traditional) for `zh-Hans`, `zh-Hant`, `yue`.
  - Any unknown/new code falls back to English QWERTY.
- Switching the active voice language updates the default typing layout when
  that language has a layout; the user can switch layout with the globe key.
- Data tables live in code/assets and are generated/tests-checked so every
  catalog language maps to at least one layout that can produce its script's
  characters.

### 5. Emoji picker
- Full Unicode emoji set with categories (recent, smileys, people, animals,
  food, activities, travel, objects, symbols, flags), search in English and
  Persian keywords, and persisted recents (cleared where privacy requires, e.g.
  password fields).
- Skin-tone variants available by long-press on supported emoji.
- Emoji insert via `commitText`; backspace deletes; panel returns to keys via
  `ABC`. No new permissions.

### 6. Suggestions, autocorrect, swipe typing (all languages)
- Suggestion strip above the keys showing up to 3 candidates for the current
  word; tapping replaces the word; autocorrect applies on space/enter and can
  be toggled off in app settings.
- Generic dictionary engine with per-language compact word lists bundled in
  assets (offline, generated from open licensed sources with attribution in
  NOTICE/licenses; top-frequency words + user-added words).
- Swipe typing: gesture path over the letter keys decoded by a generic
  spatial+frequency scorer into the active language's dictionary, inserting
  the word on gesture end; works for alphabetic layouts; CJK uses pinyin/kana
  candidate bars. Swipe can be disabled in settings.
- User dictionary/recents are stored locally in private SharedPreferences and
  are disabled in password fields.
- Acceptance: typed/swiped English and Persian words produce sensible
  suggestions on the phone; additional languages are covered by the same
  engine and dictionary presence tests; CJK candidates appear.

### 7. Customization (in companion app)
- New **Keyboard** settings section/tab (keeping Home/Models/Settings simple):
  - Built-in keyboard themes (at least: Orb default, Ink, Porcelain, Midnight
    Blue, Warm Sand, High Contrast) + light/dark/system mode already present.
  - Accent color picker.
  - Custom background: gradient presets and a photo chosen with Android's
    Photo Picker (persisted URI permission; no storage permission).
  - Key font: Outfit / System / Monospace.
  - Key click sound on/off (uses system key click sound/volume; respects
    silent mode).
  - Haptics toggle (existing setting shared).
  - Keyboard height: Compact / Standard / Tall (scales key rows).
  - Suggestion strip / autocorrect / swipe / double-space period toggles.
  - Reset keyboard appearance button.
- Settings apply live to the next keyboard open/recomposition; the keyboard
  surface shows no settings chrome.

### 8. Performance & UX polish
- Smooth scroll on Home/Models/Settings (see §2).
- Keyboard open/close and key presses feel immediate; key press feedback is
  drawn locally without recomposing whole rows.
- Loading animations only run while needed (orb breathing only when visible
  and idle is acceptable but must not stall scrolling).

## Edge cases
- Catalog/download: every one of the 38 packs and VAD verifies against actual
  pinned GitHub bytes; corrupted/truncated/wrong-size/wrong-hash files fail
  cleanly and leave no partial files; cancel/retry/process death still
  reconcile; download failure while offline shows readable error.
- Keyboard field actions: password fields (no suggestions/autocorrect/recents),
  numeric/email/phone `inputType` variations, multiline vs single-line Enter,
  RTL fields/layouts, empty field, cursor in middle of text, selected text
  replacement, composing text + Backspace, very long words, emoji/non-BMP
  graphemes, IME switching mid-key, hardware keyboard coexistence, rotation,
  split-screen, keyboard hidden mid-recording.
- Voice + typing: type during recording (commit segment, continue), multiple
  type/voice alternations, backspace during recording, emoji during recording,
  stop during the same frame as a key press, field switch mid-dictation,
  clipboard fallback, stale engine callbacks ignored, auto-stop mid-typing.
- Customization: missing/revoked photo URI, huge image (downsampled), light/dark
  switching, reset defaults, invalid persisted values normalize safely.
- Emoji/dictionaries: empty search, no results, Persian/English query, recents
  cap, missing dictionary falls back to no suggestions without crash.
- Performance: no frame regression from progress polling, no leaked coroutines
  or animations after keyboard hide.

## Interfaces/contracts affected
- `app/src/main/assets/catalog.json` (corrected values) and
  `scripts/gen_catalog.py` (+ script tests, README/CHANGELOG).
- `app/src/main/java/io/github/codingparsa/orb/data/ModelManager.kt`,
  `ModelInstaller.kt`, `Catalog.kt`, `DownloadBackend.kt`,
  `SettingsRules.kt`, `SettingsStore.kt`.
- `app/src/main/java/io/github/codingparsa/orb/ime/`:
  `OrbImeService.kt`, `ImeController.kt`, `OrbEditor.kt`,
  `DictationStateMachine.kt`; new keyboard/layout/emoji/suggestion/swipe/
  customization modules with pure JVM-testable logic.
- `app/src/main/java/io/github/codingparsa/orb/ui/ime/` and
  `ui/app/` (keyboard screen + Keyboard settings).
- Assets for emoji data, layouts/dictionaries (generated/validated; documented
  licenses), `AndroidManifest.xml` remains limited to RECORD_AUDIO, INTERNET,
  ACCESS_NETWORK_STATE.
- `app/build.gradle.kts` version bump to `0.2.0` / versionCode 3 at release;
  `scripts/verify-apk.sh` updated accordingly.
- `README.md`, `CHANGELOG.md`, `docs/REAL_DEVICE_CHECKLIST.md`, this spec.

## Acceptance checks
- [ ] `python3 scripts/test_gen_catalog.py` and `python3 scripts/test_check_apk_16k.py` pass.
- [ ] `python3 scripts/gen_catalog.py --check` passes with the committed catalog; all 38 packs + VAD match pinned GitHub bytes.
- [ ] `scripts/test-host-engine.sh` passes (all JVM unit tests + real TinyASR host test), including new tests for layouts, emoji data, composition, suggestions/swipe, settings, OrbEditor multi-segment typing during dictation, and download/catalog behavior.
- [ ] `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` succeeds; lint has 0 errors.
- [ ] `scripts/verify-apk.sh` passes (dual ABI, 16 KB alignment, v1+v2+v3 signatures; permissions still only RECORD_AUDIO, INTERNET, ACCESS_NETWORK_STATE; version 0.2.0).
- [ ] Emulator device tests pass (CI or local): keyboard renders key rows, types text (`hi`, symbols, emoji), presses backspace/enter/shift, opens emoji panel, switches language/layout, opens language fan, records via bubble hold/tap, types during dictation, and shows no error card on a normal dictation cycle.
- [ ] On the owner's physical phone over USB: download the Persian `fa` pack (previously failing) from 0% to Installed, plus at least one more pack; verify the VAD helper; dictation works offline after reboot.
- [ ] On the owner's physical phone: type in at least two apps (e.g. Notes + a browser/search field), send emoji, use clipboard/cursor, switch languages (EN/FA at minimum; plus one RTL test), type during dictation (speak, type a URL, continue speaking), and customize theme/background/font/sound/height from the app.
- [ ] On the owner's physical phone: scrolling Home, Models, Settings and the keyboard has no visible lag; adb `dumpsys gfxinfo` frame stats before/after are recorded in the handoff notes.
- [ ] Privacy: no audio or keystrokes leave the device; no new permissions; password fields disable suggestions/recents; no network during keyboard use.
- [ ] Docs updated: spec, README, CHANGELOG, real-device checklist with results.

## Open questions
None — owner accepted all scope decisions in the interview (all languages, all-language autocorrect/swipe, full customization, hold/tap voice bubble, typing while dictating).

## Implementation status (2026-12-21)

Implemented and locally verified:
- Corrected catalog for all 38 packs + VAD from pinned GitHub bytes;
  `scripts/gen_catalog.py --check` passes; `fa` download installed on the
  physical Redmi Note 10 Pro (Android 13).
- Release build (non-debuggable, R8-minified, committed pre-release signing key)
  removes scroll lag: Home 2.67% / Models 2.05% / Settings 3.52% janky frames
  on the physical phone (90th percentile 22/13/17 ms).
- Full voice bubble + touch keyboard UI, 25 layouts covering all 94 catalog
  languages, Hangul/Japanese/Chinese composition, 71 offline dictionaries,
  suggestions/autocorrect/swipe, emoji picker with EN/FA search/recents/skin
  tones, clipboard/cursor keys, typing-while-dictating with auto-resume, compact
  inline banners, and full in-app Keyboard appearance/typing settings (themes,
  accents, gradient/photo backgrounds, fonts, height, sound, toggles, language).
- 185 JVM tests (0 failures; 9 native-engine cases included in host mode), lint 0 errors, 31 warnings,
  script tests (13 + 3 + 15), `verify-apk.sh` passes for debug and release APKs
  (17,372,423 / 7,095,334 bytes).
- Physical phone smoke checks recorded in `docs/REAL_DEVICE_CHECKLIST.md`.

Pending / owner checks:
- Run the updated v0.2 emulator CI workflow (build/verify both APKs, updated
  `ImeFlowDeviceTest`).
- Photo Picker custom background end-to-end on device; skin-tone picker on
  device; cross-app typing/dictation beyond Orb's practice field; offline/reboot,
  rotation/split-screen, haptics feel, and per-layout device checks for all 25
  layouts (layout/dictionary/composition coverage is unit-tested).
