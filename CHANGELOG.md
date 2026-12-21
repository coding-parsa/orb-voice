# Changelog

All notable changes to Orb Voice are documented in this file. The project follows
[Semantic Versioning](https://semver.org/).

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
