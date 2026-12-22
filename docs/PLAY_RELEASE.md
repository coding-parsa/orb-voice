# Google Play release checklist (Orb Voice 1.0.0)

Package: `io.github.codingparsa.orb` · Version: `1.0.0` (versionCode 17) ·
Min SDK 26 · Target SDK 36 · ABI: `arm64-v8a`, `armeabi-v7a`

## Artifact
- Upload **AAB**: `app/build/outputs/bundle/release/app-release.aab`
  (SHA-256 `0c289f1b18254c35ef8da1eb68613ae1ac751a067960f53d912ac5ae5a8dcd89`)
- APK for direct install: `orb-voice-v1.0.0.apk`
  (SHA-256 `294a84ef0233f8da9099c0ba2e6a9e251f8d61b21f825f97323bb5db3d6b0ade`)

## Signing
The AAB/APK are signed with the repository pre-release key
(`keystore/orb-prerelease.jks`, alias `orb`) so v1.0.0 upgrades existing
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
- Screenshots: capture on device with English + Persian, Orb theme, Nature
  Meadow/Aquarium/Night themes, Settings theme preview, and a quote slide.

## Pre-upload local checks
```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease --offline
scripts/verify-apk.sh app/build/outputs/apk/release/app-release.apk
scripts/test-host-engine.sh --offline
```
All passed for 1.0.0 (235 JVM/host tests, 0 lint errors).
