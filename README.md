# Orb Voice

<p align="center">
  <img src="assets/wordmark.png" alt="Orb Voice — private, on-device voice-first keyboard powered by TinyASR" width="820">
</p>

<p align="center"><strong>Speak. Or type.</strong> A deliberately simple, open-source Android keyboard (IME) powered by <a href="https://github.com/dkaraush/tinyasr">TinyASR</a> — a voice-first bubble, a complete touch keyboard with emoji, optional default-off offline suggestions and optional swipe, 90+ languages and app-configured themes, all on-device with no account, no cloud, no analytics and no overlay.</p>

> [!IMPORTANT]
> **`v1.4.0` is the current release for ARM phones (`arm64-v8a` and `armeabi-v7a`) running Android 8.0+ (API 26+).**
> The v1.4.0 artifacts are the first production-signed store release (non-debuggable, R8-minified, private production key; certificate `16de3a4a…d9f7ca`). It installs as `io.github.codingparsa.orb` (label **Orb**, IME label **Orb Voice**, version `1.4.0`, versionCode 22) with a Gboard-matched key grid/symbol pages and the Search Enter-key fix. Because v1.3.0 and older sideload builds used the public prerelease key, uninstall the old Orb once before installing v1.4.0; Play AAB and APK artifacts are attached to the GitHub Release and built by the tag pipeline (see [`docs/store/README.md`](docs/store/README.md)).
> Automated checks in this workspace: **259 JVM tests pass** (0 failures, 0 errors; the 9 native-engine cases run when the host TinyASR library is built), lint **0 errors / 37 warnings**, catalog/keyboard-data/16 KB script tests pass, both debug and release APKs pass `scripts/verify-apk.sh` (dual ABI, 16 KB alignment, v1+v2+v3), and physical **Redmi Note 10 Pro (Android 13)** runs verified the fixed Persian model download, typing, emoji, swipe, theme switching, language fan, voice dictation and mixed voice+typing, the v0.2.2 UX pass (no Inserted pill/bubble jump, pinned-only globe cycle, Sync/Separate voice languages, multi-touch/rapid typing, drag-left Backspace acceleration, non-destructive spell hint and local word learning), the v0.2.3 personal-language-model pass (legacy 200-word migration, context-ranked suggestions, ignored-hint suppression, persistence across restart), the v0.2.4 typing-fluency pass (no auto-replace, swipe off by default + jitter-safe gestures, gap touches mapped to nearest key, faster suggestion/touch path, voice dictation inserting in Messages without clipboard fallback), the v0.2.5 chrome/symbols pass (mic-sized language chip beside the bubble, side-anchored fan with no dim scrim, transient helper tips, cursor/clipboard tools in the voice bar, Enter newline fix for Telegram-like multiline editors, two-page symbols), the v0.2.6 quote/support pass (original-language quote slideshow in 20 languages with 24 minimal transitions, optional support slide every 50 quotes, copyable donation addresses screen), the v0.2.7 physical pass + Support status-bar inset fix, and the v0.2.8 quote/toolbar pass (cursor/clipboard toolbar removed; 4,222 English philosopher quotes + 490 heavy Persian prose quotes, poetry removed; adaptive quote typography), the v0.2.9 localized-helper/layout pass (helper copy in 20 native languages with natural Persian wording; helper only first 2 days; no empty suggestion-strip gap with 92 dp idle voice/quote area; 15–22 s adaptive quote dwell time), the v0.3.0 centered-copy/symbols pass (helper, support and quotes centered in keyboard language; author shown by accent color with no dash; language chip removed and fan moved to globe long-press; quote transitions cover the whole voice bar behind the mic; language-specific symbols and Persian digits ON by default with a setting; space/Enter in symbols return to letters and double-space period auto-capitalizes), the v0.3.1 whole-bar-mic pass (mic bubble removed; entire voice/quote bar is one tap/hold mic button with more room for quotes; recording/status copy localized to the keyboard language; author inline in accent color with auto-fit typography; Persian punctuation/BiDi fixed; backspace drag-acceleration fill bar; optional non-destructive Autocorrect toggle default OFF), the v0.3.2 content pass (72 keyboard-language quote decks, 140,683 curated/attributed quotes total; English 10,051, Persian 5,403, Spanish 12,391, German 7,102, Portuguese 5,611, French 5,236, Italian 5,061 and 13 more major decks ~4.6–5k, plus all 52 previously-missing languages 374–500 each; corrupt/hybrid rows and Persian poetry removed, sources/licences updated in NOTICE), the v0.3.3 animated-themes pass (30 animated themes with Orb Signature flagship; mic-box + full keyboard Canvas scenes; theme palettes/translucent keys; live Settings theme preview + swatches; 30 locally synthesized theme-matched key sounds), the v1.0.0 final hardening pass (explicit no-backup/data-extraction rules, accent color applying to all 30 themes, palette contrast tests, zero-size Canvas guards, lint cleanup, signed AAB for Play upload; first stable release), the v1.1.0 visual-polish pass (Aurora palette + selectable app palettes, redesigned Orb theme, distinct mic-box vs keyboard scenes for all 30 themes, frosted-glass keys/mic box with readable scrims, articulated camel/cow leg animation and richer ambient scenes), the v1.1.1 suggestions-strip pass (word suggestions OFF by default with one-time migration; optional strip sits above the constant-size microphone box without moving/shrinking it), the v1.2.0 loop/language-pins pass (monotonic seamless animation clock, clean ping-pong camel and cows, faded shooting stars and particle wraps, automatic language pinning with multi-language picker and installed-pack repair migration), the v1.3.0 quote-content cleanup pass (religious figures/preaching removed across all 72 decks, 1,207 poor Persian machine translations culled in a line-by-line review, catalog 125,711 quotes), and the v1.4.0 Gboard-matched key grid & Enter-as-Search pass (Gboard-exact key geometry, centered shorter rows, 11/11/10 Persian rows, Gboard symbol pages and numeric keypad, action-aware Enter/Search key). Emulator CI is configured in [`.github/workflows/ci.yml`](.github/workflows/ci.yml) for the updated flows; remaining physical checks are listed in [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md).

## Store releases — Google Play, Myket, Bazaar

From this point releases target three stores with one version (`versionName` / `versionCode` in `app/build.gradle.kts`):

- **Google Play:** `orb-voice-v<version>.aab` (Play App Signing; the private production keystore is the upload key).
- **Myket + Bazaar:** the same production-signed `orb-voice-v<version>.apk` (dual ABI, no Play services dependency).
- **Production signing key:** private keystore `keystore/orb-release.jks` + `keystore/release.env` (both gitignored; back them up — losing the key blocks all future updates). Certificate SHA-256 `16de3a4a6f4e9c3df53f6b7abfe9a1d4cafcec57076e24979356ba18e9d9f7ca`, pinned in `scripts/release-cert.sha256`. CI injects it from GitHub Actions secrets on `v*` tags; dev/PR builds without signing env still fall back to the public prerelease key and are rejected by `scripts/verify-release-artifacts.sh`.
- **Build locally:** `scripts/build-release.sh --offline` validates the production cert, builds `assembleRelease` + `bundleRelease`, verifies the APK/AAB (`scripts/verify-apk.sh` + `scripts/verify-release-artifacts.sh`) and stages `dist/orb-voice-v<version>.apk`, `.aab` and `SHA256SUMS`.
- **Tag release:** pushing `v<versionName>` (tag must match app version) builds production-signed artifacts in CI, runs verify + emulator jobs, and creates/updates the GitHub Release with the APK, AAB and `SHA256SUMS`. Store console uploads remain manual.
- **Store docs:** release runbook [`docs/store/README.md`](docs/store/README.md), listings [`docs/store/listing.md`](docs/store/listing.md), Data safety [`docs/store/data-safety.md`](docs/store/data-safety.md), privacy policy [`docs/store/privacy-policy.md`](docs/store/privacy-policy.md), assets checklist [`docs/store/assets-checklist.md`](docs/store/assets-checklist.md).
- **Upgrade note:** v1.3.0 and older sideload builds were signed with the public prerelease key. v1.4.0 is the first production-signed store release with the same package id, so existing sideload installs must be uninstalled once before installing from a store. Google Play App Signing also re-signs Play installs with Google's app signing key, so Play installs and Bazaar/Myket APK installs do not update over each other.
- **Historical artifacts:** the v1.3.0 hashes in the historical section below are the original prerelease-key-signed files. Production-signed store artifacts start with v1.4.0 and are attached to GitHub Releases.

## v1.4.0 build artifact

Published on GitHub Release <https://github.com/coding-parsa/orb-voice/releases/tag/v1.4.0> (production-signed by the `v1.4.0` tag CI; production certificate `16de3a4a…d9f7ca`):

- **Release APK (Bazaar + Myket):** `orb-voice-v1.4.0.apk` — **12,651,674 bytes**
- **SHA-256:** `c1b8a6793e3327a61cc07d5a26cba43b0c9e6e0ece7a5307750444921da7da13`
- **Play AAB:** `orb-voice-v1.4.0.aab` — **14,940,455 bytes**, SHA-256 `3f47174f7f3dcbfb521b5d1d2e409b964f64719d79d9f9ac019ec3d9953f43a4`
- **Checksums:** `SHA256SUMS` (`sha256sum -c SHA256SUMS` passes on the downloaded assets)
- **Debug APK (for adb/CI tests):** `app/build/outputs/apk/debug/app-debug.apk` — package `io.github.codingparsa.orb.debug`, version `1.4.0-debug`, versionCode 22

Local reproduction: `scripts/build-release.sh --offline --console=plain` validates the production key against `scripts/release-cert.sha256`, builds production-signed `dist/orb-voice-v1.4.0.apk` / `.aab` and `dist/SHA256SUMS` and runs the release verifiers (local byte hashes may differ from CI due to the build environment while remaining production-key signed). Google Play upload uses the AAB; Bazaar and Myket use the same APK.

## v1.3.0 build artifact (historical, prerelease-key-signed)

Built locally from this tree with `./gradlew :app:assembleRelease :app:bundleRelease` (offline with cached Android dependencies):

- **Release APK:** `app/build/outputs/apk/release/app-release.apk` — **12,581,530 bytes** (about 12.6 MB)
- **SHA-256:** `214c0acfe5b90f26d91a22056dc81aa974419e8fc9fb5150867932aceb40d0ca`
- **Play AAB:** `app/build/outputs/bundle/release/app-release.aab` — **14,880,747 bytes**, SHA-256 `c03b54eed8bcda7b22252a881d74edd8a9d4e25a2f65dc259f53e6f343e11809`
- **Debug APK (for adb/CI tests):** `app/build/outputs/apk/debug/app-debug.apk` — 24,453,803 bytes, package `io.github.codingparsa.orb.debug`, version `1.3.0-debug`, versionCode 21

```bash
sha256sum app/build/outputs/apk/release/app-release.apk
# 214c0acfe5b90f26d91a22056dc81aa974419e8fc9fb5150867932aceb40d0ca  app-release.apk
```

The `v1.3.0` release is published at <https://github.com/coding-parsa/orb-voice/releases/tag/v1.3.0> with asset `orb-voice-v1.3.0.apk` and the checksum above (plus `orb-voice-v1.3.0.aab` for Play upload). Previous releases (`v1.2.0`, `v1.1.1`, `v1.1.0`, `v1.0.0`, `v0.3.3`, `v0.3.2`, `v0.3.1`, `v0.3.0`, `v0.2.9`, `v0.2.8`, `v0.2.7`, `v0.2.6`, `v0.2.5`, `v0.2.4`, `v0.2.3`, `v0.2.2`, `v0.2.1`, `v0.2.0`, `v0.1.1`, `v0.1.0`) remain on [GitHub Releases](https://github.com/coding-parsa/orb-voice/releases). CI uploads both `app-debug.apk` and `app-release.apk` as workflow artifacts.

## UI tour — hand-authored mockups

> **These are the v0.1 hand-authored mockups, not screenshots from v0.2.** Every image below is rendered from vector source by [`scripts/gen-assets.py`](scripts/gen-assets.py). The v0.2 keyboard adds the compact voice bubble bar, suggestions/candidates, full key rows and emoji panel described below; real device screenshots were used during verification.

| Home (dark) | Models (dark) |
| --- | --- |
| [<img src="assets/mockups/01-home-dark.png" alt="Home tab (dark): setup checklist, TinyASR banner and practice field" width="300">](assets/mockups/01-home-dark.png) | [<img src="assets/mockups/02-models-dark.png" alt="Models tab (dark): searchable official TinyASR packs with download progress" width="300">](assets/mockups/02-models-dark.png) |
| Settings (dark) | Language fan (dark) |
| [<img src="assets/mockups/03-settings-dark.png" alt="Settings tab (dark): language fan, auto-stop, haptics and appearance" width="300">](assets/mockups/03-settings-dark.png) | [<img src="assets/mockups/05-keyboard-languages-dark.png" alt="Orb keyboard with the language fan expanded above the mic orb" width="300">](assets/mockups/05-keyboard-languages-dark.png) |
| Idle keyboard (dark) | Recording (dark) |
| [<img src="assets/mockups/04-keyboard-idle-dark.png" alt="Orb keyboard at rest with mic orb and EN language chip" width="300">](assets/mockups/04-keyboard-idle-dark.png) | [<img src="assets/mockups/06-keyboard-recording-dark.png" alt="Orb keyboard recording: live transcript composed into the field and a transcript pill" width="300">](assets/mockups/06-keyboard-recording-dark.png) |
| Recording (light) | Home (light) |
| [<img src="assets/mockups/07-keyboard-recording-light.png" alt="Orb keyboard recording in the light porcelain theme" width="300">](assets/mockups/07-keyboard-recording-light.png) | [<img src="assets/mockups/08-home-light.png" alt="Home tab in the light porcelain theme" width="300">](assets/mockups/08-home-light.png) |

The app mark (`assets/logo.png`, also the launcher icon source) is shown here:

<p align="center"><img src="assets/logo.png" alt="Orb app logo" width="108"></p>

## What Orb does

Orb is a voice-first keyboard that is also a complete, minimal touch keyboard.

### Voice bubble
- **Hold the bubble to speak, release to finish** (Telegram-style), or **tap once for hands-free** start/stop. The bubble sits on the **right** by default (right-thumb friendly) and can be moved to the left in **Settings → Keyboard appearance → Voice bubble side**. Finishing dictation shows no `Inserted` pill (the text itself is the feedback and the bubble never shifts).
- **Voice/typing language sync (default)** — by default the dictation language follows the touch keyboard language: pressing the globe key switches both together. **Settings → Keyboard typing → Voice language** can enable **Separate bubbles** (optional, not the default), which shows up to 5 small colored quick-language bubbles next to the voice button and lets voice/typing languages differ.
- **Globe key cycles only pinned languages** (up to 5), not every language bundled inside an installed multi-language pack (installing `en-ru-uk` no longer adds unwanted Russian/Ukrainian to the cycle unless pinned). During recording the bubble glows with your mic level and the live transcript is composed into the focused field; stopping shows `Inserted`.
- **Long-press the globe key** to fan up to **5 pinned language circles** plus a settings circle around the voice bar (the old language chip was removed in v0.3.0; a short globe tap cycles languages). The active language has a highlighted ring; tapping a language switches the active voice language and collapses the fan. **The entire top voice/quote bar is the mic button** (tap anywhere for hands-free, press and hold anywhere to talk, release/tap to stop); there is no separate mic bubble or side.
- **Offline quote decks in all 72 keyboard languages (125,711 curated quotes in v1.3.0):** English 8,625; Persian 3,560; Spanish 11,441; German 6,320; Portuguese 4,990; French 4,650; Arabic 4,603; Turkish 4,542; Russian 4,547; Ukrainian 4,652; Chinese 4,236; Japanese 4,573; Korean 4,423; Hindi 4,222; Urdu 4,486; Hebrew 4,826; Dutch 4,516; Polish 4,576; Indonesian 4,306; all 52 remaining keyboard languages 345–500 each. Curated from Sagius (CC BY 4.0), m-ric historical quotes (MIT), INNER ATLAS/Wikiquote (CC BY-SA 4.0, de/es/it), MaralGPT Persian quotes (MIT) and nassimjp (MIT), with core quotes localized per language, author names localized, poetry/self-help/hybrid-corrupt rows removed, deduped and shuffled. **v1.3.0 final cleanup:** removed religious figures/content across all decks (prophets, founders, theologians, saints, mystics, clergy, scripture/prayer/heaven/hell wording) and completed a line-by-line naturalness review of the Persian deck to cull 1,207 awkward/unintelligible machine translations (140,683 → 125,711 quotes). Quotes rotate every 15–22 s with 24 full-bar transitions and a support slide every 50 quotes.
- **30 animated keyboard themes (v1.1.0):** redesigned **Orb** default (deep glass palette, pulsing pearlescent orb hero, orbital ring and ambient aurora keyboard backdrop), selectable app palettes (**Aurora** default, **Ember**, **Forest**, **Ocean**, **Graphite**) that retint the app, Settings preview/swatch and default Orb keyboard theme, plus 24 illustrated scenes — Nature Meadow (grazing cows with stepping legs), Campfire, Aquarium, City Traffic, Cozy Cat, Rainy Window, Autumn Leaves, Cherry Blossom, Deep Ocean, Galaxy, Northern Lights, Firefly Forest, Winter Snow, Zen Koi Pond, Beach Waves, Coffee Break, Neon Cyberpunk, Candy Clouds, Tropical Jungle, Volcano Lava, Circuit Pulse, Floating Lanterns, Meditation Mandala, Dawn Birds — and upgraded Ink/Porcelain/Midnight/Warm Sand (camel with articulated stepping legs)/High Contrast. Every theme has a distinct complementary scene in the **frosted-glass microphone box** vs behind the **glass keys** (blurred backdrop on Android 12+, tinted scrim fallback on older APIs), a matching locally synthesized key sound (when Key click sound is on), and seamless continuous loops (monotonic animation clock, smooth left→right→left Warm Sand camel, back-and-forth cows, faded shooting stars). Settings shows a live preview + swatch chips.
- **Downloading a model pins its languages (v1.2.0):** single-language packs pin automatically after verification; multi-language packs open **Add languages to your keyboard?** before downloading so you choose which languages to pin for the globe cycle (already-pinned languages shown, 5-pin limit respected). Installed packs that had no pinned language (e.g. an older Persian download) are repaired once on launch.
- **Live typing** — partial results update in place; finalized chunks are committed. Leading/trailing spaces follow the surrounding text; `join` words (Chinese/Japanese) attach without spaces.
- **Mix voice and touch typing** — pressing any touch key/emoji while recording commits the current voice segment, inserts the typed text at the cursor, and automatically resumes dictation so you can speak → type a URL/word/emoji → keep speaking. Backspace during dictation deletes and keeps listening.
- **Auto-stop** — stops and finalizes at **30 / 60 / 120 s** (default 60 s). Haptics and optional key click sound are configurable.
- **Mid-recording lifecycle** — hiding the keyboard/closing the field finalizes only into the captured connection if it is still current; otherwise the final transcript is copied to the clipboard (`Copied` banner). A result is never typed into a different field.
- **Errors never block typing** — missing model, microphone permission or engine errors show a compact banner above the keys with **Open Models** / **Grant microphone** / **Retry**; letter keys keep working.
- **Back** closes an open language fan, emoji/symbols panel or shift state before hiding the keyboard.

### Complete touch keyboard
- Key rows for letters, **Shift / Caps Lock** (double-tap), auto-capitalization, grapheme-safe **Backspace** with hold-to-repeat, smart **Enter** (Send / Search / Go / Done / Next / Newline), **Space** with double-space period, `?123` numbers/symbols layer (two pages; space/Enter return to letters), language/globe key (tap cycles, long-press fan), emoji key, and long-press alternate-character popups. Selection/copy/paste and cursor dragging are handled by the host app's standard text handles (the old custom cursor/clipboard toolbar was removed in v0.2.8).
- **Language-aware symbols & digits:** Persian/Arabic/Urdu symbol pages carry `؟ ، ؛ ٪ «»` (not English `?`), Persian/Urdu show `۱۲۳۴۵۶۷۸۹۰` and Arabic shows `١٢٣٤٥٦٧٨٩٠` by default; the **Persian digits** setting switches them to English digits. English symbols never include Persian-only punctuation. Long-press digits offers the other script.
- **Typing immediately after a download:** installing your first pack from Models auto-pins its first language as the active voice language, and existing installs with no pinned language are repaired on launch. The keyboard's space bar shows the active language's native name (e.g. `فارسی`, `العربية`) instead of a script-family label.
- **All 94 catalog languages (99 entries) map to a touch layout** (25 layouts covering Latin, Cyrillic, Arabic/Persian/Urdu, Hebrew, Greek, Georgian, Armenian, Ethiopic, Devanagari, Bengali, Gurmukhi, Gujarati, Odia, Tamil, Telugu, Kannada, Malayalam, Sinhala, Thai, Lao, Khmer, Myanmar, Hangul, Japanese and Chinese). Caseless scripts with many characters (Indic/Brahmic) have a shift/secondary page. RTL layouts are supported.
- **CJK composition**: algorithmic 2-set **Hangul** composition; **Japanese** romaji→kana + kana→kanji candidates (compact JMdict-derived data); **Chinese** pinyin → simplified/traditional Hanzi candidates (compact CC-CEDICT-derived data), including localized CJK punctuation.
- **Non-destructive suggestions & personal language model (no auto-replace since v0.2.4):** automatic autocorrect rewriting was removed entirely (Settings toggle removed; legacy prefs ignored); after space a suspicious word is left untouched and an underlined `Maybe: …` chip appears in the suggestion strip — tapping it replaces the word, typing ignores it. The keyboard privately learns words **and word-pair context** from what the user types and from dictation transcripts (up to **10,000 words, 20,000 bigrams and 2,000 rejected hints per language**, batched in private prefs, with legacy 200-word lists migrated automatically). Personal frequency/recency + bigram context rank suggestions; known personal collocations avoid false hints; ignoring the same hint twice learns the typed word as intentional and stops nagging. No neural model/runtime yet (Phase 2 future work); password fields never learn.
- **Fast multi-touch typing:** each pointer is tracked independently so overlapping two-thumb taps are no longer dropped; pressed highlights/swipe trails render without recomposing the key grid. Holding Backspace repeats, and **sliding the finger left while holding accelerates deletion** (down to ~19 ms per character).
- **Optional suggestions and swipe typing for every language**: 71 compact offline word lists are bundled (frequency-ranked where frequency data is available, open word lists for the rest); **word suggestions are OFF by default since v1.1.1** — enable them in Settings → Keyboard typing to see up to three suggestions in a glass strip **above the microphone box**, which stays full height and never moves; suspicious words get tap-only `Maybe:` hints (never automatic replacement since v0.2.4), and swipe gestures are decoded by a generic spatial+frequency scorer only when explicitly enabled (off by default, with strict jitter-safe thresholds).
- **Emoji picker**: ~1,900 Unicode emojis with categories, English **and Persian** keyword search, persisted recents, skin-tone long-press variants, and version filtering against the device's emoji font so newer emojis do not render as tofu boxes.
- **App UI language:** English, فارسی, العربية, Türkçe, Español, Français and Deutsch — follows the phone language by default, switchable live in **Settings → App language** (RTL supported; natural human-written copy, including casual Persian).
- **Password fields** disable suggestions, autocorrect and emoji recents; text is only ever inserted through the focused field's `InputConnection`.

### Model library — no models bundled
The APK contains **no ASR models**. All **38 official TinyASR packs** (37 current + legacy `en-fa`) are searchable in **Models** by pack/language name or code:

- Download uses Android `DownloadManager` to app-specific external storage, with progress, **Cancel**, **Retry**.
- Every archive is verified on-device against the exact compressed **size + SHA-256** from [`app/src/main/assets/catalog.json`](app/src/main/assets/catalog.json), now generated from the **actual bytes served by the pinned GitHub raw URLs** for commit `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (the v0.1.1 catalog mixed Hugging Face metadata with GitHub files, causing 15 packs — including Persian `fa` — to fail verification at 100%).
- Unpacking is bounded (256 MB pack / 64 MB helper), requires valid gzip, checks the `TZF` model magic, writes to a temp file and atomically renames into app-private storage; corrupt files are removed and reported with Retry.
- Download IDs/progress persist across process death; cancel removes the DownloadManager job and partial files. **Silero VAD** (1.9 MB compressed / 2.2 MB unpacked) downloads automatically with the first pack.
- **One resident pack at a time** in the engine; removing a pack deletes its file, unpins its languages and falls back to another pinned language or `NoModel`.

### Companion app
Three tabs in the bespoke Orb theme (coral / magenta / violet over deep ink or porcelain, bundled Outfit typeface, hand-drawn `OrbIcons`):

- **Home** — live setup checklist, "Start with English" card, practice field (voice or typing), privacy card.
- **Models** — installed count/storage, search, VAD status, pack cards with install state, detail sheet for pinning/unpinning languages.
- **Settings** — **App language**, language fan, auto-stop, haptics, **Keyboard appearance** (including **Fan side: Right/Left**) (30 animated themes with live preview + swatch chips, 7 accent colors, theme/gradient/photo background via Android Photo Picker, 3 key fonts, Compact/Standard/Tall height, theme-matched key click sound, reset), **Keyboard typing** (word suggestions off by default — when enabled they appear in a strip above the mic box without resizing it — optional non-destructive **Autocorrect** hint default off, optional swipe typing, double-space period, **Persian digits** on/off default on, quotes & support, typing-language override), on-device models, privacy, About, licenses & notices.

## Install and first run (sideload)

**Requirements:** Android phone with `arm64-v8a` or `armeabi-v7a` on **Android 8.0 (API 26)+**, a microphone, and internet for the initial model download. Budget ~7 MB for the v0.2 release APK (or ~17 MB for the debuggable test build), plus ~33.4 MB compressed / ~38.3 MB unpacked per model pack and ~2.2 MB unpacked for the VAD helper.

1. Install `app/build/outputs/apk/release/app-release.apk` (or the CI artifact `app-release.apk`) on the phone. Allow installing unknown apps for your browser/file manager; the pre-release is signed with the public pre-release key (not production-signed).
2. Open **Orb**. On **Home**, tap **Start with English** (or pick any pack in **Models** — all 38 now download and verify). This downloads the pack + Silero VAD, verifies them and pins the language.
3. Follow the **Set up Orb** checklist: grant **Microphone**, **Enable Orb keyboard**, **Switch to Orb keyboard**.
4. Open any text field (or Orb's **Practice field**):
   - **Hold the voice bubble** and speak, then release; or **tap** it for hands-free start/stop.
   - **Type** with the touch keys, dictate by tapping or holding anywhere on the top voice bar, switch languages with the globe key (long-press it to open the language/settings fan), open **?123** for numbers/symbols (two pages with `#+=`/`123` toggle; space or Enter returns to letters), open **☺** for emoji (including search and recents); use the host app's text selection handles for copy/paste and cursor movement.
   - While recording, type a word/URL/emoji with the touch keys — Orb commits the voice segment, inserts your text, and resumes listening.
5. Try **Settings → Keyboard appearance / Keyboard typing** to change theme, accent, background (including a photo from the gallery), font, height, sound, suggestions/swipe and typing language.
6. See **Settings → About Orb → Licenses & notices** for third-party notices (including keyboard data sources).

Real-device testing steps are in [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md). Report failures with device/Android version and steps via [GitHub Issues](https://github.com/coding-parsa/orb-voice/issues).

## Privacy

Orb is built so your voice stays yours.

- **Audio is captured only while you are dictating**, through Android's `RECORD_AUDIO` permission (`AudioRecord`, 16 kHz mono PCM16, `VOICE_RECOGNITION` source with `MIC` fallback). Audio is processed in memory as normalized floats and is never written to app storage, shared storage, MediaStore or external folders. There is no audio-file transcription.
- **All speech recognition runs locally** in TinyASR on the phone's CPU. There is no cloud service, account, sync, telemetry, analytics, crash reporter or advertising SDK.
- **The network is used only to download official model archives** from the catalog URLs (GitHub raw files pinned to the upstream commit), verified against the SHA-256 and size bundled in `catalog.json`. Cleartext HTTP traffic is disabled (`usesCleartextTraffic="false"`). Touch typing, layouts, emoji, dictionaries, themes and suggestion/swipe/CJK processing work **fully offline** with no network requests.
- **No overlay and no accessibility service.** Orb is a standard `InputMethodService`. It requests only:
  - `RECORD_AUDIO` — voice capture while dictating;
  - `INTERNET` — download user-chosen model packs and the VAD helper;
  - `ACCESS_NETWORK_STATE` — let `DownloadManager` report download state.
  AndroidX adds its internal signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; there are no storage, location, contacts or "display over other apps" permissions, and there is no `AccessibilityService`, `SYSTEM_ALERT_WINDOW` or overlay service.
- **Data stays on-device.** Settings, download state and emoji recents live in private `SharedPreferences` files; installed models live under app-private `files/models/` and `files/vad/`; a custom keyboard background photo is read only from the URI you choose with Android Photo Picker. Android backup is disabled (`allowBackup="false"`). Uninstalling the app or choosing **Remove all models** deletes the downloaded files.
- **Keyboard data is bundled offline** under `assets/keyboard/` (emoji metadata ~0.3 MB, 71 dictionaries ~6 MB, CJK candidate data ~2.5 MB; ~8.2 MB uncompressed before APK compression). No keystrokes or suggestions leave the device; password fields disable suggestions/autocorrect/emoji recents.
- In the keyboard, text is inserted only through the focused field's `InputConnection` while Orb is the active keyboard. If that field disappears mid-dictation, the final text is copied to the clipboard (user-visible `Copied` banner) instead of being sent elsewhere.

The same statement appears in the app under **Settings → Privacy**.

## Architecture

Orb is a single `:app` module: Kotlin + Jetpack Compose Material 3 UI, a standard Android IME, and a small C JNI bridge over a pinned, prebuilt TinyASR static library.

```text
app/src/main/
├── AndroidManifest.xml          # 3 permissions, OrbImeService bound by BIND_INPUT_METHOD
├── assets/catalog.json          # generated: 38 packs + VAD, sizes/SHA-256 from the pinned GitHub bytes
├── assets/keyboard/             # offline emoji.json, cjk_zh/ja.json, dicts/*.json (71 languages)
├── cpp/
│   ├── CMakeLists.txt           # builds liborb_tinyasr_jni.so from tinyasr_jni.c + prebuilt libtinyasr.a
│   ├── tinyasr.h                # copied from upstream at the pinned commit
│   └── tinyasr_jni.c            # JNI bridge: UTF-8 byte[] JSON, safe handles, file limits
├── res/                         # Compose launch theme, launcher icon, Outfit fonts, raw license texts
└── java/io/github/codingparsa/orb/
    ├── OrbApp.kt, MainActivity.kt        # Application graph, single-activity host
    ├── data/                             # Catalog, DownloadMessages, ModelInstaller, ModelManager, Settings*
    ├── download/DownloadBackend.kt       # seam over Android DownloadManager
    ├── engine/                           # NativeBridge, EngineController, TranscriptAssembler, SeparatorRules
    ├── keyboard/                         # pure JVM-testable keyboard brain: layouts, comp., emoji, dictionaries, controller
    ├── ime/                              # OrbImeService, ImeController, DictationStateMachine, OrbEditor, AndroidKeyboardEditor, SatelliteLayout
    └── ui/                               # OrbVisuals, OrbIcons, KeyboardColors, theme/, app/ (Home/Models/Settings), ime/ (keyboard Compose UI)
```

### Key flows and contracts

- **IME UI hosting.** `OrbImeService` (an `InputMethodService`) inflates a `ComposeView` and attaches a custom `ViewTreeLifecycleOwner`/`ViewTreeSavedStateRegistryOwner`/`ViewTreeViewModelStoreOwner` (`OrbImeViewOwner`), so Compose works inside the keyboard window without an Activity. Back is intercepted in `OnKeyDown` to collapse an open language fan first.
- **State machine.** `DictationStateMachine` + `ImeController` handle Idle → Loading → Recording → Finishing, double taps, ignored taps while loading, auto-stop, permission/model errors, arc open/close and haptic triggers. Each dictation carries a session token; results from a stale token are discarded.
- **Text insertion.** `OrbEditor` wraps the captured `InputConnection` and tracks the composing span. `SeparatorRules` computes a leading space (needed only when the character before the original cursor exists and is not whitespace or an opening bracket/quote) and a trailing space (needed only when the character after the original cursor exists and is not whitespace or closing/trailing punctuation). If the connection is lost or the text around the span changed unsafely, composing is cleared and the final text is copied to the clipboard instead.
- **Transcript assembly.** `TranscriptAssembler` consumes TinyASR's event arrays (`commit`, `partial` with `open`/`tail`, `replace`, `language`, `eou`) and produces `committed`, `partial`, `displayText` and `finalText`. `join: true` suppresses the separating space; empty/whitespace words are skipped; malformed JSON surfaces an error rather than crashing. Its spacing rules mirror the upstream engine.
- **Engine thread.** A dedicated `HandlerThread` (`EngineController`) serializes load/start/push/finish/free and owns the single `AudioRecord` session. Audio is read in 100 ms chunks, converted to floats, and pushed to the JNI session. Only one model pack is loaded at a time; the previous pack is freed before loading the next.
- **JNI bridge.** `tinyasr_jni.c` exposes `nativeVersion`, `nativeLoad(asrPath, vadPath)`, `nativeFree`, `nativeLangs`, `nativeSessionNew`, `nativeSessionPush`, `nativeSessionFinish`, `nativeSessionFree` and `nativeLastError`. JSON crosses JNI as UTF-8 `byte[]` (never modified UTF-8) so every script and non-BMP character survives. Model loading enforces regular-file and size-limit checks (256 MB model / 64 MB VAD), rejects empty paths and unknown language codes, and tolerates null/zero/double-freed handles.
- **Native build.** `scripts/build-native.sh` fetches the pinned TinyASR commit sparse (no upstream models), checks the checked-out commit hash, cross-compiles `libtinyasr.a` for `aarch64-linux-android` (`arm64-v8a`) and `armv7-linux-androideabi` (`armeabi-v7a`, with NEON explicitly enabled because TinyASR's ARM kernels require it) using NDK r27 clang, and copies the archives to the git-ignored `app/src/main/cpp/prebuilt/<abi>/`. CMake sets `ANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES` and `-Wl,-z,max-page-size=16384` on the JNI library for both ABIs, and links `tinyasr_jni.c` + `libtinyasr.a` into `liborb_tinyasr_jni.so`. The optional `--host` mode builds the same static library for x86_64 to test the exact bridge against the real engine.
- **Downloads and installs.** `ModelManager` drives `DownloadManager` through `DownloadBackend`, persists download IDs and installed state in `SharedPreferences`, reconciles on launch/resume, and runs `ModelInstaller` (size + SHA-256 check → bounded gzip unpack → TZF magic check → temp file → atomic rename → cleanup on any failure). `ModelInstaller` is pure JVM code and is unit-tested on the host.
- **Catalog generation.** `scripts/gen_catalog.py` downloads (cached in `~/.cache/orb-build/models`) and validates the actual pinned GitHub raw `.gz` files, then computes and writes their exact sizes and SHA-256; `--check` verifies the committed catalog matches those bytes. The catalog has 38 packs, 94 distinct language codes (99 pack-language entries) and the VAD helper. `scripts/test_gen_catalog.py` covers cache/download/validation/catalog building.
- **Touch keyboard core.** `keyboard/KeyboardController` is a pure JVM-tested state machine (keys, shift/caps, secondary pages, popups, composing, suggestions/swipe, emoji, clipboard/cursor, language cycling, password privacy). `KeyboardLayouts` maps every catalog language to 25 layouts; `Composition.kt` implements Hangul, romaji→kana and pinyin helpers; `DictionaryEngine.kt` implements per-language suggestions, non-destructive typo candidates and swipe decoding; `EmojiCatalog.kt` parses the generated emoji asset. `AndroidKeyboardEditor` adapts `InputConnection`/`EditorInfo`.
- **Typing while dictating.** Touch-key actions go through `ImeController.enqueueKeyboardAction`: during `Recording` the current voice segment is stopped/finalized, the typed action is queued and applied, then dictation automatically restarts in the same language. Any pending touch-keyboard composing word is committed before voice starts.
- **Keyboard assets.** `scripts/gen_emoji.py` builds `emoji.json` from Unicode emoji-test + CLDR en/fa annotations (with per-emoji version for device filtering); `scripts/gen_keyboard_data.py` builds the 71 word dictionaries (wordfreq / wooorm dictionaries / all-words / LibreOffice fallbacks) and CC-CEDICT/JMdict candidate maps. `scripts/test_keyboard_data.py` validates them.
- **Release build.** `release` is non-debuggable, R8-minified and resource-shrunk, signed with the committed pre-release key (`keystore/orb-prerelease.jks`, password in `app/build.gradle.kts`; explicitly not a production key). `debug` stays debuggable for CI instrumentation/run-as seeding. `scripts/verify-apk.sh` accepts either APK and verifies package/version, permissions, dual ABI, 16 KB alignment, signatures, assets and license resources.

### Dependencies and versions

- Android Gradle Plugin **8.11.1**, Gradle **8.13**, Kotlin **2.2.0**, Compose BOM **2025.06.01**, JDK **17**.
- `minSdk 26`, `compileSdk`/`targetSdk 36`, build-tools **36.0.0**, NDK **27.0.12077973**, CMake **3.22.1**.
- Only AndroidX / Compose dependencies at runtime; JSON via `org.json`; downloads via `DownloadManager`. No third-party ASR, analytics, UI or icon libraries.
- TinyASR pinned at commit `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (C API version 9).
- No bundled ASR models, no bundled icon packs; Outfit fonts are bundled under OFL-1.1, and offline keyboard JSON assets (emoji, dictionaries, CJK candidates) are bundled with the attributions in [`NOTICE`](NOTICE).

## Build from source

Prerequisites: JDK 17, Android SDK with platform 36 / build-tools 36.0.0 / NDK 27.0.12077973 / CMake 3.22.1, Rust (stable) with the `aarch64-linux-android` and `armv7-linux-androideabi` targets, Python 3, and a C compiler for host tests.

```bash
# 1. Fetch pinned TinyASR, build libtinyasr.a for arm64-v8a + armeabi-v7a (+ host library for tests)
rustup target add aarch64-linux-android armv7-linux-androideabi
scripts/build-native.sh --host

# 2. Build debug + release APKs, run unit tests and lint
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
# APKs: app/build/outputs/apk/debug/app-debug.apk
#       app/build/outputs/apk/release/app-release.apk

# 3. Verify both APKs statically (permissions, ABI, assets, no models, licenses)
scripts/verify-apk.sh app/build/outputs/apk/debug/app-debug.apk
scripts/verify-apk.sh app/build/outputs/apk/release/app-release.apk
```

`ANDROID_HOME` defaults to `~/Android/Sdk`; set `ANDROID_NDK_HOME` if your NDK is elsewhere. For throttled networks, pass a Google Maven mirror with `-PorbGoogleMaven=https://your.mirror/google` (used for local verification here; CI uses the default repositories).

### Real TinyASR engine host test

The host test compiles the same `tinyasr_jni.c` against the host `libtinyasr.a` and runs the full JVM suite plus `NativeBridgeHostTest`, which loads the real `en-ru-uk` model and Silero VAD, checks language listing, error handling and handle safety, and transcribes the bundled reference WAV through `TranscriptAssembler`.

```bash
# Downloads + verifies en-ru-uk.tzf.gz and silero_vad.onnx.gz against catalog.json
# into ~/.cache/orb-build/models (override with ORB_MODEL_CACHE).
scripts/fetch-test-models.sh
scripts/build-native.sh --host
scripts/test-host-engine.sh
```

`test-host-engine.sh` validates the cached archives, unpacks them into `.host-build/test-models/`, builds `.host-build/liborb_tinyasr_jni.so` with `gcc` if needed, and runs `./gradlew :app:testDebugUnitTest` with `ORB_NATIVE_LIB`, `ORB_TEST_MODEL_DIR` and `ORB_REQUIRE_NATIVE=true`.

### Catalog, assets and CI

```bash
python3 scripts/gen_catalog.py --check   # verify committed catalog against pinned GitHub bytes (cached)
python3 scripts/gen_catalog.py           # regenerate catalog.json (downloads/caches/validates pinned files)
python3 scripts/test_gen_catalog.py      # generator unit tests (no network)
python3 scripts/test_keyboard_data.py    # validate 71 dictionaries + emoji/CJK assets
python3 scripts/gen_emoji.py --check     # verify emoji.json matches Unicode/CLDR sources
python3 -m venv .venv && .venv/bin/pip install wordfreq  # optional frequency source
.venv/bin/python scripts/gen_keyboard_data.py            # rebuild dictionaries/CJK

# Regenerate README assets (needs Pillow, rsvg-convert and Outfit installed for fontconfig,
# or pass ORB_FONT_DIR=/path/to/outfit-ttfs)
python3 scripts/gen-assets.py
```

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs on pushes to `main`, pull requests and manual dispatch: JDK 17, Android SDK packages (platform 36, build-tools 36.0.0, NDK r27, CMake 3.22.1), Rust with the `aarch64-linux-android` and `armv7-linux-androideabi` targets, cached + verified test models, native libraries for both ABIs + host, `scripts/test-host-engine.sh`, script unit tests, `lintDebug`, `assembleDebug`, `assembleDebugAndroidTest`, `assembleRelease`, static verification of both APKs, and uploads debug/release/test APKs as workflow artifacts. A second job matrix boots Android emulators (API 35 `arm64-v8a` 4 KB, API 36 `arm64-v8a` 16 KB, API 30 `armeabi-v7a` 4 KB), installs the debug APK, seeds the verified model + VAD, checks the Home UI, runs `NativeBridgeDeviceTest` and the updated `ImeFlowDeviceTest` (fan, language switch, typing, symbols, emoji, dictation), and uploads device/logcat/UI dumps. No secrets are required.

## Verification

Recorded on **2026-12-22** on local Linux x86_64 (JDK 17 / Android SDK 36 / NDK 27.0.12077973 / CMake 3.22.1) and a physical **Redmi Note 10 Pro (Android 13 / API 33, arm64-v8a)** attached over USB. Emulator CI was not re-run locally after the v0.2 changes; the workflow is updated for v0.2.

| Check | Command | Result |
| --- | --- | --- |
| Catalog freshness | `python3 scripts/gen_catalog.py --check` | Up to date: 38 packs; all sizes/SHA-256 recomputed from pinned GitHub bytes (15 packs corrected vs v0.1.1) |
| Script unit tests | `python3 scripts/test_gen_catalog.py; python3 scripts/test_keyboard_data.py; python3 scripts/test_check_apk_16k.py` | **13 + 3 + 15 tests, 0 failures** |
| JVM unit tests (no native lib) | `./gradlew :app:testDebugUnitTest` | **250 tests, 0 failures, 0 errors, 9 skipped** (the 9 `NativeBridgeHostTest` cases need the host library) |
| Real TinyASR engine host test | `scripts/test-host-engine.sh` | **250 tests, 0 failures, 0 errors, 0 skipped**; `NativeBridgeHostTest: tests=9 skipped=0 failures=0 errors=0` |
| Android lint | `./gradlew :app:lintDebug` | Passes: **0 errors**, 30 warnings |
| Release APK | `./gradlew :app:assembleRelease` | `app-release.apk`, **12,581,530 bytes**, SHA-256 `214c0acfe5b90f26d91a22056dc81aa974419e8fc9fb5150867932aceb40d0ca` |
| Play AAB | `./gradlew :app:bundleRelease` | `app-release.aab`, **14,880,747 bytes**, SHA-256 `c03b54eed8bcda7b22252a881d74edd8a9d4e25a2f65dc259f53e6f343e11809` |
| Debug APK | `./gradlew :app:assembleDebug` | `app-debug.apk`, **24,453,803 bytes**, SHA-256 `b54c45fb1673b211bf62fd95ba3eaa6ab4faced6c5936fea17451be0ef506f1d` |
| APK badging | `aapt2 dump badging` / `scripts/verify-apk.sh` | release package `io.github.codingparsa.orb` version `1.3.0` code 21; debug `io.github.codingparsa.orb.debug` `1.3.0-debug` code 21; minSdk 26, targetSdk 36, `arm64-v8a` + `armeabi-v7a` |
| Static APK checks | `scripts/verify-apk.sh app/build/outputs/apk/{debug,release}/...apk` | Both pass: only `RECORD_AUDIO`, `INTERNET`, `ACCESS_NETWORK_STATE` (+ AndroidX receiver permission); no accessibility/overlay/cleartext/backup; dual ABI 16 KB aligned; v1+v2+v3 signatures; `assets/catalog.json` + 71 dictionaries + 72 quote decks + emoji/CJK assets, no model archives; license notices bundled |
| Physical phone — fixed model download | Release APK on Redmi Note 10 Pro (Android 13) | Persian `fa` pack (35.8 MB; previously failed at 100%) downloaded and became **Installed**; VAD installed; detail sheet shows updated 35.8 MB size; storage total 40.5 MB. On v0.2.1 the first downloaded pack auto-pins its language (4/4 setup ready instead of stuck on "No active language"). |
| Physical phone — touch keyboard | Release APK on Redmi Note 10 Pro | Auto-capitalized typing (`Hello` from taps), suggestions (`hell`, `hello`), `?123`/symbols, emoji panel (categories, search mode), backspace, emoji insert/delete, language layouts (EN Latin / FA Persian with RTL UI), swiping on the Persian layout decoded `صف `, proof that Persian taps insert text (`سیب`) after the v0.2.1 InputConnection fix, long-press/popup logic unit-tested |
| Physical phone — voice + mixed typing | Release APK on Redmi Note 10 Pro | Hold/tap bubble recording (bubble on the right by default), live Persian transcript label `دارم گوش می‌دم…`, release/stop, final text inserted (`To me, it's not. A short moment.`), JNI engine loaded from release APK; pressing a key during recording committed the voice segment, inserted the key, and automatically restarted listening |
| Physical phone — v0.2.2 UX pass | Release APK v0.2.2 on Redmi Note 10 Pro (Android 13) | No `Inserted` pill and voice bubble fixed during recording (accent bounds before/rec/after `1530–1627` / `1529–1628` / `1530–1627`); real microphone dictation inserted `The Lord World this is a voice typing test.` with no banner; globe cycled only pinned EN↔FA (RU/UK stayed out); Sync changed layout + voice together; Separate bubbles showed FA/EN and changed voice independently of typing layout; 20 rapid taps in 690 ms produced 20 characters; overlapping two-finger `TouchRolloverDeviceTest` passed on device; Backspace 1.5 s hold deleted 13 chars stationary vs 35 dragging left; autocorrect off kept `teh ` with underlined `Maybe: the` that fixed on tap and was ignored while typing; typed `zxqv` was learned locally and suggested after typing `zxq`. |
| Physical phone — v0.2.3 personal model | Release APK v0.2.3 update over v0.2.2 on Redmi Note 10 Pro (Android 13) | Legacy `user_words_en` migrated automatically: prefix `zxq` still suggested `zxqv`; typing `wrold ` showed `Maybe: world`, ignoring twice suppressed the hint and learned `wrold`; after hiding the keyboard (flush) + force-stop + relaunch, prefix `wro` showed personal suggestion `wrold` first and `wrold ` gave no hint — persistence and non-annoying behavior verified on device. |
| Physical phone — v0.2.4 typing fluency | Release APK v0.2.4 on Redmi Note 10 Pro (Android 13) | Tap in gap between `q`/`w` inserted `q` (previously dropped); 40 rapid taps (`q`×20, `e`×20) in 1.47 s inserted all 40 characters; Backspace drag hold deleted 41 chars; `teh ` stayed unchanged with `Maybe: the`; dictation in Google Messages inserted `Hello world, this is a voice typing test.` with no `Copied` banner. |
| Physical phone — v0.2.5 chrome/symbols | Release APK v0.2.5 on Redmi Note 10 Pro (Android 13) | 34 dp language circle beside mic left of bubble (and mirrored right of mic in Left-hand mode); fan opens on thumb side with FA/EN/settings, no dim scrim, mirrored to left in left mode; helper text visible then removed after ~3.2 s; cursor/clipboard tools in voice bar opposite mic and clipboard menu opens full-width; Enter inserted newline in practice field and Telegram reports multiline `0x24001` + `DONE` action (now resolved to newline by `EnterKeyPolicy`); symbol pages 1 and 2 both rendered and toggled with `#+=`/`123`, all ASCII punctuation plus common extra/Persian symbols present. |
| Physical phone — v0.2.6/0.2.7 quote/support | Release APK v0.2.7 on Redmi Note 10 Pro (Android 13) | Fresh install + English/Persian packs: helper tip fades into quote slideshow rotating ~8 s with procedural transition observed; Settings `Quotes & support` toggle; Support Orb card/page with addresses and **Copy address** → `Copied`; status-bar inset fixed. |
| Physical phone — v0.2.8 quote/toolbar | Release APK v0.2.8 on Redmi Note 10 Pro (Android 13) | Cursor/clipboard toolbar removed and voice-bar text uses full width; Persian deck shows heavy prose translations (Nietzsche/Schopenhauer/etc, no Hafez poetry); English deck shows Porphyry/Einstein/etc from 4,222-quote dataset; long quotes scale to 2–3 lines without overlap. |
| Physical phone — v0.2.9 localized helper/layout | Release APK v0.2.9 on Redmi Note 10 Pro (Android 13) | English helper English; Persian keyboard with English UI shows natural Persian helper (`نگه دار تا حرف بزنی · فارسی` / `یه بار بزن شروع می‌شه، باز بزن تموم می‌شه`); idle voice/quote bar now fills the 34 dp strip slot (92 dp) with no gap and larger 4-line quotes; typing shows suggestions strip while total keyboard height stays the same; adaptive 15–22 s quote duration unit-tested and observed rotation. 48-hour expiry unit-tested. |
| Physical phone — v0.3.0 centered/symbols | Release APK v0.3.0 on Redmi Note 10 Pro (Android 13) | Helper/support/quote copy centered in keyboard language with author accent color only (no dash); language chip gone and long-press globe opens EN/FA/settings fan; Persian symbols show `؟ ، ؛` + `۱۲۳۴۵۶۷۸۹۰` and space returns to letters; English symbols show no Persian punctuation; Settings shows Persian digits toggle ON; screen-recorded transition lightning spans full voice bar behind the mic. |
| Physical phone — v0.3.1 whole-bar mic | Release APK v0.3.1 on Redmi Note 10 Pro (Android 13) | Entire rounded voice bar is a large mic surface (no bubble) with more room for centered quotes; Persian recording status shows `دارم گوش می‌دم…` / `حالا حرف بزن · برای پایان بزن یا رها کن`; quote author renders inline after quote in accent color (no dash); Persian punctuation sits at left end of RTL centered sentence; backspace hold/drag shows filling boost bar at bottom of key; Settings shows Autocorrect toggle OFF by default and Fan side label. |
| Physical phone — v0.3.2 content pass | Release APK v0.3.2 installed on Redmi Note 10 Pro (Android 13, versionCode 15) | ADB install succeeded; on-device visual smoke test blocked by the phone PIN lock screen. Quote content validated by 232 JVM/host tests + 72-deck/language/format/filter checks (140,683 quotes). |
| Physical phone — v0.3.3 animated themes | Release APK v0.3.3 installed on Redmi Note 10 Pro (Android 13, versionCode 16) | ADB install succeeded; on-device visual smoke blocked by PIN lock screen. 30 themes/30 sound WAVs validated by 234 JVM/host tests; scenes are procedural Compose Canvas with shared animation clock, theme preview in Settings. |
| Physical phone — v1.0.0 final | Release APK v1.0.0 installed on Redmi Note 10 Pro (Android 13, versionCode 17) | ADB install succeeded; on-device visual smoke still blocked by PIN lock screen. Final automated pass: 235 JVM/host tests, 0 lint errors, APK/AAB verification. |
| Physical phone — v1.1.0 visual polish | Release APK v1.1.0 (versionCode 18) installed over v1.0.0 on unlocked Redmi Note 10 Pro (Android 13) | Verified visually: Aurora Home/Settings + palette picker, Ember live switch (app + Orb preview/accent), light Porcelain glass keyboard, dark Orb glass keyboard with distinct hero orb vs aurora backdrop, Warm Sand camel mic box vs dune keyboard backdrop (animation confirmed across frames), Persian RTL helper/quote copy, readable gradient CTA in model sheet. MIUI reset default IME to Gboard after `adb install -r`; Orb reselected with `adb shell ime set`. |
| Physical phone — v1.1.1 suggestions strip | Release APK v1.1.1 (versionCode 19) installed over v1.1.0 on unlocked Redmi Note 10 Pro (Android 13) | Verified migration turned Word suggestions off: Persian touch typing showed no word suggestions and mic box stayed full height; enabling the toggle showed the updated strip copy and English `teh` produced `the / ten / tea` in a glass strip above the full-size mic box with mic box and keys in unchanged screen positions. |
| Physical phone — v1.2.0 loops & language pins | Release APK v1.2.0 (versionCode 20) installed over v1.1.1 on Redmi Note 10 Pro (Android 13) | Warm Sand montage at 0/10/20/30 s confirmed clean camel walking right, turning and walking left (mirrored) across the old 24 s reset boundary with no teleport; Models multi-language pack opened the language picker with existing English Pinned and ES/IT/PT selected; single-language Greek pack started downloading without a dialog and Cancel restored Not installed; Reset restored Aurora/System/Orb/Mint. |
| Physical phone — v1.3.0 quote cleanup | Release APK v1.3.0 (versionCode 21) installed via adb on Redmi Note 10 Pro (Android 13) | ADB install succeeded; on-device visual quote smoke blocked by phone PIN lock screen. Quote content validated by 250 JVM/host tests, new religious-content regression test, 72-deck audits (140,683 → 125,711; Persian 5,403 → 3,560). |
| Physical phone — v1.4.0 Gboard grid + Enter Search | Release APK v1.4.0 (versionCode 22) on Redmi Note 10 Pro (Android 13, 1080×2400 @440 dpi) | Captured Gboard reference screenshots for English/Persian/symbols/numeric; Orb key-grid rows align within ≤1 px vertically (`1711/1850/1988/2127` vs `1712/1850/1989/2128`) and key centers within ≤2 px horizontally; Persian rows 11/11/10 with ژ/چ; Google search bar Enter shows Search magnifier; symbol pages 0/1 + numeric page navigation and `1+2` input verified. |
| Physical phone — customization & languages | Release APK on Redmi Note 10 Pro | Settings → Keyboard appearance renders all themes/accents/background/font/height/voice-side controls; switching to **Midnight Blue** applied live to the keyboard; **App language → فارسی** switched the whole app live to RTL Persian (Home, Models, Settings, keyboard hints/cards) while keeping keyboard keys LTR with the voice bubble on the right; native language name `فارسی` shown on the space bar/hint; 6 non-English locale maps validated by unit tests |
| Physical phone — performance | `adb shell dumpsys gfxinfo` (release build, 6 flings per tab) | Home: 2.67% janky, 90th pct 22 ms; Models: 2.05% janky, 90th 13 ms; Settings: 3.52% janky, 90th 17 ms. The old debuggable build measured 14.29% janky / 90th 36 ms on Models — shipping the minified non-debuggable release build removed the lag |
| Emulator CI v0.2 | `.github/workflows/ci.yml` | Workflow updated to build/verify both APKs and run updated `ImeFlowDeviceTest` (typing/symbols/emoji + dictation) on API 35/36/30; **not yet run in this workspace** |

> **v1.0.0 final note:** first stable release. Final audit added explicit no-backup/data-extraction rules, accent color applied to all 30 themes, palette contrast regression tests, zero-size Canvas guards, lint cleanup (0 errors, 31 warnings) and signed APK + Play AAB. All prior features (72-language quote decks, 30 animated themes and matching sounds, full-bar microphone box, localized helper/status, BiDi fix, smart symbols, optional default-off autocorrect, language fan, voice dictation) are included. Covered by **235 JVM tests**, 235/235 host tests, script tests and APK verification; see `CHANGELOG.md`, `docs/specs/orb-v1.0.0-final-hardening.md` and `docs/PLAY_RELEASE.md`. Google Play upload requires Play Console credentials/private upload key not present in this workspace.
>
> **v1.1.0 visual-polish note:** new product identity and glass/touch polish. Added **Aurora** default palette with selectable **Ember/Forest/Ocean/Graphite**, light/dark schemes and deeper readable CTA gradients; redesigned Orb theme/keyboard palette/preview; distinct complementary mic-box vs keyboard Canvas scenes for all 30 themes; frosted-glass backdrop blur (API 31+) with tinted scrim fallback, glass keys/mic box/suggestion strip; articulated camel and cow stepping animation plus richer ambient scenes; 7-locale palette strings. Covered by **240 JVM tests**, 240/240 host tests, 0 lint errors / 30 warnings, script tests and debug/release APK + AAB verification; visually smoke-tested on the unlocked physical Redmi Note 10 Pro. See `CHANGELOG.md` and `docs/specs/orb-v1.1.0-visual-polish.md`.
>
> **v1.1.1 suggestions-strip note:** word suggestions now default OFF with a one-time migration for existing installs, and the optional strip sits above the always-full-size microphone box. When enabled, 34 dp is reserved so the mic box/keys never jump while typing. Covered by **242 JVM tests**, 242/242 host tests, 0 lint errors / 30 warnings, script tests and debug/release APK + AAB verification; physically verified on Redmi Note 10 Pro. See `CHANGELOG.md` and `docs/specs/orb-v1.1.1-suggestions-strip.md`.
>
> **v1.2.0 loop/language-pins note:** monotonic animation clock removes the 24 s snap across all themes; Warm Sand camel is back to the compact original silhouette and ping-pongs smoothly left↔right (mirrored), cows patrol back and forth, and shooting stars/particles fade seamlessly at loop edges. Model downloads now pin languages (single-language automatic, multi-language picker before download, installed-pack repair migration). Covered by **249 JVM tests**, 249/249 host tests, 0 lint errors / 30 warnings, script tests and debug/release APK + AAB verification; physically verified on Redmi Note 10 Pro. See `CHANGELOG.md` and `docs/specs/orb-v1.2.0-seamless-loops-language-pins.md`.
>
> **v1.4.0 Gboard grid + Enter-as-Search note:** the touch keyboard now follows Gboard's key grid (10-column Latin / 11-column Persian Gboard rows, centered shorter rows, 1.5-column Shift/Backspace, 1.5/1/1/4/1/1.5 bottom row, 40.6 dp keys with 9.8 dp vertical gap and bottom-anchored Gboard coordinates), plus Gboard symbol pages and numeric keypad. Enter now resolves multiline Google search-bar fields (`TYPE_TEXT_FLAG_MULTI_LINE` + `IME_ACTION_SEARCH`) as Search with an action-aware Search/Send/Go/Done/Next/Return key face. Covered by **259 JVM tests**, 259/259 host tests, 0 lint errors / 37 warnings, release script tests and production-signed APK/AAB verification; physically verified on Redmi Note 10 Pro. See `CHANGELOG.md` and `docs/specs/orb-gboard-key-grid.md`.
>
> **v1.3.0 quote-content cleanup note:** all 72 quote decks were cleaned of religious figures (prophets, founders, theologians, saints, mystics, clergy) and religious/preachy content (5,340 author-removed + 8,425 content-removed), and the Persian deck was line-by-line reviewed to cull 1,207 awkward/unintelligible machine translations (140,683 → 125,711 quotes; Persian 5,403 → 3,560). New `QuoteCatalogTest` guards religious authors/terms and bad-translation regression samples. Covered by **250 JVM tests**, 250/250 host tests, 0 lint errors / 30 warnings, script tests and debug/release APK + AAB verification; v1.3.0 APK installed on Redmi Note 10 Pro (visual smoke blocked by PIN lock this round). See `CHANGELOG.md` and `docs/specs/orb-v1.3.0-quote-content-cleanup.md`.
>
> **Not yet verified here:** emulator CI run for v0.2; photo-picker custom background end-to-end; cross-app typing/dictation beyond Orb's practice field; password-field behavior on a physical keyboard session; skin-tone long-press picker on device; all 25 layouts on device (layout coverage, composition, dictionary presence and CJK candidates are covered by JVM tests); offline behavior after reboot; split-screen/rotation. Those remain owner checks in [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md). The v0.1.1 CI run 50782504093 remains historical evidence for the earlier release only.

## Real-device testing

[`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md) is the owner's step-by-step checklist updated for v0.2: fixed catalog downloads, touch typing/emoji/symbols/clipboard/cursor, all-language and CJK layouts, suggestions/autocorrect/swipe, mixed voice+typing, hold/tap bubble, theme/background/font/sound/height customization, performance and the earlier lifecycle/privacy/offline checks. Results can be recorded in the table at the bottom.

## License and attribution

Orb Voice is free software licensed under the **GNU General Public License, version 3 or later** (`GPL-3.0-or-later`). See [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE).

- **TinyASR** — speech recognition engine and its official model files: Copyright the TinyASR authors ([`dkaraush/tinyasr`](https://github.com/dkaraush/tinyasr)), pinned revision `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (C API version 9), **GPL-3.0-or-later**. Models were trained primarily on [YODAS v3](https://huggingface.co/datasets/espnet/yodas3) (ESPnet, CC BY 3.0); see the upstream README for dataset and contributor attribution. The Uzbek model was trained in collaboration with [kotib.ai](https://kotib.ai/).
- **Offline keyboard data** — Unicode emoji/CLDR (Unicode License v3), CC-CEDICT and JMdict (CC BY-SA 4.0), wordfreq (Apache-2.0 code; derived data retains upstream open licenses), wooorm/dictionaries (per-language Hunspell licenses), all-words-in-all-languages (compilation CC BY 4.0; lists retain source licenses), LibreOffice dictionaries (upstream open licenses). Full notices are in [`NOTICE`](NOTICE) and bundled in-app.
- **Quote decks** — core from *Sagius Philosopher Quotes* (`gmalmeida/philosopher-quotes`, CC BY 4.0, public-domain authors died ≤1955) and `m-ric/english_historical_quotes` (MIT); German/Spanish/Italian also from INNER ATLAS — Wikiquote quotation corpus (`Zaneoiji/inneratlas-wikiquote`, CC BY-SA 4.0, Wikiquote contributors); Persian also from `nassimjp/pashto-quotes-dataset` (MIT) and `MaralGPT/persian_quotes` (MIT); remaining language decks are filtered Google-Translate localizations of the curated core with localized authors. Full notices and attribution in [`NOTICE`](NOTICE).
- **Silero VAD** — voice activity detector model downloaded on demand: Copyright (c) 2020-present Silero Team ([`snakers4/silero-vad`](https://github.com/snakers4/silero-vad)), **MIT**. Full text: [`assets/licenses/SILERO-VAD-MIT.txt`](assets/licenses/SILERO-VAD-MIT.txt).
- **Outfit** — bundled app typeface: Copyright 2021 The Outfit Project Authors ([`Outfitio/Outfit-Fonts`](https://github.com/Outfitio/Outfit-Fonts)), **SIL Open Font License 1.1**. Full text: [`assets/licenses/OUTFIT-OFL-1.1.txt`](assets/licenses/OUTFIT-OFL-1.1.txt).
- **AndroidX / Jetpack Compose / Kotlin** — runtime libraries under the Apache License 2.0.
- **Release signing keys** — `keystore/orb-prerelease.jks` is a public, non-production signing key committed solely so local/dev/PR builds can update each other; store releases use the private production keystore (`keystore/orb-release.jks`, gitignored, cert SHA-256 in `scripts/release-cert.sha256`). See [`docs/store/README.md`](docs/store/README.md).
- Full license texts and notices are bundled in the APK (`res/raw/`) and shown in-app under **Settings → About Orb → Licenses & notices**. Repo copies live in [`assets/licenses/`](assets/licenses/).

## Documentation

- [`docs/specs/orb-v0.1.md`](docs/specs/orb-v0.1.md) — baseline v0.1.0 spec, contracts and acceptance checks, plus the v0.1.1 addendum
- [`docs/specs/orb-v0.2.md`](docs/specs/orb-v0.2.md) — approved v0.2 spec (catalog/download fix, performance, full touch keyboard, emoji, all-language typing/autocorrect/swipe, voice bubble, customization)
- [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md) — physical-device owner test checklist with v0.2 checks and recorded agent-run results
- [`docs/store/README.md`](docs/store/README.md) — store release runbook (Google Play, Myket, Bazaar), signing key and secrets
- [`CHANGELOG.md`](CHANGELOG.md) — release history
- [`NOTICE`](NOTICE) — copyright and third-party attributions
