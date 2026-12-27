# Orb — real-device test checklist (v1.4.0 Gboard key grid + Enter Search)

> **Status: v1.4.0 Gboard-matched key grid, symbol pages, numeric keypad and
> Enter-as-Search passed automated checks and were verified on the physical
> Redmi Note 10 Pro (Android 13, API 33, arm64-v8a, 1080×2400 @440 dpi).**
> Local verification on 2026-12-27: 259 JVM tests pass, 259/259 host tests
> pass, lint 0 errors / 37 warnings, production-signed APK/AAB verified with
> production certificate `16de3a4a…d9f7ca`; key-grid rows align within ≤1 px
> vertically and ≤2 px horizontally versus Gboard reference screenshots;
> Google search bar Enter shows Search magnifier and performs
> `IME_ACTION_SEARCH`; Persian layout rows are 11/11/10; symbol pages 0/1 and
> numeric page render/navigate/input correctly. Tag CI `v1.4.0` passed all three
> emulator jobs (API 30 4 KB armeabi-v7a, API 35 4 KB arm64, API 36 16 KB arm64)
> and published the production-signed GitHub Release assets. Remaining owner checks
> (cross-app typing beyond checked fields, photo background, rotation/
> split-screen, API 26–30 blur fallback, all 25 layouts on device, haptics
> feel) remain open.

Use this checklist on at least one ARM Android 8.0+ phone before treating the
pre-release as production-ready. Copy the results table into the release notes
or open an issue with failures.


## v1.4.0 — Gboard key grid, symbols & Enter Search checks (agent pass 2026-12-27)

- [x] English QWERTY main layout matches Gboard grid: 10/9/7+Shift/Backspace
      rows, row 2 centered with equal key width, Shift/Backspace 1.5 columns,
      bottom row `?123 1.5 / Emoji 1 / Globe 1 / Space 4 / . 1 / Enter 1.5`.
- [x] Persian primary layout matches Gboard: 11/11/10 rows including ژ and چ,
      1-column Backspace, bottom row aligns with Gboard period/Enter.
- [x] Key-grid borders/centers measured against Gboard screenshots within
      ≤1 px vertically and ≤2 px horizontally; bottom row pitched at same
      bottom-anchored screen coordinates.
- [x] Google search bar (`TYPE_TEXT_FLAG_MULTI_LINE` + `IME_ACTION_SEARCH`)
      shows the magnifier Enter key and sends `performEditorAction(SEARCH)`.
- [x] Symbol page 0 (`?123`), extra symbols page 1 (`=\<`/`?123`), and numeric
      keypad (`12/34`/`!?#`) render and navigate like Gboard; numeric `1+2`
      typed then cleared on device.
- [x] Orb voice/quote bar, themes, fonts and icons preserved.
- [x] Gboard temporary Persian language added for reference was removed; Orb
      restored as default IME with Persian active.

## v1.3.0 — quote content cleanup checks (new)

- [ ] **No religious figures/content:** Persian keyboard quote slideshow shows
      no quotes from Prophet Muhammad, imams/clerics, Buddha, Rumi, Gibran,
      Aquinas/Augustine, Mother Teresa, Dalai Lama, Lao Tzu, etc., and no
      devotional/preachy lines about God, prayer, scripture, heaven/hell, sin/
      salvation or religious institutions.
- [ ] **Clean Persian translations:** rotate through Persian quotes — every
      slide should be a complete, natural, understandable Persian sentence (the
      1,207 worst machine translations were removed; no nonsense calques like
      “به کشورهای خارجی بروید…” / “برق اندیشه‌ها در تیمارستان…” remain).
- [ ] **Other decks:** English/other language decks show no religious content
      and author names are free of banned religious figures (body authors remain
      secular/philosophical like Nietzsche, Emerson, Plato, Confucius, etc.).
- [ ] **Deck sanity:** all 72 keyboard languages still show their own deck; no
      blank slideshow, no Latin fragments in Persian, no poetry/self-help.
- [ ] **Catalog counts (automated):** 125,711 total; English 8,625; Persian
      3,560; Spanish 11,441; German 6,320; all decks >= 345 quotes.

## v1.2.0 — seamless loops & language pin checks (new)

- [ ] **No 24 s animation reset:** open Warm Sand keyboard (or Settings preview)
      and watch for >30 s: the camel walks right, turns at the edge, walks back
      left (head mirrored), never teleports or restarts mid-route.
- [ ] **Camel shape:** compact silhouette like the original (two humps, neck,
      head, four stepping legs, shadow) with no long stray strokes behind it.
- [ ] **Cows & shooting stars:** Meadow cows walk back and forth and flip
      direction at edges; Galaxy/Midnight shooting stars fade in/out smoothly
      and have a hidden gap between passes (no sudden reset). Butterflies, koi
      leaf, jungle bird, seeds, maple leaves, rain droplets, bubbles and cat
      wrap/fade smoothly without jumping.
- [ ] **Single-language download pins automatically:** Download a single-
      language pack (e.g. Greek/Persian) → no picker appears; after install it
      should be pinned (and appear in the globe fan / Settings language list,
      subject to the 5-pin limit).
- [ ] **Multi-language picker:** Download a multi-language pack (e.g. English,
      Spanish, Italian & Portuguese) → dialog **Add languages to your keyboard?**
      lists every language; already-pinned languages show Pinned; preselects all
      that fit the remaining slots (or only primary when slots are tight);
      selected languages are pinned after verification; Cancel aborts download.
- [ ] **Pin limit edge case:** with 5 languages already pinned, a single-
      language download shows the picker note explaining the limit and still
      allows downloading without pinning.
- [ ] **Installed-pack repair:** existing installs with a downloaded pack whose
      languages are not pinned get its primary language pinned once on launch
      (e.g. English + downloaded Persian). Existing pins are preserved up to 5.
- [ ] **Translations:** new picker title/body/button labels and updated detail
      hint render cleanly in all 7 locales (fa/ar RTL too).

## v1.1.1 — suggestions strip checks (new)

- [ ] **Default off:** Fresh install (or update from v1.1.0) opens
      Settings → Keyboard typing with **Word suggestions OFF** by default.
- [ ] **No mic-box shrink/jump:** With suggestions OFF, type words on the touch
      keyboard: no suggestion strip appears above the mic box and the mic box
      stays full height (92 dp); keys never shift.
- [ ] **Enable explicitly:** Turn **Word suggestions ON** in
      Settings → Keyboard typing; the description now reads "Show up to three
      suggestions in a strip above the microphone box."
- [ ] **Strip above, box unchanged:** Return to the keyboard and type a word
      (e.g. English `teh`): suggestions (`the / ten / tea`) appear in a glass
      strip **above** the mic box. The mic box stays 92 dp and the keys/mic box
      stay at the same screen position whether the strip is empty or populated
      (34 dp reserved while suggestions/autocorrect are enabled).
- [ ] **Composing/CJK still works:** Typing Persian/composing text still shows
      composing in that top strip without shrinking the mic box; CJK candidate
      strips also use the top strip.
- [ ] **Password fields:** Suggestions stay hidden in password fields.
- [ ] **Reset:** Reset keyboard appearance returns Word suggestions to OFF.

## v1.1.0 — visual polish checks (new)

- [ ] **Appearance palette:** Settings → Appearance shows color palette chips
      (Aurora selected by default, plus Ember, Forest, Ocean, Graphite when
      scrolled). Switching changes the whole app surface, buttons and icons.
- [ ] **Orb theme + preview:** Keyboard appearance → Orb shows a deep glass
      preview with a pearlescent orb, orbital ring and aurora ribbons; selecting
      another app palette retints the preview and default Orb keyboard.
- [ ] **Distinct scenes:** Open the keyboard (e.g., Practice field) on Warm
      Sand: the mic box shows the camel + sun, while the keyboard backdrop shows
      dunes/grass/ripples (no camel). Repeat for Orb (orb hero vs ambient
      aurora curtains), Porcelain (blossoms/waves vs lattice/willow), Rain
      (clouds/ripples vs window bokeh/droplets) and any other themes.
- [ ] **Living details:** Watch the Sand camel for several seconds — legs step
      one by one with knee/foot lift, head/neck bob and tail swish; Meadow cows
      step individually; other scenes keep moving.
- [ ] **Frosted glass + readability:** Keys are translucent with a glass sheen
      and rim; mic box has glass tint/sheen while the hero scene stays visible;
      helper, quote/author and suggestion text remain readable in dark and
      light app themes and busy scenes (test Warm Sand, Porcelain, Aquarium,
      City and High Contrast). On Android 8–11 expect scrim fallback instead of
      blur.
- [ ] **Palette accent pairing:** Switching palette from Aurora to Ember with
      the default accent selected updates the accent to Coral; a custom accent
      is preserved. Reset keyboard appearance returns to Orb + current palette's
      default accent.
- [ ] **RTL/copy:** Persian/Arabic UI shows translated palette labels and
      helper/quote copy without clipping in the mic box.
- [ ] **Update path:** Installing v1.1.0 over v1.0.0 keeps pinned languages and
      settings; old default coral accent migrates once to Mint. (On MIUI, if the
      default keyboard reverts to Gboard after adb update, re-select Orb Voice.)

## What you need

- An **ARM** Android phone (`arm64-v8a` or `armeabi-v7a`) running **Android 8.0
  (API 26) or newer** (the APK contains both `lib/arm64-v8a` and
  `lib/armeabi-v7a`, plus no other ABIs; x86 phones are not supported).
- About 14 MB of free space for the app, plus roughly 40 MB per installed model
  pack and 2.2 MB for the Silero VAD model.
- A working microphone and an internet connection for the initial download.
- The v0.2.0 release APK (local build `app/build/outputs/apk/release/app-release.apk`,
  7,095,334 bytes, SHA-256
  `ba5e884cdd7b3741b26d466cf9394aee0ab1247dc16454c41ffdbb0f07a14db0`) or the
  CI workflow artifact `app-release.apk` (package `io.github.codingparsa.orb`,
  version `0.2.0`, versionCode 3).

## 0. Verify the download

```bash
sha256sum app-release.apk
# ba5e884cdd7b3741b26d466cf9394aee0ab1247dc16454c41ffdbb0f07a14db0  app-release.apk
```

- [ ] The SHA-256 matches `ba5e884cdd7b3741b26d466cf9394aee0ab1247dc16454c41ffdbb0f07a14db0`
      (7,095,334 bytes). The file is signed with the committed pre-release key
      (not production-signed); if the older `.debug` package is installed, uninstall
      it because v0.2 uses `io.github.codingparsa.orb`.

## 1. Install and launch

- [ ] Allow installing unknown apps for the file manager / browser used to
      open the APK, then install it. (Android may warn that the APK is signed by
      an unknown developer; this pre-release is non-debuggable, R8-minified and
      installs as `io.github.codingparsa.orb`, labelled "Orb", version 0.2.0.)
- [ ] Launch **Orb**. The Home tab opens with the brand header, the
      "Private voice typing" hero, the "Powered by TinyASR" card and the
      "Set up Orb" checklist (0 of 4 ready on a fresh install).
- [ ] No crash on launch; the app icon shows the Orb mark.
- [ ] App info shows only these permissions requested by Orb: Microphone,
      Network (no accessibility, overlay, contacts, storage or location).

## 2. Download the first model and VAD

- [ ] On Home, the "Start with English" card offers
      `Start with English · 33.4 MB`.
- [ ] Tap it: the download starts. Progress updates from 0% to 100%; after
      100% the state shows "Verifying checksum and unpacking…" and then the
      language becomes active (`EN`) and the card disappears.
- [ ] **v0.2 regression check:** download the Persian pack (`Models → Persian`,
      35.8 MB) — the v0.1.1 build always failed at 100% for this pack. It must
      reach "Verifying checksum and unpacking…" and become **Installed** (not
      `Download is incomplete` / `Checksum mismatch`). Repeat for another of the
      corrected packs (`ar`, `zh`, `vi`, `tr-az`, …).
- [ ] The Silero VAD helper also downloads automatically with the first pack
      (Models tab shows "Silero voice activity detector · 1.9 MB —
      Ready for offline dictation.").
- [ ] During the download, lock the phone or switch apps for ~30 seconds and
      come back: the download continues or resumes, not stuck.
- [ ] Start another pack download (e.g. French & German), then tap **Cancel**
      mid-download. It returns to "Not installed" and no partial file is left
      on disk (`adb shell run-as io.github.codingparsa.orb.debug ls -R files/models`).
- [ ] Turn on airplane mode mid-download: the card shows a readable error
      with **Retry** (never a crash). Turn airplane mode off and tap Retry.
- [ ] (Optional, debug) Simulate a corrupt download by using a flaky proxy or
      editing the file in app storage; verification must fail and the partial
      file must be removed rather than installed.

## 3. Enable the keyboard and microphone

- [ ] Home checklist → **Microphone permission**: if denied, the step stays
      open. Tap **Grant** and allow the microphone. The step turns green
      ("Allowed. Audio is processed in memory and never saved.").
- [ ] Home checklist → **Enable Orb keyboard**: opens the system Input method
      screen. Enable **Orb Voice**. Back in Orb the step turns green.
- [ ] Home checklist → **Switch to Orb keyboard**: opens the system keyboard
      picker. Select **Orb Voice**. The step turns green, and 4 of 4 shows
      ready once a model is installed.
- [ ] Open the Practice field in Orb: the Orb keyboard appears with the compact
      voice bubble + language chip (`EN`) at the top, suggestion/clipboard strip,
      and full QWERTY rows below. Hint reads `Hold to speak · English`.

## 4. Basic dictation (do this in at least two different apps)

Test in the Orb Practice field **and** at least two of: Notes/Keep, Messages,
Gmail, a browser text field, a search box.

- [ ] Press and hold the voice bubble, speak: "Hello, this is Orb typing for
      me.", and release. While held the bubble glows with mic level, the hint
      shows `Listening…` / `Speak now · tap or release to finish`, and live text
      is composed into the focused field.
- [ ] Releasing finishes capture, finalizes the text in place of the partial
      composing text, ends composing and briefly shows `Inserted`.
- [ ] Tap the bubble once (short tap) → hands-free recording starts and keeps
      running after release; tap again → stops and finalizes.
- [ ] Punctuation and capitalization from the engine are kept.
- [ ] **Mixed voice + typing:** start recording, pause, type a word/URL/emoji
      with the touch keys, then continue speaking. The current voice segment is
      committed, the key text is inserted at the cursor, and recording
      automatically restarts; stopping commits the remaining speech.
- [ ] During recording press Backspace: the last character is removed and
      recording continues.
- [ ] Insert at different cursor positions in existing text:
      - at the start, before a letter → no leading space;
      - after a word without trailing space → one leading space is added;
      - after an existing trailing space → no double space;
      - after `(` or an opening quote → no leading space;
      - in the middle of text before another word/punctuation → a trailing
        space is added only when needed;
      - empty field → no leading/trailing spaces.
- [ ] Non-Latin/punctuation check (optional, e.g. with a Chinese or Japanese
      pack): `join` words are attached without inserted spaces.
- [ ] Speak nothing / stay silent for the whole capture and stop: no crash,
      no leftover composing text.

## 4b. Touch keyboard, emoji, mixed typing and customization (v0.2)

- [ ] Type words with the keys (e.g. `teh` + space): suggestions appear above the
      keys and autocorrect turns it into `the ` (toggle autocorrect off in
      Settings → Keyboard typing and repeat: it must leave `teh `).
- [ ] Shift: first letter auto-capitalizes at the start of a field; single tap
      Shift capitalizes one letter; double-tap Shift locks Caps Lock (highlighted);
      tap again clears.
- [ ] Backspace: tap deletes one character/grapheme (emoji deletes as one);
      hold repeats; deletes keyboard composing text first.
- [ ] `?123`: switches to digits/symbols (including `؟ ، ؛`), `ABC` returns;
      Enter shows/executes the field's action (Send/Search/Go/Done/Next) or
      inserts a newline in multiline fields.
- [ ] Globe key cycles installed/pinned languages; the layout matches the active
      voice language after switching (test EN ⇄ FA, plus one more script, e.g.
      Russian, Arabic, Hindi, Chinese pinyin, Japanese romaji, Korean Hangul).
- [ ] Emoji key: category tabs work, tap inserts an emoji into the field,
      Backspace deletes it, search icon switches to a search-with-keys mode;
      search `smile` and Persian `خنده` both show 😀; selecting an emoji adds it
      to Recent; long-press a base emoji (e.g. 👍) shows skin tones and inserts
      the chosen tone. In a password field, suggestions and emoji recents are
      disabled.
- [ ] **Swipe typing:** slide across the letters of a word (e.g. `we`/`world` on
      the Latin layout, `صف` on Persian); the decoded word is inserted with a
      trailing space; disable Swipe typing in Settings and repeat: no swipe word
      is inserted.
- [ ] Clipboard strip: Copy / Cut / Paste / Select all work on selected text;
      cursor ◀ ▶ moves the caret left/right by one character.
- [ ] Long-press a key with alternate characters (e.g. `a`/`e` or Persian `ا`);
      popup shows alternates and tapping one inserts it; no character from the key
      underneath is duplicated.
- [ ] Key click sound and haptics toggles in Settings produce feedback on key
      presses (respecting system silent/touch-feedback settings).
- [ ] **Settings → Keyboard appearance:** switch between Orb / Ink / Porcelain /
      Midnight Blue / Warm Sand / High Contrast and confirm the keyboard updates;
      change accent color; switch Background to Gradient and try presets; switch
      to Photo and pick an image with Photo Picker (no storage permission prompt),
      confirm it appears (or falls back cleanly if the URI is revoked); change
      Key font (Outfit/System/Monospace) and Keyboard height (Compact/Standard/
      Tall); use Reset keyboard appearance.
- [ ] **Settings → Keyboard typing:** toggle suggestions/autocorrect/swipe/
      double-space period; choose a manual Typing language and confirm the globe
      key still switches; set back to "Follow voice language".
- [ ] Keyboard starts up with no model installed: typing, emoji and symbols still
      work; only the voice bubble is disabled with a compact "No voice model yet"
      banner and Open Models action (never blocks the keys).
- [ ] Rotate/split-screen while the keyboard is open and while the language fan
      is expanded: keys and fan remain usable; no crash.
- [ ] Performance: scroll Home, Models and Settings in the release build with
      smooth flings; no visible stutter. Optional measurement:
      `adb shell dumpsys gfxinfo io.github.codingparsa.orb`.

## 5. Auto-stop, haptics and theme

- [ ] Settings → Recording → choose **30 s**. Record continuously past 30
      seconds: capture auto-stops and finalizes normally (`Inserted`). Repeat
      with **120 s** (or inspect 60 s default).
- [ ] Settings → Recording → toggle **Haptic feedback** off, then on. With a
      keyboard open, starting/stopping dictation and switching language should
      buzz only while enabled (keyboard haptics also depend on the system
      "Touch feedback" setting and device motor).
- [ ] Settings → Appearance → try **Light**, **Dark** and **System**. The app
      and the Orb keyboard swap palette on the next keyboard open, including
      the status/navigation bar icons.
- [ ] With the keyboard open in any app, press **Back**: if the language fan
      is open it collapses; otherwise Android hides the keyboard.

## 6. Language fan

You need at least two installed packs that provide at least 3–5 languages
(for example `en-ru-uk` gives English, Russian, Ukrainian, and `fr-de` or
`es-it-pt` adds more).

- [ ] Pin languages in Settings → Language fan or a pack's detail sheet in
      Models. Pin up to five; the 6th pin is refused with the max-5 message.
- [ ] Tap the language chip above the orb: pinned language circles plus the
      dark settings circle fan out on an arc above the orb. The active language
      has a highlighted ring; circles stay inside the screen width.
- [ ] Tap a non-active language circle: it becomes active, the arc collapses,
      and the chip shows the new short code. The hint updates
      (`Hold to speak · <Language>`).
- [ ] Tap the **settings** circle (gear): the Orb app opens on the **Settings** tab.
- [ ] With the arc open, tap the chip again, a scrim area, or the orb: the arc
      collapses and no recording starts.
- [ ] While recording, the language circles are not shown and the chip cannot
      open the arc.
- [ ] Unpin a language in Settings: it disappears from the fan. Pin/unpin at 5
      (full) and 0 (empty) pinned states.
- [ ] Orient the phone to landscape (if you use landscape apps) or use a
      narrow/split-screen window: the 5 language circles + settings circle
      still fit on the arc without clipping.

## 7. Field and keyboard lifecycle while recording

- [ ] Start recording in a text field, then tap another text field with the
      finger: recording finalizes/cancels as designed; text is not pasted into
      the wrong field. No crash.
- [ ] Start recording, then close/hide the keyboard (Back) before stopping:
      Orb stops and finalizes. If the original field is still the active input
      connection, the text lands there; otherwise the window hides and the
      final text is copied to the clipboard (paste it somewhere to verify).
- [ ] Start recording, press Home/Recents to leave the app, then return:
      final text is copied to the clipboard when the original field is gone
      (no wrong-field insertion).
- [ ] Start recording and move the cursor inside the field (where the app
      allows it): the transcript is committed safely to the original span or
      composing is cancelled; the field is never corrupted.
- [ ] Start recording, then turn the screen off / lock the phone. Unlock and
      return: the keyboard recovers to idle with no crash or stuck composing
      text.
- [ ] Trigger an incoming call, alarm or notification while recording: after
      the interruption the orb is usable again.

## 8. Error and edge states

- [ ] Revoke Microphone permission in system App info, reopen the keyboard
      and tap the orb: an inline card "Microphone permission needed" with
      **Grant microphone** appears; tapping it opens Orb and requests the
      permission. No crash.
- [ ] Remove all models (Settings → On-device models → Remove all, or remove
      the only pack in Models). Open the keyboard: a "No voice model yet" card
      with **Open Models** appears and the orb is disabled; tapping the button
      opens the Models tab.
- [ ] In Models, search `uk`, `french`, `zh`, `english`: results filter by pack
      name, language name and code. Clear search returns all 38 packs.
- [ ] Open a pack's detail sheet: languages are listed; installed languages
      can be pinned/unpinned; state and size are correct.
- [ ] Install a second pack: only one pack stays resident in the engine
      (previous pack is released when the language changes; no crash or
      out-of-memory on a 4 GB device).
- [ ] Remove a pack whose languages are pinned: its pins disappear and the
      active language falls back to another pinned language, or to NoModel if
      none remain.
- [ ] Corrupt an installed model file (rooted/debug build only, e.g.
      `adb shell run-as io.github.codingparsa.orb.debug truncate -s 100 files/models/en-ru-uk.tzf`):
      opening the keyboard surfaces an inline error card with **Open Models**
      / **Retry** instead of crashing.

## 9. Offline and privacy checks

- [ ] With at least one model and VAD installed, enable **airplane mode** and
      restart the phone. Dictation still works fully offline in several apps.
- [ ] Check battery/network usage (system Settings → Apps → Orb): there are
      no accounts, ads or analytics; network use occurs only during model
      downloads.
- [ ] Verify audio is not written to shared storage: no recordings appear in
      Files/audio folders or MediaStore.
- [ ] Settings → About Orb → **Licenses & notices** opens a dialog with the
      notices, full GPL-3.0 text and Outfit OFL-1.1 text; **Source code** and
      **TinyASR engine** links open the browser.

## 10. Persistence and reboot

- [ ] Reboot the phone. Pinned languages, active language, auto-stop choice,
      theme and haptics toggle are preserved; Orb Voice can be re-selected as
      keyboard; installed models are still listed as Installed.
- [ ] After a reboot, the keyboard appears when focusing an editable field
      with Orb Voice selected (default keyboard behavior on Android 10+).
- [ ] Rotate the phone while the keyboard is idle and while the language fan
      is open: no crash; arc stays usable.

## 11. Device matrix (optional, if more than one device is available)

Test at least one **Android 8–10** device if possible, because API 26–29 have
different IME and storage behaviors (DownloadManager, navigation bar contrast,
window insets).

## Agent-run physical checks (2026-12-21, Redmi Note 10 Pro, Android 13)

| Check | Result |
| --- | --- |
| Release APK install (`io.github.codingparsa.orb`, 0.2.0, code 3) | Passed over USB after enabling MIUI Install via USB / Remember my choice |
| Persian `fa` pack (35.8 MB) download + verify | Passed — status became Installed (v0.1.1 failed at 100%) |
| Touch typing + suggestions (`Helli`/`hello`), shift auto-cap, symbols key open | Passed |
| Emoji panel, category tabs, search mode layout | Passed |
| Language fan open/collapse around voice bubble; Persian (RTL) layout | Passed |
| Hold/tap bubble recording + live transcript + final insert from release APK | Passed (JNI loaded, AudioRecord started, text inserted) |
| Typing while dictating: key inserted during recording, dictation auto-resumed | Passed |
| Swipe typing on Persian layout | Passed (decoded `صف `) |
| Theme customization: Midnight Blue applied live to keyboard | Passed |
| Home header status-bar overlap | Fixed and visually verified |
| Release scroll performance (`dumpsys gfxinfo`) | Home 2.67% janky/90th 22 ms; Models 2.05%/13 ms; Settings 3.52%/17 ms |
| Photo Picker background image end-to-end | Not yet exercised on device (implemented, pending) |

## v1.0.0 final hardening checks

- [x] No-backup/data-extraction XML rules configured and referenced in manifest.
- [x] Accent color applies to all 30 themes; palette contrast tests pass.
- [x] Zero-size scene guards; deprecation/lint cleanup (0 lint errors / 31 warnings).
- [x] 235 JVM + host tests, script tests, `verify-apk.sh`, AAB signed check pass.
- [x] Release APK v1.0.0 installed via adb (versionCode 17); visual smoke blocked by PIN lock screen.
- [ ] Google Play upload (requires Play Console credentials/private upload key; AAB + `docs/PLAY_RELEASE.md` prepared).

## v0.3.3 animated theme checks (automated pass; physical visual smoke blocked by PIN lock)

- [x] 30 unique animated themes including default Orb Signature; legacy keys preserved.
- [x] Each theme has palette + mic-box scene + full keyboard backdrop + locally synthesized `theme_<key>.wav` sound (30 WAVs bundled).
- [x] Settings live preview + swatch chips; new theme labels localized in 7 app locales; key sound subtitle updated.
- [x] 234 JVM + host tests, lint, script tests, verify-apk pass.
- [ ] Physical visual smoke of animated scenes on v0.3.3 (installed via adb; phone on PIN lock screen).

## v0.3.2 quote content pass checks (automated pass; physical visual smoke blocked by PIN lock)

- [x] All 72 canonical keyboard languages resolve to a non-empty quote deck (140,683 quotes total).
- [x] Persian deck 5,403 quotes; no Latin fragments, literal escapes, Hafez/Saadi/Rumi/Khayyam/Ferdowsi/Attar/Nizami/Saib rows or self-help clichés.
- [x] English 10,051 / Spanish 12,391 / German 7,102 / Portuguese 5,611 / French 5,236 / Italian 5,061 and 13 major decks ~4.6–5k; 52 additional languages 374–500 each.
- [x] Sources and attribution updated in NOTICE / assets/licenses/NOTICE.txt / res/raw/notices.txt.
- [x] 232 JVM + host tests, lint, script tests, verify-apk (72 quote decks) pass.
- [ ] Physical visual smoke test on v0.3.2 (installed via adb; phone was on PIN lock screen).

## v0.3.1 whole-bar mic/status/BiDi checks (agent pass completed 2026-12-22, Redmi Note 10 Pro, Android 13)

- [x] Mic bubble removed; full rounded voice/quote bar is the mic button; text centered inside with more room.
- [x] Persian recording state shows localized `دارم گوش می‌دم…` / `حالا حرف بزن · برای پایان بزن یا رها کن` with accent recording border.
- [x] Quote author renders inline after the quote in accent color (no dash/extra line); Persian punctuation sits on the left of the centered RTL sentence; Persian deck hybrid Latin corruption fixed.
- [x] Backspace hold/drag shows the boost bar filling at the bottom of the Backspace key.
- [x] Settings → Keyboard typing shows **Autocorrect** toggle OFF by default and **Fan side** label.
- [ ] Optional owner checks: enable Autocorrect and verify `Maybe:` hint; tap support slide after 50 quotes; verify English recording status.

## v0.3.0 centered/symbols checks (agent pass completed 2026-12-22, Redmi Note 10 Pro, Android 13)

- [x] Helper and quote copy centered in keyboard language; author accent color only, no `—` dash.
- [x] Language chip removed beside the mic; long-press globe opens FA/EN/settings fan (short tap still cycles).
- [x] Recorded quote transition (lightning) spans entire voice bar behind the mic.
- [x] FA symbols show `؟ ، ؛ ٪ «»` and `۱۲۳۴۵۶۷۸۹۰`; tapping `؟` then space inserted space and returned to letters.
- [x] EN symbols show ASCII punctuation and no `؟،؛٪«»`; space returned to letters.
- [x] Settings → Keyboard typing shows **Persian digits** toggle ON by default.
- [x] Quote rotation still ~15–22 s; helper only within first 2 days (window unit-tested).
- [ ] Optional owner check: toggle Persian digits OFF and confirm English digits; wait 50 quotes for support slide in FA/EN (unit-tested).

## v0.2.9 localized-helper checks (agent pass completed 2026-12-22, Redmi Note 10 Pro, Android 13)

- [x] English keyboard helper is in English (`Hold to speak · English` / `Tap for hands-free · release to stop`).
- [x] Switching to Persian with app UI in English shows natural Persian helper copy (`نگه دار تا حرف بزنی · فارسی` / `یه بار بزن شروع می‌شه، باز بزن تموم می‌شه`), then slides into Persian quotes.
- [x] No empty 34 dp gap: idle voice/quote bar expands to 92 dp and touches keys with larger 4-line quotes; typing shows suggestions strip while total height stays stable (1 px rounding difference).
- [x] Quote dwell time raised to adaptive 15–22 s (rotations observed slower; unit-tested scaling/cap).
- [ ] After 48 hours from first use helper no longer appears and quotes start immediately (unit-tested boundaries; not physically waited).

## v0.2.8 quote/toolbar checks (agent pass completed 2026-12-22, Redmi Note 10 Pro, Android 13)

- [x] Cursor left/right, clipboard icon and in-keyboard clipboard strip are gone; quote text uses full voice-bar width.
- [x] Persian deck shows heavy prose/translations (Nietzsche/Schopenhauer/etc.) with no Hafez/Saadi/Rumi poetry and fits 2–3 lines.
- [x] English deck shows verified philosopher quotes (Porphyry/Einstein etc.) from the 4,222-quote dataset and rotates without overlap.
- [ ] Optional owner spot-check: more quote rotations in EN/FA and Support flow after 50 quotes.

## v0.2.6/0.2.7 quote/support checks (agent pass completed 2026-12-22 on Redmi Note 10 Pro, Android 13)

- [x] In English keyboard, after the helper tip, quotes with author names appear and rotate (~8 s) with a procedural transition observed (bubbles); text fits beside tools/mic without overlap.
- [x] In Persian keyboard, quotes are original Persian poetry (Hafez) with RTL alignment.
- [x] `Quotes & support` toggle present in Settings → Keyboard typing.
- [ ] After 50 quotes, the support message appears and tapping it opens **Support Orb** (rule persisted counter unit-tested; not waited 50 slides physically).
- [x] Support card in Settings → Support Orb opens the page; TRON copy button changes to `Copied`; BNB/Ethereum/Bitcoin cards and addresses render correctly.
- [x] Support page top inset fixed (`statusBarsPadding`) so Back/title clear status bar.

## v0.2.5 chrome/symbols checks (agent pass completed 2026-12-22, Redmi Note 10 Pro, Android 13)

- [x] Language chip is a mic-sized circle beside the mic (left by default, right in Left-hand mode); fan opens on the thumb side, no dark scrim, mirrored in Left-hand mode.
- [x] Idle helper text appears briefly and fades out completely; status/transcript/no-model text remain.
- [x] Cursor/clipboard tools live in the voice bar opposite the mic; clipboard menu opens full-width in the suggestion strip.
- [x] Enter in practice field inserts newline and keyboard stays open; Telegram EditorInfo (`0x24001` multiline + `DONE`) now resolves to newline by policy/tests.
- [x] Symbols `?123` page 1 and `#+=` page 2 render and toggle; digits, all standard ASCII punctuation, common extras and Persian punctuation covered by unit test.
- [ ] Owner spot-check: fan feel with 5 pinned languages + left-hand mode, and an actual Telegram message newline.

## v0.2.4 typing-fluency checks (agent pass completed 2026-12-22, Redmi Note 10 Pro, Android 13)

- [x] No automatic word replacement: `teh ` stays `teh ` (Settings no longer has an Autocorrect toggle) and shows `Maybe: the`.
- [x] Swipe typing is off by default; toggle exists only as explicit opt-in.
- [x] Gap/edge touch: tapping between `q` and `w` inserts the nearest key (`q`) instead of dropping.
- [x] Fast typing: 40 rapid taps in 1.47 s inserted all 40 characters; practice-field typing feels responsive with stable key grid.
- [x] Backspace drag acceleration still works (hold + drag left cleared 41 characters).
- [x] Voice dictation in Google Messages inserted `Hello world, this is a voice typing test.` with no `Copied` fallback.
- [ ] Owner spot-check: replicate the previous wrong-word-completion spots in Persian and English, and dictate into your usual chat apps to confirm no Copied case remains.

## v0.2.3 personal-learning checks (agent pass completed 2026-12-21, Redmi Note 10 Pro, Android 13)

- [x] Upgrade from v0.2.2 preserves personal words: legacy `user_words_en` migrated; prefix `zxq` still suggests `zxqv`.
- [x] Ignoring the same hint twice stops nagging: `wrold ` showed `Maybe: world`; ignore → backspace → retype shows hint again; ignore second time suppresses and learns `wrold`; retyping `wrold ` gives no hint.
- [x] Persistence: after hiding the keyboard (flush), force-stop and relaunch, prefix `wro` shows `wrold` first and `wrold ` gives no hint.
- [x] Learning does not run in password fields (JVM-tested); voice transcripts feed unigrams/bigrams (JVM-tested).
- [ ] Owner spot-check: type a few personal/colloquial words in your own language and confirm suggestions feel helpful and typing stays smooth.

## v0.2.2 UX checks (physical pass completed 2026-12-21, Redmi Note 10 Pro, Android 13)

- [x] Finish dictation: no `Inserted` pill appears and the voice bubble stays put (no jump). Verified: bubble bounds identical before/recording/after; real mic dictation inserted text with no banner.
- [x] Pin only EN + FA (and install `en-ru-uk` + `fa`): globe key cycles only EN/FA, never RU/UK. Verified: only FA/EN in cycle and quick bubbles; RU/UK visible only in Settings as unpinned.
- [x] Default **Voice language: Follow keyboard**: switching the globe language switches both typing layout and dictation language. Verified EN↔FA both ways.
- [x] Enable **Settings → Keyboard typing → Voice language → Separate bubbles**: small colored language bubbles appear next to the voice button (up to 5); tapping one changes dictation language without changing typing layout; tapping the globe changes typing layout without changing dictation language. Verified FA/EN quick bubbles and independent typing/voice changes.
- [x] Type fast with two thumbs / overlapping taps: no dropped characters. Verified 20 rapid taps in 690 ms → 20 chars; `TouchRolloverDeviceTest` two-finger overlap passed on device.
- [x] Hold Backspace and slide left: deletions start after ~0.4 s and get visibly faster as the finger moves left; sliding right keeps normal speed. Verified 80→67 stationary vs 80→45 drag-left in 1.5 s.
- [x] Default autocorrect off: type `teh` + space → text stays `teh `, an underlined `Maybe: the` chip appears; ignore it and keep typing (text unchanged); repeat and tap the chip → text becomes `the `. Verified on device; cursor-moved safety covered by JVM test.
- [x] Typed-word learning verified physically (`zxqv` learned after space and suggested after typing `zxq`). Voice-transcript learning (same bounded private store) and password-field exclusion are covered by JVM tests; a separate physical password-field session remains an owner check.
- [ ] Confirm the phone's keyboard still behaves in Password fields (no learning/suggestions/recents) — covered by JVM tests; physical cross-app password-field check remains an owner check.

## Agent-run physical checks (v0.2.1, 2026-12-21, Redmi Note 10 Pro, Android 13)

| Check | Result |
| --- | --- |
| Persian typing in practice field after opening keyboard | Passed — taps produced `سیب` (previously wrote nothing) |
| Installed Persian pack auto-recognised as active voice model | Passed — 4/4 setup ready, hint `نگه دار و حرف بزن · فارسی`, no No-model banner |
| App language switch to فارسی (RTL) | Passed — Home/Models/Settings/keyboard hints live-translated; keys stay LTR; space bar shows `فارسی` |
| Voice bubble default side right (and Left option in Keyboard appearance) | Passed — bubble rendered at right edge; `Voice bubble side` setting added |
| Hold/tap voice recording from release APK | Passed — Persian live label `دارم گوش می‌دم…`, stop square, no crash |
| APK install/update from v0.2.0 to v0.2.1 over USB | Passed (`Success`) |

## Results

| Field | Value |
| --- | --- |
| Tester | |
| Date | |
| Device / model | |
| Android version / build | |
| APK SHA-256 verified | yes / no (v1.0.0: 294a84ef…) |
| Sections 1–10 passed | |
| Failures / notes | |

For any failure, please open a GitHub issue on
[`coding-parsa/orb-voice`](https://github.com/coding-parsa/orb-voice/issues) with
the device model, Android version, exact steps, what happened vs. expected, and
`adb logcat` output if possible.
