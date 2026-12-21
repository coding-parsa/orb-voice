# Orb Voice

<p align="center">
  <img src="assets/wordmark.png" alt="Orb Voice — private, on-device voice keyboard powered by TinyASR" width="820">
</p>

<p align="center"><strong>Speak. It types.</strong> A deliberately simple, open-source Android voice-to-text keyboard (IME) powered by <a href="https://github.com/dkaraush/tinyasr">TinyASR</a> — fully on-device, with no account, no cloud, no analytics and no overlay.</p>

> [!IMPORTANT]
> **`v0.1.1` is a debug-signed pre-release for ARM phones (`arm64-v8a` and `armeabi-v7a`) running Android 8.0+ (API 26+).**
> Automated CI checks pass: JVM unit tests, a real TinyASR run through the host JNI bridge, lint, dual-ABI APK build and static checks (16 KB pages, v1+v2+v3 signatures), plus **real emulator runtime tests** on API 35 (`arm64-v8a`, 4 KB pages), API 36 (`arm64-v8a`, 16 KB pages) and API 30 (`armeabi-v7a`): package install, packaged JNI engine transcription, the Orb IME UI, language fan open/collapse, language switching and a real dictation start/stop cycle. **No physical Android phone was attached to the build environment**, so microphone capture with real speech, haptics and cross-app keyboard insertion on a physical phone remain **owner checks** — see [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md).

## Download v0.1.1 (pre-release)

- **Release:** <https://github.com/coding-parsa/orb-voice/releases/tag/v0.1.1>
- **Asset:** `orb-voice-v0.1.1-debug.apk` — **13,976,293 bytes** (about 14.0 MB)
- **SHA-256:** `ce216d84e9c181f4f1589bc7d0ff7835adddc03254a84db1e0c3c150a3249475`

```bash
sha256sum orb-voice-v0.1.1-debug.apk
# ce216d84e9c181f4f1589bc7d0ff7835adddc03254a84db1e0c3c150a3249475  orb-voice-v0.1.1-debug.apk
```

This release adds 32-bit ARM (`armeabi-v7a`) support alongside `arm64-v8a` — fixing “App not installed as package appears to be invalid” on 32-bit phones — aligns both ABIs for 16 KB page-size devices, signs with v1+v2+v3 and fixes the API 30 Compose IME host crash; see [`CHANGELOG.md`](CHANGELOG.md). The pre-release is a debug build: it installs as `io.github.codingparsa.orb.debug` (label **Orb**, IME label **Orb Voice**, version `0.1.1-debug`, versionCode 2) and is Android-debug-signed, not production-signed. The release notes carry the same checksum and link to the real-device checklist.

The previous `v0.1.0` pre-release (`orb-voice-v0.1.0-debug.apk`, `arm64-v8a` only, 13,017,134 bytes, SHA-256 `9c71cd6a88d093ef2f14e663bdc84834fefc52d056f7a37a6bed3aa3df6a127e`) remains available in its [original release](https://github.com/coding-parsa/orb-voice/releases/tag/v0.1.0).

## UI tour — hand-authored mockups

> **These are UI mockups, not screenshots from a phone.** Every image below is rendered from vector source by [`scripts/gen-assets.py`](scripts/gen-assets.py) to mirror the Compose screens, palette and dimensions. (Emulator screenshots and UI dumps from the runtime tests are attached to CI runs instead.) The keyboard screen shows a neutral host notes app for context; the Orb keyboard itself is the bottom panel with the glowing orb.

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

Orb replaces your keyboard with one round microphone orb and a language chip.

- **Tap the orb** → Orb listens, glows with your voice level and shows a live transcript pill while composing text into the focused field. **Tap again** → the final transcript replaces the partial text, composing ends and an `Inserted` confirmation appears.
- **Tap the language chip** (e.g. `EN`) → up to **5 pinned language circles** and a **settings circle** fan out on an arc above the orb. The active language has a highlighted ring. Tap a language to switch to it and collapse the arc; tap the gear to open Orb's Settings tab; tap the chip, a scrim area or the orb to collapse without recording.
- **Live typing** — partial results update in place; finalized chunks are committed. A leading space is added only when the text before the cursor needs one, and a trailing space only when the text after the cursor needs one. Words flagged `join` by the engine (e.g. Chinese/Japanese) attach without spaces.
- **While recording** — the language fan cannot be opened, and the chip is disabled.
- **Auto-stop** — dictation stops and finalizes automatically at **30 s, 60 s or 120 s** (default **60 s**).
- **Haptics** — a gentle buzz on start/stop/language switch can be toggled in Settings (subject to the system touch-feedback setting and device motor).
- **Mid-recording lifecycle** — if the keyboard hides or the field closes while recording, Orb stops and finalizes against the captured input connection only if it is still the current one; otherwise the final transcript is copied to the clipboard and a `Copied` banner is shown. A result is never typed into a different field.
- **Inline errors, never crashes** — missing microphone permission shows a card with **Grant microphone**; no installed model shows **No voice model yet** with **Open Models**; download/engine failures show the reason with **Retry** / **Open Models**.
- **Back** — when the language fan is expanded, Back collapses it; otherwise Android hides the keyboard as usual.

### Model library — no models bundled

The APK contains **no ASR models**. All **38 official TinyASR packs** (37 current packs plus the legacy `en-fa` pack) are browsable and searchable in **Models** by pack name, language name or language code:

- Download uses Android's `DownloadManager` to app-specific external storage, with progress, **Cancel**, and **Retry**.
- Every archive is verified on-device against the exact compressed **size** and **SHA-256** pinned in [`app/src/main/assets/catalog.json`](app/src/main/assets/catalog.json) (generated from upstream metadata for commit `fcb04d3b46fde69a6f73461a75567f94d613f0f9`).
- Unpacking is bounded (256 MB for a model pack, 64 MB for the VAD helper), requires gzip to decode cleanly, checks the uncompressed file starts with the `TZF` model magic, writes to a temporary file and atomically renames into app-private storage. Corrupt or mismatched files are deleted and reported as a failed install.
- Download IDs and progress are persisted/reconciled across process death and app restarts. Cancel removes the `DownloadManager` job and partial files.
- The **Silero VAD** helper (`silero_vad.onnx`, 1.9 MB compressed / 2.2 MB unpacked) downloads automatically with the first pack.
- **One resident pack at a time**: the engine frees the previous pack before loading a new one when the active language changes.
- Removing a pack deletes its file, unpins its languages and falls back to another pinned language (or `NoModel`). Removing all models is available in Settings with confirmation.

### Companion app

Three tabs in the bespoke Orb theme (warm coral / magenta / violet over deep ink in dark mode and porcelain in light mode, bundled **Outfit** typeface, hand-drawn `OrbIcons` — no third-party icon packs):

- **Home** — live setup checklist (microphone permission, enable Orb keyboard, switch to Orb, get a model), a "Start with English" card that downloads the 33.4 MB `en-ru-uk` pack when nothing is pinned, an on-device practice field, and a privacy card. The four steps open the relevant system screen / permission prompt / Models tab.
- **Models** — installed count, on-device storage total, search, VAD status card, and pack cards with install state and a detail sheet for pinning/unpinning languages.
- **Settings** — language fan (pin/unpin, max 5, choose active), auto-stop (30/60/120 s), haptic feedback toggle, theme (System / Light / Dark), on-device models (size, remove all), privacy statement, and **About Orb** (version, source/upstream links, **Licenses & notices** showing the GPL-3.0, Silero VAD MIT and Outfit OFL texts).

## Install and first run (sideload)

**Requirements:** an Android phone with `arm64-v8a` or `armeabi-v7a` on **Android 8.0 (API 26) or newer**, a microphone, and internet access for the initial model download. The APK contains both `arm64-v8a` and `armeabi-v7a` native libraries. Budget about 14 MB for the app, plus ~33.4 MB compressed / ~38.3 MB unpacked for the English pack and ~2.2 MB unpacked for the VAD helper.

1. Download `orb-voice-v0.1.1-debug.apk` from the [v0.1.1 release](https://github.com/coding-parsa/orb-voice/releases/tag/v0.1.1) and check its SHA-256 (above).
2. On the phone, allow installing unknown apps for the browser/file manager you use, open the APK, and install **Orb**. Android may warn that the build is debug-signed — that is expected for this pre-release.
3. Open **Orb**. On **Home**, tap **Start with English** (or pick packs in **Models**). This downloads `en-ru-uk` and the Silero VAD helper, verifies them and pins English.
4. Follow the **Set up Orb** checklist:
   - **Microphone permission** → tap **Grant** and allow.
   - **Enable Orb keyboard** → enable **Orb Voice** in the system Input method screen.
   - **Switch to Orb keyboard** → choose **Orb Voice** in the keyboard picker.
5. Open any text field (for example Orb's **Practice field**), switch to **Orb Voice**, tap the orb and speak: *"Hello, this is Orb typing for me."* Tap the orb again to finish.
6. Tap the **EN** chip beside the orb to try the language fan, and visit **Settings → About Orb → Licenses & notices** for the bundled license texts.

Real-device testing steps and expected results are listed in [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md). Please report failures with device/Android version and reproduction steps via [GitHub Issues](https://github.com/coding-parsa/orb-voice/issues).

## Privacy

Orb is built so your voice stays yours.

- **Audio is captured only while you are dictating**, through Android's `RECORD_AUDIO` permission (`AudioRecord`, 16 kHz mono PCM16, `VOICE_RECOGNITION` source with `MIC` fallback). Audio is processed in memory as normalized floats and is never written to app storage, shared storage, MediaStore or external folders. There is no audio-file transcription.
- **All speech recognition runs locally** in TinyASR on the phone's CPU. There is no cloud service, account, sync, telemetry, analytics, crash reporter or advertising SDK.
- **The network is used only to download official model archives** from the catalog URLs (GitHub raw files pinned to the upstream commit), verified against the SHA-256 and size bundled in `catalog.json`. Cleartext HTTP traffic is disabled (`usesCleartextTraffic="false"`). All other features work offline once a model and the VAD helper are installed.
- **No overlay and no accessibility service.** Orb is a standard `InputMethodService`. It requests only:
  - `RECORD_AUDIO` — voice capture while dictating;
  - `INTERNET` — download user-chosen model packs and the VAD helper;
  - `ACCESS_NETWORK_STATE` — let `DownloadManager` report download state.
  AndroidX adds its internal signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; there are no storage, location, contacts or "display over other apps" permissions, and there is no `AccessibilityService`, `SYSTEM_ALERT_WINDOW` or overlay service.
- **Data stays on-device.** Settings and download state live in a private `SharedPreferences` file; installed models live under app-private `files/models/` and `files/vad/`. Android backup is disabled (`allowBackup="false"`). Uninstalling the app or choosing **Remove all models** deletes the downloaded files.
- In the keyboard, text is inserted only through the focused field's `InputConnection` while Orb is the active keyboard. If that field disappears mid-dictation, the final text is copied to the clipboard (user-visible `Copied` banner) instead of being sent elsewhere.

The same statement appears in the app under **Settings → Privacy**.

## Architecture

Orb is a single `:app` module: Kotlin + Jetpack Compose Material 3 UI, a standard Android IME, and a small C JNI bridge over a pinned, prebuilt TinyASR static library.

```text
app/src/main/
├── AndroidManifest.xml          # 3 permissions, OrbImeService bound by BIND_INPUT_METHOD
├── assets/catalog.json          # generated: 38 packs + VAD, sizes, SHA-256, pinned URLs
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
    ├── ime/                              # OrbImeService, ImeController, DictationStateMachine, OrbEditor, SatelliteLayout
    └── ui/                               # OrbVisuals, OrbIcons, theme/, app/ (Home/Models/Settings), ime/ (keyboard Compose UI)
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
- **Catalog generation.** `scripts/gen_catalog.py` generates `catalog.json` from the pinned upstream revision and Hugging Face LFS metadata (sizes/SHA-256); `--check` verifies the committed catalog is current. The catalog has 38 packs, 94 distinct language codes (99 pack-language entries) and the VAD helper.

### Dependencies and versions

- Android Gradle Plugin **8.11.1**, Gradle **8.13**, Kotlin **2.2.0**, Compose BOM **2025.06.01**, JDK **17**.
- `minSdk 26`, `compileSdk`/`targetSdk 36`, build-tools **36.0.0**, NDK **27.0.12077973**, CMake **3.22.1**.
- Only AndroidX / Compose dependencies at runtime; JSON via `org.json`; downloads via `DownloadManager`. No third-party ASR, analytics, UI or icon libraries.
- TinyASR pinned at commit `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (C API version 9).
- No bundled models, no bundled icon packs; Outfit fonts are bundled under OFL-1.1.

## Build from source

Prerequisites: JDK 17, Android SDK with platform 36 / build-tools 36.0.0 / NDK 27.0.12077973 / CMake 3.22.1, Rust (stable) with the `aarch64-linux-android` and `armv7-linux-androideabi` targets, Python 3, and a C compiler for host tests.

```bash
# 1. Fetch pinned TinyASR, build libtinyasr.a for arm64-v8a + armeabi-v7a (+ host library for tests)
rustup target add aarch64-linux-android armv7-linux-androideabi
scripts/build-native.sh --host

# 2. Build the debug APK and run lint/unit tests
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk

# 3. Verify the APK statically (permissions, ABI, no bundled models, licenses)
scripts/verify-apk.sh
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
python3 scripts/gen_catalog.py --check   # verify committed catalog against pinned upstream metadata
python3 scripts/gen_catalog.py           # regenerate catalog.json (needs network + pinned upstream metadata)

# Regenerate README assets (needs Pillow, rsvg-convert and Outfit installed for fontconfig,
# or pass ORB_FONT_DIR=/path/to/outfit-ttfs)
python3 scripts/gen-assets.py
```

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs on pushes to `main`, pull requests and manual dispatch: JDK 17, Android SDK packages (platform 36, build-tools 36.0.0, NDK r27, CMake 3.22.1), Rust with the `aarch64-linux-android` and `armv7-linux-androideabi` targets, cached + verified test models, native libraries for both ABIs + host, `scripts/test-host-engine.sh`, `lintDebug`, `assembleDebug`, `assembleDebugAndroidTest`, `scripts/verify-apk.sh`, and uploads the debug APK as a workflow artifact. A second job matrix boots Android emulators (API 35 `arm64-v8a` 4 KB, API 36 `arm64-v8a` 16 KB, API 30 `armeabi-v7a` 4 KB), installs that exact APK, seeds the verified model + VAD, checks the Home UI, runs `NativeBridgeDeviceTest` and `ImeFlowDeviceTest`, and uploads device/logcat/UI dumps. No secrets are required.

## Verification

Recorded on **2026-12-21** (local Linux x86_64 JDK 17 / NDK 27.0.12077973 / CMake 3.22.1, plus GitHub Actions CI run [`50782504093`](https://github.com/coding-parsa/orb-voice/actions/runs/50782504093) with KVM emulators). These results cover host tests, static/build checks and emulator runtime checks; they do not substitute for physical-phone checks in the checklist.

| Check | Command | Result |
| --- | --- | --- |
| Catalog freshness | `python3 scripts/gen_catalog.py --check` | Up to date: 38 packs |
| JVM unit tests + host test (no native lib) | `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` | **120 tests, 0 failures, 0 errors, 9 skipped** (the 9 `NativeBridgeHostTest` cases, which require the host library) |
| Real TinyASR engine host test | `scripts/test-host-engine.sh` | **120 tests, 0 failures, 0 errors, 0 skipped**; `NativeBridgeHostTest: tests=9 skipped=0 failures=0 errors=0` |
| Reference transcription through host JNI + `TranscriptAssembler` | part of `NativeBridgeHostTest` | `"Hello, this is a test of the voice keyboard. How are you doing today? I would like to order to large pizzas..."` |
| 16 KB ELF/ZIP checks | `python3 -m unittest scripts/test_check_apk_16k.py` | **15 tests, 0 failures** (ELF64 + ELF32 `PT_LOAD` alignment, ZIP alignment, uncompressed `.so`) |
| Android lint | `./gradlew :app:lintDebug` | Passes: **0 errors**, 28 warnings (e.g. intentional synchronous `SharedPreferences.commit()` for download/install reconciliation, version-update notices) |
| Debug APK | CI `assembleDebug` (run 50782504093) | `app-debug.apk`, **13,976,293 bytes**, SHA-256 `ce216d84e9c181f4f1589bc7d0ff7835adddc03254a84db1e0c3c150a3249475` |
| APK badging | `aapt2 dump badging` | package `io.github.codingparsa.orb.debug`, versionCode 2, versionName `0.1.1-debug`, minSdk 26, targetSdk 36, native-code `arm64-v8a` + `armeabi-v7a` |
| Static APK checks | `scripts/verify-apk.sh` | Passes: only `RECORD_AUDIO`, `INTERNET`, `ACCESS_NETWORK_STATE` (+ AndroidX internal receiver permission); no accessibility/overlay/backup/cleartext; `lib/arm64-v8a/liborb_tinyasr_jni.so` and `lib/armeabi-v7a/liborb_tinyasr_jni.so` present, no other ABIs; 16 KB aligned for both ELF classes; v1+v2+v3 signatures verified; `assets/catalog.json` only, no model/archive assets; GPL/NOTICE/OFL raw texts bundled |
| Emulator runtime — API 35, `arm64-v8a`, 4 KB pages | CI job `Emulator runtime tests (api35-4k-arm64)` | **Passed**: APK installed (`primaryCpuAbi=arm64-v8a`), Home UI verified, `NativeBridgeDeviceTest` transcribed the reference WAV via the packaged JNI, `ImeFlowDeviceTest` passed the fan open/collapse, language switch and real dictation start/stop cycle (15.9 s / 38.5 s) |
| Emulator runtime — API 36, `arm64-v8a`, 16 KB pages | CI job `Emulator runtime tests (api36-16k-arm64)` | **Passed** with `pageSize=16384`: APK installed, Home UI verified, `NativeBridgeDeviceTest` transcription, `ImeFlowDeviceTest` full IME flow (17.6 s / 52.0 s) |
| Emulator runtime — API 30, `armeabi-v7a`, 4 KB pages | CI job `Emulator runtime tests (api30-4k-armeabi-v7a)` | **Passed**: APK installed with `primaryCpuAbi=armeabi-v7a` (on an x86_64 emulator's `lib/arm` translation), Home UI verified (Compose host fix), `NativeBridgeDeviceTest` transcription, `ImeFlowDeviceTest` full IME flow (23.5 s / 33.8 s) |

> **Not verified here:** installing or running the APK on a physical phone, real microphone capture with speech into other apps, IME lifecycle/insertion in other apps, haptics, rotation/split-screen, airplane-mode dictation after reboot. Emulator runs used `-no-audio` (dictation start/stop and error-free idle transition were verified, not spoken transcription through the phone microphone). Those are listed as owner checks in [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md). The unit tests for the IME state machine, editor/separators, transcript assembler, installer, settings, catalog and satellite layout run on the host JVM, not on Android.

The `v0.1.1` release APK attached to GitHub Releases is the exact file with the size and SHA-256 above (built and runtime-tested in CI run 50782504093).

## Real-device testing

[`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md) is the owner's step-by-step checklist: checksum, install, first pack + VAD download (including cancel/resume/airplane-mode errors), enabling the IME, dictation in at least two apps, cursor/separator cases, auto-stop, haptics, theme, language fan, Back, field switching/keyboard hiding mid-recording, screen lock, revoked permissions, corrupt model handling, offline/reboot persistence and privacy checks. Results can be recorded in the table at the bottom of that file.

## License and attribution

Orb Voice is free software licensed under the **GNU General Public License, version 3 or later** (`GPL-3.0-or-later`). See [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE).

- **TinyASR** — speech recognition engine and its official model files: Copyright the TinyASR authors ([`dkaraush/tinyasr`](https://github.com/dkaraush/tinyasr)), pinned revision `fcb04d3b46fde69a6f73461a75567f94d613f0f9` (C API version 9), **GPL-3.0-or-later**. Models were trained primarily on [YODAS v3](https://huggingface.co/datasets/espnet/yodas3) (ESPnet, CC BY 3.0); see the upstream README for dataset and contributor attribution. The Uzbek model was trained in collaboration with [kotib.ai](https://kotib.ai/).
- **Silero VAD** — voice activity detector model downloaded on demand: Copyright (c) 2020-present Silero Team ([`snakers4/silero-vad`](https://github.com/snakers4/silero-vad)), **MIT**. Full text: [`assets/licenses/SILERO-VAD-MIT.txt`](assets/licenses/SILERO-VAD-MIT.txt).
- **Outfit** — bundled app typeface: Copyright 2021 The Outfit Project Authors ([`Outfitio/Outfit-Fonts`](https://github.com/Outfitio/Outfit-Fonts)), **SIL Open Font License 1.1**. Full text: [`assets/licenses/OUTFIT-OFL-1.1.txt`](assets/licenses/OUTFIT-OFL-1.1.txt).
- **AndroidX / Jetpack Compose / Kotlin** — runtime libraries under the Apache License 2.0.
- Full license texts and notices are bundled in the APK (`res/raw/`) and shown in-app under **Settings → About Orb → Licenses & notices**. Repo copies live in [`assets/licenses/`](assets/licenses/).

## Documentation

- [`docs/specs/orb-v0.1.md`](docs/specs/orb-v0.1.md) — baseline v0.1.0 spec, contracts and acceptance checks, plus the v0.1.1 addendum
- [`docs/REAL_DEVICE_CHECKLIST.md`](docs/REAL_DEVICE_CHECKLIST.md) — physical-device owner test checklist (not yet executed on a physical phone)
- [`CHANGELOG.md`](CHANGELOG.md) — release history
- [`NOTICE`](NOTICE) — copyright and third-party attributions
