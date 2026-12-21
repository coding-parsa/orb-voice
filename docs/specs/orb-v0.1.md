# Orb v0.1.0 — Offline Voice Keyboard

## Summary
Orb is a small, open-source Android voice keyboard (IME) powered by TinyASR. The
user downloads a ~30–38 MB language model inside the app, enables Orb as their
keyboard, taps one round microphone orb, speaks, and taps again — the transcript
is typed into the focused field. Tapping the language chip fans out the user's
frequent-language circles plus a settings circle.

- Product name: **Orb** (`Orb Voice`)
- Repository: `coding-parsa/orb-voice` (public)
- Android package / application ID: `io.github.codingparsa.orb`
- License: **GPL-3.0-or-later** (required by TinyASR and its model files)
- Engine: [`dkaraush/tinyasr`](https://github.com/dkaraush/tinyasr), pinned at
  commit `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (C API version 9)

## Goal
After installing the APK, the user can:
1. Download any official TinyASR language pack from inside Orb, with progress,
   retry, cancel and integrity verification.
2. Enable Orb as an Android input method and grant microphone permission.
3. Open any text field, see the Orb keyboard with its round mic orb, tap once,
   speak, see live text, and tap again to commit the final transcript.
4. Tap the language chip to reveal the pinned language circles (up to 5) and a
   settings circle; pick a language or jump to Orb's settings.
5. See every step succeed with no account, no analytics and no audio leaving
   the device.

## Non-goals (v0.1.0)
- No floating overlay above Google/Samsung/other keyboards, no accessibility
  service, no "display over other apps" permission.
- No automatic spoken-language detection (`tinylid`) and no paragraph model
  (`tinypar`). The user chooses the active language.
- No audio-file transcription, cloud sync, accounts, telemetry or iOS app.
- No bundled ASR models in the APK.
- No Play Store publishing and no production release signing; v0.1.0 is a
  debug-signed pre-release for testers.
- No languages other than English for the app UI itself.

## Constraints and owner decisions (accepted)
- Architecture: **voice keyboard (IME)**, not floating overlay.
- Bubble gestures: **tap mic = start/stop recording**; tap language chip =
  fan out language circles + settings circle.
- Models: **no bundled models**; all 38 official model packs browsable/downloadable in-app (37 current + legacy `en-fa`);
  Silero VAD (~1.9 MB) downloads automatically with the first pack.
- Delivery: build and test locally, publish public GitHub repo and a `v0.1.0`
  pre-release APK with a real-device test checklist.
- No physical Android device is attached to the build machine; real-device
  microphone and IME testing is an owner check, not an automated claim.

## User-visible behavior

### Main app (Kotlin + Jetpack Compose, Material 3)
Three tabs: **Home**, **Models**, **Settings**. A bespoke "Orb" theme uses warm
coral/magenta accents, deep ink surfaces in dark mode and warm porcelain in
light mode, with the bundled Outfit typeface (OFL) if fetched.

**Home**
- Brand header and a short privacy line.
- Setup checklist with live status:
  1. Microphone permission (`RECORD_AUDIO`).
  2. Enable Orb keyboard (opens system input-method settings).
  3. Switch to Orb keyboard (opens system keyboard picker).
  4. Get a voice model (opens Models tab).
- If no frequent language exists: a prominent "Start with English" card that
  downloads the `en-ru-uk` pack (and VAD) and pins English; "Choose another
  language" opens Models.
- A practice text field and active-language indicator so the user can see the
  keyboard in action after switching.

**Models**
- Search across all 38 official model files (37 packs listed in the current upstream web demo plus the legacy `en-fa` pack) by pack name or language name/code.
- Each card shows pack name, languages, compressed download size and state:
  Not installed / Downloading with progress / Verifying / Installed / Failed
  with reason and Retry. Installed packs can be removed.
- Tapping a pack opens a detail sheet listing its languages; installed
  languages can be pinned/unpinned (max 5). Removing a pack removes its pinned
  languages and falls back to another pinned language or NoModel.
- Storage used and helper status (VAD) shown.

**Settings**
- Frequent languages (ordered list, pin/unpin up to 5, choose active).
- Recording auto-stop limit: 30 s / 60 s (default) / 120 s.
- Haptic feedback toggle (default on).
- Theme: System / Light / Dark.
- Data: installed models size, remove all models, privacy statement, licenses
  (GPL-3.0-or-later, TinyASR attribution, Silero VAD MIT, Outfit OFL).
- About: version and source link.

### Orb keyboard (IME)
One `InputMethodService` renders a Compose view; no separate key rows.

- **Idle**: large gradient mic orb centered; a small language chip (short code,
  e.g. `EN`) sits at its top-right; hint text below ("Tap to speak").
- **Tap language chip**: up to 5 pinned language circles plus a final settings
  circle fan out on an arc above the orb. Active language has a selected ring.
  Tapping a language selects it as active and collapses the arc. Tapping the
  gear opens the app on the Settings tab. Tapping elsewhere or the chip again
  collapses the arc.
- **Tap orb (idle)**: requests/checks permission, loads the active pack (if
  needed, one pack resident at a time) and starts recording. Orb glows and
  pulses with mic level; hint changes to "Listening… Tap to finish". Language
  satellites are unavailable while recording.
- **While recording**: live text is shown in a transcript pill above the orb and
  simultaneously composed into the focused field at the original cursor; final
  chunks are committed, the open tail replaces the previous partial. Leading
  separator (space) is added only when needed by surrounding text.
- **Tap orb (recording)**: stops capture, runs TinyASR finish, replaces partial
  text with the final transcript, ends composing, and returns to idle. A
  short "Inserted" confirmation shows.
- **Auto-stop**: capture stops automatically at the configured limit and
  finalizes normally.
- **No model / no pinned language**: orb area shows a compact card "No voice
  model yet" with a button that opens the app on Models. Orb is disabled.
- **No microphone permission**: orb tap shows a card explaining why with a
  "Grant microphone" button that opens Orb and requests permission.
- **Error**: readable inline card with Retry (download/engine/mic errors never
  crash and never leave broken composing text).
- **Field closes / keyboard hides while recording**: stop and finalize against
  the captured input connection if it is still the current one; otherwise copy
  the final transcript to the clipboard and show "Copied". A result is never
  inserted into a different field.
- **User moves cursor outside the dictation span while recording**: finalize
  and commit to the original span safely (or cancel composing if unsafe).

## Architecture and contracts

### Tech stack
- Kotlin, Jetpack Compose (Material 3), single `:app` Gradle module.
- `minSdk 26`, `compileSdk/targetSdk 36`, JDK 17, Android Gradle Plugin 8.x.
- Native `arm64-v8a` JNI library. Host x86_64 build of the same bridge for
  automated real-engine tests.
- No third-party runtime libraries beyond AndroidX/Compose. JSON via `org.json`.
- Persistence: `SharedPreferences` for settings/download IDs + files in
  `filesDir/models/` and `filesDir/vad/`.

### Native/JNI contract
- Build `tinyasr` from the pinned upstream commit with
  `cargo build --release --features c-api --target aarch64-linux-android`
  (and host target for tests), link with `tinyasr_jni.c` via CMake into
  `libtinyasr_jni.so`.
- JNI methods:
  - `String nativeVersion()`
  - `long nativeLoad(String asrPath, String vadPath)` — reads files in C,
    pins calling thread to big cores, calls `tinyasr_load`, then
    `tinyasr_set_threads`; returns handle or 0 with error via `nativeLastError`.
  - `void nativeFree(long models)`
  - `String[] nativeLangs(long models)`
  - `long nativeSessionNew(long models, String langs, int beam)`
  - `byte[] nativeSessionPush(long session, float[] pcm)`
  - `byte[] nativeSessionFinish(long session)`
  - `void nativeSessionFree(long session)`
  - `byte[] nativeLastError()` (UTF-8)
- All JSON crosses JNI as UTF-8 `byte[]` (not modified UTF-8) so every script
  and non-BMP character survives.
- C handles null/0 and double-free safely; missing or corrupt files return an
  error reason without crashing. Uncompressed model size cap 256 MB.
- All calls for one models object and its sessions run on one dedicated engine
  thread; bounded audio queue; one resident pack at a time; previous pack is
  freed before loading the next.

### Audio path
- `AudioRecord` at 16 kHz mono PCM16, source `VOICE_RECOGNITION` with fallback
  to `MIC`, 100 ms reads converted to float [-1, 1] (clamped), fed to the
  session. RMS level drives the orb pulse.
- Start failure, read error, revoked permission, zero-length capture and
  finish with no speech are handled as errors/empty result without crash.

### Transcript contract
- `TranscriptAssembler` consumes TinyASR event arrays (`commit`, `partial`
  with `open`/`tail`, `replace`, `language`, `eou`) and produces `committed`,
  `partial`, `displayText` and `finalText`.
- `join: true` suppresses the preceding space (Khmer/Chinese/etc.);
  whitespace-only/empty words are skipped; malformed JSON or unknown event
  types do not crash (malformed JSON surfaces an error result).
- Separator rule for inserting into existing text: add a leading space iff the
  character before the cursor exists and is not whitespace or an opening
  bracket/quote; at finish add a trailing space iff the character after the
  original cursor exists and is not whitespace or closing/trailing punctuation.

### Model catalog and download pipeline
- `app/src/main/assets/catalog.json` is generated from upstream pinned
  revision metadata:
  - `engineCommit`, `catalogVersion`, `packs[]` (38 entries), `helpers.vad`.
  - Pack: `id`, `file` (`*.tzf.gz`), `name`, `summary`, `gzBytes`,
    `gzSha256`, `url` (HTTPS raw GitHub at pinned commit), `languages[]`
    (`code`, `name`, `short`).
  - Helper VAD: `id: "vad"`, `file: "silero_vad.onnx.gz"`, `gzBytes`,
    `gzSha256`, `url`, `outputName: "silero_vad.onnx"`.
- Download via Android `DownloadManager` to app-specific external files dir;
  IDs persisted and reconciled on launch/resume so process death is safe.
- Verification: exact gz size and SHA-256 must match catalog; gunzip with
  uncompressed cap and TZF magic check; write to temp then atomic rename into
  `filesDir/models/<id>.tzf` (or `filesDir/vad/silero_vad.onnx`). Corrupt or
  mismatched downloads are deleted and reported as failed.
- Cancel removes DownloadManager entry and temp files. Retry starts cleanly.
- Internet permission is used only for catalog model URLs.

### Engine state and failure behavior
- `EngineController` serializes load/start/push/finish/free and exposes
  observable states (Idle, Loading, Recording, Finishing, Error).
- If loading fails, the engine returns a clear reason; a pack whose installed
  file fails to load is marked damaged so the UI offers reinstall.
- Keyboard retains a captured `InputConnection` and a session token per
  dictation. Results from an old token are never written to a newer field.
- If committing to the field fails or the connection is gone, copy the final
  text to the clipboard and display "Copied".
- Mic start errors clear any composing text placed for the session.

## Edge cases that require tests
- Partial → commit → new partial ordering; multiple sentences; replace event;
  `join: true`; empty/whitespace words; non-BMP text; malformed JSON; missing
  arrays/fields; empty event array.
- Separator rules at start/middle/end, after whitespace, before punctuation,
  around brackets/quotes, empty transcript, emoji/non-BMP neighbors.
- Catalog schema: 38 unique packs, HTTPS pinned URLs, valid 64-hex SHA-256,
  sizes > 0, unique language refs, all packs cover expected 75+ language
  variants, helper VAD present.
- Download verification: valid gzip, wrong SHA-256, truncated file, oversized
  uncompressed stream, non-gzip bytes, missing TZF magic, atomic install
  leaves no temp/partial files, cleanup on failure.
- Settings: pin dedupe, max 5, unpin, removing installed pack prunes pins and
  selects fallback, active language invariant, max duration values.
- IME state machine: tap while loading ignored, tap stops recording, double
  tap, max-duration auto-stop, mic error cleanup, connection lost → clipboard
  fallback, stale token ignored, field switch mid-recording, no model.
- Satellite layout: 0..5 languages + settings circle fit within width/height,
  deterministic arc order, selected language marked.
- Native/JNI host: load real model + VAD, list languages, corrupt/missing file
  error (no crash), transcribe sample WAV to expected English text, UTF-8
  round-trip including non-BMP text, null/freed handles safe.

## Acceptance checks
- [ ] `./gradlew testDebugUnitTest` passes all JVM unit tests.
- [ ] `scripts/test-host-engine.sh` builds the host JNI bridge from the pinned
      TinyASR commit and passes real-engine host tests using the downloaded
      `en-ru-uk` model, VAD and the sample WAV (asserts expected transcript).
- [ ] `./gradlew assembleDebug lintDebug` succeeds; APK contains
      `lib/arm64-v8a/libtinyasr_jni.so`, contains no `.tzf` model packs, and is
      reasonably small (no bundled models).
- [ ] Static checks: no accessibility/overlay permissions, no analytics,
      manifest permissions limited to microphone, internet, network state.
- [ ] All edge-case tests above pass; edge cases found during development
      become failing-then-fixed tests.
- [ ] Public GitHub repository `coding-parsa/orb-voice` has README with logo,
      screenshots/mockups, install steps, architecture, GPL-3.0 LICENSE,
      NOTICE/attribution, privacy statement, CI workflow, and a `v0.1.0`
      pre-release with debug-signed APK + SHA-256 and real-device test
      checklist.
- [ ] Owner real-device checklist (documented, not claimed as run by agent):
      install on arm64 Android 8+ phone, allow restricted/unknown source,
      download English pack, enable Orb keyboard, test dictation in at least
      two apps, test language circles/settings circle, rotate/close keyboard
      mid-recording, airplane-mode dictation.

## Open questions
None. Owner selected: IME architecture, tap mic = record, no bundled models,
build and publish v0.1.0.

## Real-device limitation
No arm64 Android phone is attached to the build environment. Automated
verification covers host compilation/unit tests, real TinyASR engine inference
on the host JNI bridge, APK build/lint/manifest checks. Actual on-device
microphone capture, IME lifecycle and text insertion must be confirmed on a
physical phone by the owner before treating this as production-ready.

## v0.1.1 addendum (2026-12-21)

v0.1.1 keeps the v0.1.0 product contract above and is an installability and
runtime-verification fix release, still debug-signed and Android 8.0+.

### Changes
- **Dual ABI.** Builds `liborb_tinyasr_jni.so` for both `arm64-v8a` and
  `armeabi-v7a`; TinyASR's `armv7-linux-androideabi` static library is built
  with NEON explicitly enabled (`target-feature=+neon`). Fixes “App not
  installed as package appears to be invalid” on 32-bit-only ARM phones.
- **16 KB pages for both ELF classes.** `-Wl,-z,max-page-size=16384` is linked
  explicitly for every ABI (NDK r27 only applies it to 64-bit ABIs), and
  `scripts/check_apk_16k.py` verifies ELF64 AArch64 and ELF32 ARM `PT_LOAD`
  alignment, ZIP alignment and uncompressed `.so` storage.
- **Compose host on IME window.** `OrbImeService` installs
  `ViewTreeLifecycleOwner`, `ViewModelStoreOwner` and `SavedStateRegistryOwner`
  on the IME window decor, fixing a Compose crash when opening the keyboard on
  API 30.
- **Signing.** Debug APK carries v1 + v2 + v3 signatures; `scripts/verify-apk.sh`
  passes `--min-sdk-version 23` so v1 is verified too. Version is `0.1.1-debug`
  with versionCode 2.
- **Satellite collapse.** `SatelliteCircle` snaps its animated progress to the
  exact target after collapse so removed language/settings nodes leave the
  composition deterministically.

### Added verification (not a contract change)
- Debug-only `HostInputActivity` and UiAutomator `ImeFlowDeviceTest`, plus
  `NativeBridgeDeviceTest` for the packaged JNI library + real model.
- CI emulator matrix: API 35 (`arm64-v8a`, 4 KB pages), API 36 (`arm64-v8a`,
  16 KB pages), API 30 (`armeabi-v7a`, 4 KB pages). CI run 50782504093 passed
  all jobs: install, Home UI, packaged JNI reference transcription, IME fan
  open/collapse, language switching and a real dictation start/stop cycle.
- Release artifact `orb-voice-v0.1.1-debug.apk`: 13,976,293 bytes, SHA-256
  `ce216d84e9c181f4f1589bc7d0ff7835adddc03254a84db1e0c3c150a3249475`.

### Remaining limits
- Emulator runs use `-no-audio`; real microphone speech capture, insertion into
  other apps, haptics, rotation/split-screen and reboot persistence remain
  physical-phone owner checks in `docs/REAL_DEVICE_CHECKLIST.md`.
- The v0.1.0 pre-release remains available unchanged; v0.1.1 supersedes it.
