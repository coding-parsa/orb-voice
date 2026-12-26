# Orb — Store Releases (Myket, Bazaar, Google Play)

## Summary
From v1.3.0 onward Orb ships to **Google Play** (AAB), **Myket** (APK) and
**Bazaar** (APK). Releases are signed with a new private production key that is
never committed. A single local script and a GitHub Actions release job build
and verify the store artifacts; uploads to the three consoles stay manual.

## Goal
- Production-signed AAB + APK from one `versionCode` / `versionName`.
- Safe by default: no silent prerelease-key signing of store artifacts.
- Repeatable release flow (`scripts/build-release.sh`, `v*` tag CI job).
- Store-ready metadata, privacy policy, data-safety answers and checklists.

## Non-goals
- Automatic upload to Play Console / Bazaar / Myket APIs (manual upload).
- Separate applicationIds or flavors per store (all use `io.github.codingparsa.orb`).
- Generating screenshots / store graphics in this change (checklist only).
- Bumping the app version (current `1.3.0` / code `21` stays).

## Owner decisions (confirmed)
- Generate a new private production key locally; keep it out of git.
- CI builds production-signed artifacts on `v*` tags and attaches them to the
  GitHub Release; store console uploads are manual.
- Shared APK for Bazaar + Myket, AAB for Play, same applicationId.
- Provide fa/en listing copy, data-safety doc, privacy policy, asset checklist.
- Secrets: local gitignored files + GitHub Actions secrets, injected via env.

## Current behavior (evidence)
- `app/build.gradle.kts` signs `release` with the committed public
  `keystore/orb-prerelease.jks`; `docs/PLAY_RELEASE.md` states this is not a
  production key.
- `.github/workflows/ci.yml` builds only APKs (no `bundleRelease`), has no
  release/tag job, and hardcodes `v1.3.0` in artifact names.
- `scripts/verify-apk.sh` hardcodes `1.3.0` / versionCode `21`.
- No `docs/store/` metadata or release scripts exist.

## Proposed behavior

### 1. Production signing
- Generate RSA 4096, 10000-day key `keystore/orb-release.jks` (alias
  `orb-release`); credentials in `keystore/release.env` (mode 600). Both
  gitignored. Never commit or print passwords.
- `app/build.gradle.kts`: optional `release` signingConfig read from env
  `ORB_RELEASE_STORE_FILE`, `ORB_RELEASE_STORE_PASSWORD`,
  `ORB_RELEASE_KEY_ALIAS`, `ORB_RELEASE_KEY_PASSWORD`.
  - All four present → sign release with production key.
  - Some but not all present → Gradle fails with a clear message.
  - `ORB_REQUIRE_RELEASE_SIGNING=true` + missing/partial → clear failure.
  - None present → existing prerelease-key fallback (dev/PR builds), with a
    warning log.
- Commit only the production certificate SHA-256 fingerprint in
  `scripts/release-cert.sha256` (not secret). Build/verify scripts compare the
  keystore and artifacts against it.
- `.gitignore`: ignore `keystore/orb-release.jks`, `keystore/release.env`,
  `keystore/*-release.*`, `*.keystore`, `dist/`; keep
  `keystore/orb-prerelease.jks` tracked.

### 2. Release scripts
- `scripts/release-version.sh`: prints `versionName` and `versionCode` parsed
  from `app/build.gradle.kts`; fails if missing/ambiguous.
- `scripts/verify-apk.sh`: derive expected version/versionCode from
  `app/build.gradle.kts` instead of hardcoded `1.3.0`/`21`; keep all existing
  checks.
- `scripts/build-release.sh [gradle args...]`:
  1. Load `keystore/release.env` only for vars not already set; validate all
     four vars and keystore file exists.
  2. Reject keystore whose cert SHA-256 differs from
     `scripts/release-cert.sha256` (before invoking Gradle).
  3. Run `./gradlew :app:assembleRelease :app:bundleRelease` with
     `ORB_REQUIRE_RELEASE_SIGNING=true`, forwarding extra args (e.g. `--offline`).
  4. Run `scripts/verify-apk.sh` and `scripts/verify-release-artifacts.sh`.
  5. Stage `dist/orb-voice-v<versionName>.apk`, `.aab` and `SHA256SUMS`
     (`sha256sum` format).
- `scripts/verify-release-artifacts.sh <apk> <aab>`:
  - APK: production cert SHA-256 matches, passes `verify-apk.sh`, v1+v2+v3.
  - AAB: `jarsigner -verify` reports `jar verified.` (AGP-signed AABs trigger a
    benign JarInputStream warning that makes `-strict` fail), cert SHA-256
    matches production fingerprint, contains `base/manifest/AndroidManifest.xml`,
    `base/dex/*.dex`, `BundleConfig.pb`.
  - APK version matches `app/build.gradle.kts`; the AAB is built in the same
    Gradle invocation from that same version source.
- `scripts/test_release_scripts.sh`: covers version parsing, missing/partial
  env, missing keystore, wrong keystore (prerelease key rejected), malformed
  cert file, and checks the built release APK/AAB fixture: accepts it only when
  production-signed and rejects it otherwise / against a wrong expected cert.

### 3. CI (`.github/workflows/ci.yml`)
- Compute version once from `scripts/release-version.sh`; remove hardcoded
  `1.3.0` artifact names.
- Verify job also builds `:app:bundleRelease`.
- Only on `v*` tags: decode
  `secrets.ORB_RELEASE_KEYSTORE_BASE64` to `$RUNNER_TEMP/orb-release.jks`, export
  the four signing env vars + `ORB_REQUIRE_RELEASE_SIGNING=true`; fail if any
  secret is missing or tag ≠ `v<versionName>`.
- Always stage and upload release APK/AAB + `SHA256SUMS` as an artifact.
- New `release` job (`needs: [verify, device]`, `contents: write`, tags only):
  downloads artifacts, checks `sha256sum -c`, creates the GitHub Release with
  the APK, AAB and checksums, and release notes documenting the new production
  signing key (prerelease-key installs must uninstall; Play App Signing
  installs do not update over Bazaar/Myket builds and vice versa).
- Non-tag builds keep the prerelease fallback and need no secrets.

### 4. Docs and store metadata
- `docs/store/README.md`: key generation/backup (loss = no updates), GitHub
  secrets setup, release steps, per-store manual upload flow, signature caveats.
- `docs/store/listing.md`: fa/en title, short/full descriptions within store
  character limits (Play: 30/80/4000), category, contact, changelog template.
- `docs/store/data-safety.md`: Play Data safety + Myket/Bazaar privacy answers
  (no collection/sharing, microphone processed in memory, network only for
  pinned model downloads, no ads/analytics/accounts).
- `docs/store/privacy-policy.md`: fa + en policy ready to host publicly.
- `docs/store/assets-checklist.md`: icon 512, feature graphic 1024x500,
  screenshot counts/sizes and required scenes per store.
- `scripts/test_store_docs.py`: validates listing length limits and required
  facts/sections in the store docs.
- Update `docs/PLAY_RELEASE.md` (mark as historical v1.3.0 record, link new
  flow) and the README release section.

## Edge cases
- Missing/partial signing env, missing keystore file, wrong keystore (cert
  fingerprint mismatch), tag/version mismatch, prerelease-signed artifact passed
  to release verification → explicit non-zero failure with actionable message.
- Paths with spaces; offline Gradle flag forwarding; env vars already set take
  precedence over `keystore/release.env`.
- Password characters kept alphanumeric in generated creds to stay safe in
  `GITHUB_ENV`/shell.
- Existing prerelease-key installs cannot update over store builds (signature
  mismatch) → called out in release notes and README.
- Play App Signing re-signs with Google's key → Play installs and
  Bazaar/Myket APK installs do not update over each other → documented.

## Acceptance checks
- [ ] `./gradlew :app:assembleRelease :app:bundleRelease` without signing env
      still succeeds and passes `scripts/verify-apk.sh`.
- [ ] `scripts/build-release.sh` with the production key produces
      `dist/orb-voice-v1.3.0.apk`, `.aab`, `SHA256SUMS`;
      `sha256sum -c dist/SHA256SUMS` passes; APK cert SHA-256 equals
      `scripts/release-cert.sha256`; AAB passes `jarsigner -verify` + cert +
      structure checks; APK passes v1+v2+v3 + 16 KB checks.
- [ ] Negative cases fail fast before Gradle: missing/partial env, missing
      keystore, prerelease keystore, `ORB_REQUIRE_RELEASE_SIGNING=true`.
- [ ] `scripts/verify-release-artifacts.sh` rejects prerelease-signed APK/AAB
      and accepts production-signed ones.
- [ ] `scripts/test_release_scripts.sh` and `scripts/test_store_docs.py` pass.
- [ ] `./gradlew :app:testDebugUnitTest :app:lintDebug` pass.
- [ ] `git check-ignore keystore/orb-release.jks keystore/release.env dist/`
      reports all ignored; `keystore/orb-prerelease.jks` still tracked; secrets
      never appear in `git status` or logs.
- [ ] GitHub Actions secrets set (verified with `gh secret list`, values not
      printed); CI workflow YAML parses and release job is tag-only.
- [ ] `docs/store/*` complete with fa/en copy and lengths within store limits.

## Open questions
- Public URL hosting the privacy policy must be chosen/hosted by the owner
  before submitting store forms; the doc will mark the placeholder URL.

## Verification (2026-12-27)
- `scripts/build-release.sh --offline --console=plain`: **BUILD SUCCESSFUL**,
  production certificate `16de3a4a...d9f7ca` verified on both artifacts, staged
  `orb-voice-v1.3.0.apk` (12,586,419 bytes) and `orb-voice-v1.3.0.aab`
  (14,884,925 bytes), `sha256sum -c SHA256SUMS` passed. (`dist/` was removed
  afterwards because the local working tree also contains unrelated uncommitted
  work; rebuild from the release commit/tag.)
- Fallback build without signing env: **BUILD SUCCESSFUL**, prerelease cert
  `c09650...0a07a`, rejected by `scripts/verify-release-artifacts.sh`
  ("APK is not signed with the production key").
- Gradle fail-fast checks: `ORB_REQUIRE_RELEASE_SIGNING=true` without env,
  partial env, and missing keystore path each failed at configuration time with
  the expected message before any task ran.
- `scripts/test_release_scripts.sh`: all checks passed (version parser,
  missing/partial env, missing keystore, prerelease keystore rejected, env file
  loading/precedence, malformed cert file, artifact fixture accepted/rejected
  by cert fingerprint).
- `python3 scripts/test_store_docs.py`: all checks passed (listing lengths
  27/63/2087, 25/65/2015, 25/65/966; privacy, data-safety, assets, README and
  no-leak checks).
- `./gradlew :app:testDebugUnitTest :app:lintDebug --offline
  --console=plain`: **BUILD SUCCESSFUL** (16s).
- `.github/workflows/ci.yml` parsed as YAML; jobs `verify`, `device`, `release`
  present; `release` is tag-only with `contents: write`.
- `git check-ignore` confirms `keystore/orb-release.jks`, `keystore/release.env`
  and `dist/` are ignored; `keystore/orb-prerelease.jks` remains tracked.
- GitHub Actions secrets configured on `coding-parsa/orb-voice`:
  `ORB_RELEASE_KEYSTORE_BASE64`, `ORB_RELEASE_STORE_PASSWORD`,
  `ORB_RELEASE_KEY_ALIAS`, `ORB_RELEASE_KEY_PASSWORD` (values not printed).
