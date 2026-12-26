#!/usr/bin/env bash
# Build, verify and stage production-signed store artifacts:
#   dist/orb-voice-v<versionName>.apk  (Bazaar + Myket)
#   dist/orb-voice-v<versionName>.aab  (Google Play)
#   dist/SHA256SUMS
#
# Usage: scripts/build-release.sh [extra gradle args, e.g. --offline]
# Env: ORB_RELEASE_STORE_FILE, ORB_RELEASE_STORE_PASSWORD,
#      ORB_RELEASE_KEY_ALIAS, ORB_RELEASE_KEY_PASSWORD
#      ORB_RELEASE_ENV_FILE (default keystore/release.env; fills only unset vars)
#      ORB_RELEASE_CERT_FILE (default scripts/release-cert.sha256)
#      ORB_GRADLE_BIN, ORB_DIST_DIR (test overrides)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
fail() { echo "FAIL: $*" >&2; exit 1; }

ENV_FILE="${ORB_RELEASE_ENV_FILE:-$ROOT/keystore/release.env}"
if [ -f "$ENV_FILE" ]; then
    while IFS= read -r line || [ -n "$line" ]; do
        line="${line%$'\r'}"
        case "$line" in ''|'#'*) continue ;; esac
        key="${line%%=*}"
        value="${line#*=}"
        case "$key" in
            ORB_RELEASE_STORE_FILE|ORB_RELEASE_STORE_PASSWORD|ORB_RELEASE_KEY_ALIAS|ORB_RELEASE_KEY_PASSWORD)
                if [ -z "${!key:-}" ]; then
                    export "$key=$value"
                fi
                ;;
        esac
    done < "$ENV_FILE"
fi

missing=()
for key in ORB_RELEASE_STORE_FILE ORB_RELEASE_STORE_PASSWORD ORB_RELEASE_KEY_ALIAS ORB_RELEASE_KEY_PASSWORD; do
    [ -n "${!key:-}" ] || missing+=("$key")
done
if [ "${#missing[@]}" -gt 0 ]; then
    fail "missing production release signing env: ${missing[*]} (set them or create $ENV_FILE; see docs/store/README.md)"
fi

STORE_PATH="$ORB_RELEASE_STORE_FILE"
case "$STORE_PATH" in
    /*) ;;
    *) STORE_PATH="$ROOT/$STORE_PATH" ;;
esac
[ -f "$STORE_PATH" ] || fail "ORB_RELEASE_STORE_FILE does not exist: $STORE_PATH"
export ORB_RELEASE_STORE_FILE="$STORE_PATH"

CERT_FILE="${ORB_RELEASE_CERT_FILE:-$ROOT/scripts/release-cert.sha256}"
[ -f "$CERT_FILE" ] || fail "release cert fingerprint file not found: $CERT_FILE"
EXPECTED_CERT="$(tr -d '[:space:]' < "$CERT_FILE" | tr 'A-F' 'a-f')"
[[ "$EXPECTED_CERT" =~ ^[0-9a-f]{64}$ ]] || fail "production cert fingerprint file is not a 64-char SHA-256 hex value: $CERT_FILE"
ACTUAL_CERT="$(keytool -list -v -keystore "$STORE_PATH" -storepass "$ORB_RELEASE_STORE_PASSWORD" \
    -alias "$ORB_RELEASE_KEY_ALIAS" 2>/dev/null \
    | sed -nE 's/^[[:space:]]*SHA256:[[:space:]]*([0-9A-Fa-f:]+).*/\1/p' | head -1 | tr -d ':' | tr 'A-F' 'a-f')"
if [ -z "$ACTUAL_CERT" ]; then
    fail "cannot read alias '$ORB_RELEASE_KEY_ALIAS' from keystore $STORE_PATH (wrong password, alias, or keystore?)"
fi
if [ "$ACTUAL_CERT" != "$EXPECTED_CERT" ]; then
    fail "keystore cert $ACTUAL_CERT does not match production fingerprint $EXPECTED_CERT (refusing to build store artifacts)"
fi
echo "ok: production signing key verified ($ACTUAL_CERT)"

VERSION_LINE="$("$ROOT/scripts/release-version.sh")"
read -r VERSION_NAME VERSION_CODE <<<"$VERSION_LINE"
echo "Building Orb v$VERSION_NAME (versionCode $VERSION_CODE) with production signing"

GRADLE_BIN="${ORB_GRADLE_BIN:-$ROOT/gradlew}"
[ -x "$GRADLE_BIN" ] || fail "gradle wrapper not found/executable: $GRADLE_BIN"
export ORB_REQUIRE_RELEASE_SIGNING=true
"$GRADLE_BIN" :app:assembleRelease :app:bundleRelease "$@"

APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
AAB="$ROOT/app/build/outputs/bundle/release/app-release.aab"
[ -f "$APK" ] || fail "release APK not found after build: $APK"
[ -f "$AAB" ] || fail "release AAB not found after build: $AAB"

ORB_RELEASE_CERT_FILE="$CERT_FILE" "$ROOT/scripts/verify-release-artifacts.sh" "$APK" "$AAB"

STAGE_DIR="${ORB_DIST_DIR:-$ROOT/dist}"
mkdir -p "$STAGE_DIR"
APK_OUT="$STAGE_DIR/orb-voice-v${VERSION_NAME}.apk"
AAB_OUT="$STAGE_DIR/orb-voice-v${VERSION_NAME}.aab"
cp -f "$APK" "$APK_OUT"
cp -f "$AAB" "$AAB_OUT"
(
    cd "$STAGE_DIR"
    sha256sum "$(basename "$APK_OUT")" "$(basename "$AAB_OUT")" > SHA256SUMS
    sha256sum -c SHA256SUMS
)
echo "Staged store artifacts in $STAGE_DIR:"
ls -l "$APK_OUT" "$AAB_OUT" "$STAGE_DIR/SHA256SUMS"
cat "$STAGE_DIR/SHA256SUMS"
