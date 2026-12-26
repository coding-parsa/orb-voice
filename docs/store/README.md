# Store releases — Google Play, Myket, Bazaar

Orb Voice ships the **same app** (`io.github.codingparsa.orb`, one
`versionCode` / `versionName` from `app/build.gradle.kts`) to three stores:

| Store | Artifact | Format | Upload |
| --- | --- | --- | --- |
| Google Play | `dist/orb-voice-v<version>.aab` | AAB (Play App Signing) | manual, Play Console |
| Myket | `dist/orb-voice-v<version>.apk` | APK (signed, dual ABI) | manual, Myket developer panel |
| Bazaar | `dist/orb-voice-v<version>.apk` | same APK as Myket | manual, Cafe Bazaar developer panel |

Devices: Android 8.0+ (API 26–36), `arm64-v8a` + `armeabi-v7a`. The APK has no
Google Play services dependency, so the same file works on Bazaar/Myket.

Related docs:
- [`listing.md`](listing.md) — Persian/English store listing copy with limits
- [`data-safety.md`](data-safety.md) — Play Data safety + Myket/Bazaar privacy answers
- [`privacy-policy.md`](privacy-policy.md) / [`privacy-policy.html`](privacy-policy.html) — public privacy policy (fa + en), hosted at https://coding-parsa.github.io/orb-voice/store/privacy-policy.html (GitHub Pages source `/docs`)
- [`assets-checklist.md`](assets-checklist.md) — icon, feature graphic, screenshot checklist
- [`../specs/orb-store-release-pipeline.md`](../specs/orb-store-release-pipeline.md) — release pipeline spec

## Production signing key (critical)

Store artifacts are signed with a **private production key** that is never
committed:

- Keystore: `keystore/orb-release.jks` (PKCS12, RSA 4096, alias `orb-release`,
  validity 10000 days) — gitignored.
- Credentials: `keystore/release.env` (mode 600) — gitignored.
- Certificate SHA-256 fingerprint (public, committed in
  `scripts/release-cert.sha256`):
  `16de3a4a6f4e9c3df53f6b7abfe9a1d4cafcec57076e24979356ba18e9d9f7ca`.

> **Back up the keystore and passwords now** (offline encrypted backup and/or a
> password manager). If the key is lost you can never update the apps on Play,
> Bazaar or Myket under the same package; if it leaks, remove the app and rotate
> the key with the stores. Never commit `keystore/orb-release.jks` or
> `keystore/release.env`.

The committed `keystore/orb-prerelease.jks` (public password) is only a fallback
for local/dev/PR builds. `scripts/verify-release-artifacts.sh` rejects any APK or
AAB that is not signed by the production certificate above.

### GitHub Actions secrets

The `v*` tag release build decodes the production keystore from repository
secrets. Required secrets (already configured on `coding-parsa/orb-voice`):

- `ORB_RELEASE_KEYSTORE_BASE64` — `base64` of `keystore/orb-release.jks`
- `ORB_RELEASE_STORE_PASSWORD`
- `ORB_RELEASE_KEY_ALIAS`
- `ORB_RELEASE_KEY_PASSWORD`

To recreate them on another machine/account:

```bash
base64 -w0 keystore/orb-release.jks | gh secret set ORB_RELEASE_KEYSTORE_BASE64 --repo coding-parsa/orb-voice
set -a; . keystore/release.env; set +a
printf '%s' "$ORB_RELEASE_STORE_PASSWORD" | gh secret set ORB_RELEASE_STORE_PASSWORD --repo coding-parsa/orb-voice
printf '%s' "$ORB_RELEASE_KEY_ALIAS" | gh secret set ORB_RELEASE_KEY_ALIAS --repo coding-parsa/orb-voice
printf '%s' "$ORB_RELEASE_KEY_PASSWORD" | gh secret set ORB_RELEASE_KEY_PASSWORD --repo coding-parsa/orb-voice
gh secret list --repo coding-parsa/orb-voice
```

Never print the values in logs or CI output.

## Local production build

```bash
scripts/build-release.sh --offline   # omit --offline if Gradle needs network
(cd dist && sha256sum -c SHA256SUMS)
```

The script loads `keystore/release.env` (only for vars not already set),
validates the keystore fingerprint against `scripts/release-cert.sha256`, builds
`assembleRelease` + `bundleRelease` with `ORB_REQUIRE_RELEASE_SIGNING=true`,
runs `scripts/verify-apk.sh` + `scripts/verify-release-artifacts.sh`, and stages:

- `dist/orb-voice-v<version>.apk` — Bazaar + Myket
- `dist/orb-voice-v<version>.aab` — Google Play
- `dist/SHA256SUMS`

Without signing env vars, `./gradlew :app:assembleRelease :app:bundleRelease`
falls back to the public prerelease key (dev/PR only; not store-valid).
Missing/partial signing env and wrong keystores fail fast.

Script regression tests: `scripts/test_release_scripts.sh`.

## Release checklist (from now on)

1. **Bump version** in `app/build.gradle.kts`: `versionName` and a strictly
   higher `versionCode` than every store's last upload. Never reuse a
   versionCode. Update `CHANGELOG.md`/`README.md` and run tests:
   `./gradlew :app:testDebugUnitTest :app:lintDebug` + `scripts/test-host-engine.sh`.
2. **Commit and tag** `v<versionName>` (tag must match `versionName`, CI fails
   otherwise): `git tag vX.Y.Z && git push origin main vX.Y.Z`.
3. **CI** (`.github/workflows/ci.yml`): `verify` builds production-signed APK +
   AAB from the tag secrets, runs all tests and device emulator matrix,
   verifies the production certificate; `release` then creates/updates the
   GitHub Release with `orb-voice-vX.Y.Z.apk`, `.aab` and `SHA256SUMS`.
4. **Verify checksums** after downloading:
   `sha256sum -c SHA256SUMS`.
5. **Upload manually** (same artifacts, do not re-sign):
   - **Google Play Console**: create app `io.github.codingparsa.orb`, enroll
     **Play App Signing** (the production keystore is the upload key), upload
     the `.aab`, fill listing (`listing.md`), Data safety (`data-safety.md`),
     content rating (everyone), ads declaration (no ads), app access (no login),
     privacy policy URL. First release: internal testing → production.
   - **Myket**: upload `orb-voice-vX.Y.Z.apk`, fill Persian listing and privacy
     policy URL from `listing.md` / `privacy-policy.md`.
   - **Bazaar**: upload the same APK, fill Persian listing/privacy answers from
     `listing.md` / `data-safety.md`, privacy policy URL.
6. **Announce** with the GitHub Release checksums; add the signing-change note
   for pre-release users.

## Signature and update caveats

- **Pre-release installs (v1.3.0 and older)** were signed with the public
  `orb-prerelease.jks` key. Store builds use the private production key with the
  same package name, so existing sideload installs **cannot update over** them —
  uninstall the old Orb first, then install from the store (or the new APK).
- **Play App Signing** re-signs Play installs with Google's app signing key.
  Play installs and Bazaar/Myket APK installs have the same package name but
  different signatures, so installing from a different source requires
  uninstalling the previous one. Tell users to keep updating from the same
  store.
- Bazaar and Myket both distribute the same APK signed with the production key,
  so they update each other only if the signature and versionCode match (same
  production key is used; avoid installing both at once on one device).
- Every new release must use the exact same production keystore; a different key
  cannot update existing installs.
