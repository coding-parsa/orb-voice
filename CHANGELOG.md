# Changelog

All notable changes to Orb Voice are documented in this file. The project follows
[Semantic Versioning](https://semver.org/).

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
