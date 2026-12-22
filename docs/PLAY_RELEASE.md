# Google Play release checklist (Orb Voice 1.1.1)

Package: `io.github.codingparsa.orb` · Version: `1.1.1` (versionCode 19) ·
Min SDK 26 · Target SDK 36 · ABI: `arm64-v8a`, `armeabi-v7a`

## Artifact
- Upload **AAB**: `app/build/outputs/bundle/release/app-release.aab`
  (SHA-256 `a3e3f96c9f670055e3e59e3d44ae5b9f9f12b51d00e1f46666d53fb95516ba36`)
- APK for direct install: `orb-voice-v1.1.1.apk`
  (SHA-256 `72a223b7e69c2a66ebd6880222aac0b7c72635b322d55a411422f87f8d5aaf29`)

## Signing
The AAB/APK are signed with the repository pre-release key
(`keystore/orb-prerelease.jks`, alias `orb`) so v1.1.1 upgrades existing
installs. The key material is public in the repository; for a production Play
release, enroll in **Play App Signing**, create a private upload key
(`keytool -genkeypair ...`), sign the AAB with it (`jarsigner` or configure a
private `signingConfigs.release`), and never commit that private key.

## Store listing facts
- App name: **Orb Voice** (IME label **Orb Voice**; launcher label **Orb**).
- Short description idea: *Private, offline voice-first keyboard powered by
  TinyASR — voice dictation, 94 languages of touch layouts, 30 animated themes,
  offline quotes and no ads.*
- Permissions: `RECORD_AUDIO` (dictation while held/tapped, processed in
  memory), `INTERNET` + `ACCESS_NETWORK_STATE` (only to download official
  TinyASR model packs from pinned HTTPS URLs); `allowBackup=false` and no
  backup/data extraction.
- Data safety: no accounts, no analytics, no ads, no cloud processing; models
  download directly from GitHub release URLs; personal keyboard learning and
  settings stay in app-private storage.
- Privacy policy: publish a short policy covering microphone-in-memory use,
  model download network access, and private local settings (required by Play
  for microphone apps). Link it from the Play listing and Settings if desired.
- Content rating: everyone / no user-generated content, no ads, no purchases.
- Screenshots: capture on device with English + Persian, Orb/Aurora theme, Warm Sand, Porcelain, Nature
  Meadow/Aquarium themes, Settings theme preview, and a quote slide.

## Pre-upload local checks
```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease --offline
scripts/verify-apk.sh app/build/outputs/apk/release/app-release.apk
scripts/test-host-engine.sh --offline
```
All passed for 1.1.1 (242 JVM/host tests, 0 lint errors).
