#!/usr/bin/env bash
# Verify production-signed store artifacts: APK (Bazaar/Myket) + AAB (Google Play).
# Checks the production certificate fingerprint, AAB JAR signature/structure, and
# delegates full APK checks (version, permissions, ABIs, 16 KB alignment, v1+v2+v3)
# to scripts/verify-apk.sh.
#
# Usage: scripts/verify-release-artifacts.sh <app-release.apk> <app-release.aab>
# Env: ANDROID_HOME / ANDROID_SDK_ROOT, ORB_APKSIGNER, ORB_AAPT2,
#      ORB_RELEASE_CERT_FILE (default scripts/release-cert.sha256)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:-}"
AAB="${2:-}"
fail() { echo "FAIL: $*" >&2; exit 1; }

if [ -z "$APK" ] || [ -z "$AAB" ]; then
    fail "usage: scripts/verify-release-artifacts.sh <app-release.apk> <app-release.aab>"
fi
[ -f "$APK" ] || fail "APK not found: $APK"
[ -f "$AAB" ] || fail "AAB not found: $AAB"

CERT_FILE="${ORB_RELEASE_CERT_FILE:-$ROOT/scripts/release-cert.sha256}"
[ -f "$CERT_FILE" ] || fail "release cert fingerprint file not found: $CERT_FILE"
EXPECTED_CERT="$(tr -d '[:space:]' < "$CERT_FILE" | tr 'A-F' 'a-f')"
[[ "$EXPECTED_CERT" =~ ^[0-9a-f]{64}$ ]] || fail "production cert fingerprint file is not a 64-char SHA-256 hex value: $CERT_FILE"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
APKSIGNER="${ORB_APKSIGNER:-$SDK/build-tools/36.0.0/apksigner}"
[ -x "$APKSIGNER" ] || fail "apksigner not found/executable: $APKSIGNER (set ANDROID_HOME or ORB_APKSIGNER)"
command -v jarsigner >/dev/null 2>&1 || fail "jarsigner not found on PATH (install a JDK)"
command -v keytool >/dev/null 2>&1 || fail "keytool not found on PATH (install a JDK)"

TMP="$(mktemp -d "${TMPDIR:-/tmp}/orb-verify-release.XXXXXX")"
trap 'rm -rf "$TMP"' EXIT

# --- APK (Bazaar / Myket) ---
"$APKSIGNER" verify --print-certs "$APK" > "$TMP/apk-certs.txt" 2>&1 \
    || { cat "$TMP/apk-certs.txt" >&2; fail "apksigner verify failed for $APK"; }
APK_CERT="$(sed -nE 's/^Signer #1 certificate SHA-256 digest:[[:space:]]*([0-9a-fA-F]+).*/\1/p' "$TMP/apk-certs.txt" | head -1 | tr 'A-F' 'a-f')"
[ -n "$APK_CERT" ] || fail "could not read APK signer certificate SHA-256"
if [ "$APK_CERT" != "$EXPECTED_CERT" ]; then
    fail "APK is not signed with the production key (got $APK_CERT, expected $EXPECTED_CERT)"
fi
echo "ok: APK signed with production certificate $APK_CERT"
"$ROOT/scripts/verify-apk.sh" "$APK"

# --- AAB (Google Play) ---
# Note: jarsigner -strict rejects AGP-signed AABs with a benign JarInputStream
# warning, so verify the JAR signature normally and check the cert fingerprint
# and bundle contents explicitly.
if ! jarsigner -verify "$AAB" > "$TMP/aab-jarsigner.txt" 2>&1; then
    cat "$TMP/aab-jarsigner.txt" >&2
    fail "jarsigner -verify failed for $AAB"
fi
grep -q '^jar verified\.$' "$TMP/aab-jarsigner.txt" \
    || { cat "$TMP/aab-jarsigner.txt" >&2; fail "jarsigner did not report 'jar verified.'"; }
AAB_CERT="$(keytool -printcert -jarfile "$AAB" 2>/dev/null \
    | sed -nE 's/^[[:space:]]*SHA256:[[:space:]]*([0-9A-Fa-f:]+).*/\1/p' | head -1 | tr -d ':' | tr 'A-F' 'a-f')"
[ -n "$AAB_CERT" ] || fail "could not read AAB signer certificate SHA-256"
if [ "$AAB_CERT" != "$EXPECTED_CERT" ]; then
    fail "AAB is not signed with the production key (got $AAB_CERT, expected $EXPECTED_CERT)"
fi
echo "ok: AAB JAR signature verified with production certificate $AAB_CERT"

python3 - "$AAB" <<'PY'
import sys
import zipfile

path = sys.argv[1]
with zipfile.ZipFile(path) as z:
    bad = z.testzip()
    if bad is not None:
        sys.exit(f"FAIL: AAB has corrupt ZIP entry: {bad}")
    names = set(z.namelist())

required = {"base/manifest/AndroidManifest.xml", "BundleConfig.pb"}
missing = sorted(required - names)
if missing:
    sys.exit(f"FAIL: AAB missing required entries: {missing}")
dex = sorted(n for n in names if n.startswith("base/dex/") and n.endswith(".dex"))
if not dex:
    sys.exit("FAIL: AAB has no base/dex/*.dex entries")
print(f"ok: AAB structure valid ({len(dex)} dex files, base manifest, BundleConfig.pb)")
PY

echo "Release artifact checks passed: APK=$APK AAB=$AAB"
