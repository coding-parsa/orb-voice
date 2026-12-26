#!/usr/bin/env bash
# Static verification of Orb v0.2.0 APKs (debug or release) against docs/specs/orb-v0.2.md.
# Checks badging, permissions, dual-ABI 16 KB-aligned native libraries, absence of
# bundled models, bundled license texts, ZIP alignment and v1+v2+v3 signatures.
#
# Usage: scripts/verify-apk.sh [path/to/app-debug.apk]
# Env: ANDROID_HOME / ANDROID_SDK_ROOT (default ~/Android/Sdk), ORB_AAPT2 override
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
AAPT2="${ORB_AAPT2:-$SDK/build-tools/36.0.0/aapt2}"
VERSION_LINE="$("$ROOT/scripts/release-version.sh")"
read -r EXPECTED_VERSION_NAME EXPECTED_VERSION_CODE <<<"$VERSION_LINE"
PKG="io.github.codingparsa.orb.debug"

if [ ! -f "$APK" ]; then
    echo "FAIL: APK not found: $APK" >&2
    exit 1
fi
if [ ! -x "$AAPT2" ]; then
    echo "FAIL: aapt2 not found/executable: $AAPT2 (set ANDROID_HOME or ORB_AAPT2)" >&2
    exit 1
fi

TMP="$(mktemp -d "${TMPDIR:-/tmp}/orb-verify-apk.XXXXXX")"
trap 'rm -rf "$TMP"' EXIT

"$AAPT2" dump badging "$APK" > "$TMP/badging.txt"
"$AAPT2" dump permissions "$APK" > "$TMP/permissions.txt"
"$AAPT2" dump xmltree "$APK" --file AndroidManifest.xml > "$TMP/manifest.txt"

if grep -q "^package: name='io.github.codingparsa.orb.debug' versionCode='${EXPECTED_VERSION_CODE}' versionName='${EXPECTED_VERSION_NAME}-debug'" "$TMP/badging.txt"; then
    PKG="io.github.codingparsa.orb.debug"
    EXPECTED_BADGE_VERSION="${EXPECTED_VERSION_NAME}-debug"
elif grep -q "^package: name='io.github.codingparsa.orb' versionCode='${EXPECTED_VERSION_CODE}' versionName='${EXPECTED_VERSION_NAME}'" "$TMP/badging.txt"; then
    PKG="io.github.codingparsa.orb"
    EXPECTED_BADGE_VERSION="$EXPECTED_VERSION_NAME"
else
    echo "FAIL: unexpected package/version (expected ${EXPECTED_VERSION_NAME} code ${EXPECTED_VERSION_CODE} or debug variant)" >&2
    head -1 "$TMP/badging.txt" >&2
    exit 1
fi
echo "ok: package $PKG, version $EXPECTED_BADGE_VERSION (build $(grep -o "versionName='[^']*'" "$TMP/badging.txt" | head -1)), versionCode $EXPECTED_VERSION_CODE"

grep -q "^minSdkVersion:'26'$" "$TMP/badging.txt" || { echo "FAIL: minSdkVersion is not 26" >&2; exit 1; }
grep -q "^targetSdkVersion:'36'$" "$TMP/badging.txt" || { echo "FAIL: targetSdkVersion is not 36" >&2; exit 1; }
NATIVE_LINE="$(grep '^native-code:' "$TMP/badging.txt" || true)"
grep -q "'arm64-v8a'" <<<"$NATIVE_LINE" && grep -q "'armeabi-v7a'" <<<"$NATIVE_LINE" \
    || { echo "FAIL: native-code must include arm64-v8a and armeabi-v7a (got: $NATIVE_LINE)" >&2; exit 1; }
grep -q "^launchable-activity: name='io.github.codingparsa.orb.MainActivity'" "$TMP/badging.txt" \
    || { echo "FAIL: MainActivity is not the launcher activity" >&2; exit 1; }
echo "ok: minSdk 26, targetSdk 36, arm64-v8a + armeabi-v7a, launcher MainActivity"

grep -q "android.permission.BIND_INPUT_METHOD" "$TMP/manifest.txt" \
    || { echo "FAIL: OrbImeService lacks BIND_INPUT_METHOD permission" >&2; exit 1; }
grep -q "io.github.codingparsa.orb.ime.OrbImeService" "$TMP/manifest.txt" \
    || { echo "FAIL: OrbImeService missing from manifest" >&2; exit 1; }
if grep -Eq "BIND_ACCESSIBILITY_SERVICE|ACCESSIBILITY_SERVICE|SYSTEM_ALERT_WINDOW|BIND_OVERLAY|BIND_NOTIFICATION_LISTENER_SERVICE|QUERY_ALL_PACKAGES" "$TMP/manifest.txt"; then
    echo "FAIL: manifest requests an accessibility, overlay or broad-visibility capability" >&2
    exit 1
fi
grep -q "allowBackup(0x01010280)=false" "$TMP/manifest.txt" || { echo "FAIL: allowBackup should be false" >&2; exit 1; }
grep -q "usesCleartextTraffic(0x010104ec)=false" "$TMP/manifest.txt" || { echo "FAIL: usesCleartextTraffic should be false" >&2; exit 1; }
echo "ok: IME service bound with BIND_INPUT_METHOD; no accessibility/overlay/broad-visibility; cleartext off; backup off"

python3 - "$TMP/permissions.txt" "$PKG" <<'PY'
import re, sys
from pathlib import Path

text, pkg = Path(sys.argv[1]).read_text(encoding="utf-8"), sys.argv[2]
got = re.findall(r"^uses-permission: name='([^']+)'", text, flags=re.M)
required = {
    "android.permission.RECORD_AUDIO",
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
}
allowed = required | {f"{pkg}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}  # injected by AndroidX core
unexpected = sorted(set(got) - allowed)
if unexpected:
    sys.exit(f"FAIL: unexpected permissions: {unexpected}")
missing = sorted(required - set(got))
if missing:
    sys.exit(f"FAIL: missing expected permissions: {missing}")
print("ok: permissions limited to RECORD_AUDIO, INTERNET, ACCESS_NETWORK_STATE (+ AndroidX internal receiver permission)")
PY

# Source manifest must declare exactly the three user-facing permissions.
SRC_PERMS="$(grep -c '<uses-permission' "$ROOT/app/src/main/AndroidManifest.xml")"
if [ "$SRC_PERMS" != "3" ]; then
    echo "FAIL: source AndroidManifest.xml declares $SRC_PERMS uses-permission entries (expected 3)" >&2
    exit 1
fi

python3 - "$APK" <<'PY'
import sys, zipfile
from pathlib import Path

apk = Path(sys.argv[1])
size = apk.stat().st_size
if size > 40 * 1024 * 1024:
    sys.exit(f"FAIL: APK is {size} bytes; expected under 40 MiB with no bundled models")

with zipfile.ZipFile(apk) as z:
    names = z.namelist()

libs = [n for n in names if n.startswith("lib/")]
expected_abis = ("arm64-v8a", "armeabi-v7a")
for abi in expected_abis:
    jar = f"lib/{abi}/liborb_tinyasr_jni.so"
    if jar not in libs:
        sys.exit(f"FAIL: {jar} is missing")
other_abis = [n for n in libs if not any(n.startswith(f"lib/{abi}/") for abi in expected_abis)]
if other_abis:
    sys.exit(f"FAIL: native libraries outside {expected_abis}: {other_abis}")

if "assets/catalog.json" not in names:
    sys.exit("FAIL: assets/catalog.json is missing")

assets = sorted(n for n in names if n.startswith("assets/"))
required_assets = {
    "assets/catalog.json",
    "assets/keyboard/emoji.json",
    "assets/keyboard/cjk_zh.json",
    "assets/keyboard/cjk_ja.json",
    "assets/keyboard/voice_hints.txt",
}
missing_assets = sorted(required_assets - set(assets))
if missing_assets:
    sys.exit(f"FAIL: missing bundled keyboard/catalog assets: {missing_assets}")
dicts = [n for n in assets if n.startswith("assets/keyboard/dicts/") and n.endswith(".json")]
if len(dicts) != 71:
    sys.exit(f"FAIL: expected 71 offline keyboard dictionaries, found {len(dicts)}")
quotes = [n for n in assets if n.startswith("assets/keyboard/quotes/") and n.endswith(".txt")]
if len(quotes) != 72 or "assets/keyboard/quotes/en.txt" not in quotes or "assets/keyboard/quotes/fa.txt" not in quotes:
    sys.exit(f"FAIL: expected 72 per-language quote decks, found {len(quotes)}: {quotes}")
# AGP includes the (empty/default) baseline profile in release builds.
profile_assets = {"assets/dexopt/baseline.prof", "assets/dexopt/baseline.profm"}
unexpected_assets = sorted(set(assets) - required_assets - set(dicts) - set(quotes) - profile_assets)
if unexpected_assets:
    sys.exit(f"FAIL: unexpected bundled assets: {unexpected_assets}")

model_like = [
    n for n in names
    if n.lower().endswith((".tzf", ".onnx", ".gz", ".part", ".tmp"))
]
if model_like:
    sys.exit(f"FAIL: model/archive-like entries bundled in APK: {model_like}")

raw_required = ("res/raw/gpl_3_0.txt", "res/raw/notices.txt", "res/raw/ofl_outfit.txt")
if not all(r in names for r in raw_required):
    # Release resource optimization shortens res paths; verify the three license/notice
    # text resources are still bundled by count and combined uncompressed size.
    txts = [n for n in names if n.startswith("res/") and n.endswith(".txt")]
    total_txt = sum(z.getinfo(n).file_size for n in txts)
    if len(txts) < 3 or total_txt < 40000:
        sys.exit(f"FAIL: bundled license/notice resources missing or truncated (txts={txts}, bytes={total_txt})")

print(f"ok: APK {size} bytes; arm64-v8a + armeabi-v7a liborb_tinyasr_jni.so; catalog.json + 71 offline dictionaries + emoji/CJK data present; no models/archives; license texts bundled")
PY

python3 "$ROOT/scripts/check_apk_16k.py" "$APK"

TOOLS_DIR="$(cd "$(dirname "$AAPT2")" && pwd)"
ZIPALIGN="${ORB_ZIPALIGN:-$TOOLS_DIR/zipalign}"
APKSIGNER="${ORB_APKSIGNER:-$TOOLS_DIR/apksigner}"
if [ -x "$ZIPALIGN" ]; then
    "$ZIPALIGN" -c -P 16 4 "$APK" > "$TMP/zipalign.txt" \
        || { echo "FAIL: zipalign -c -P 16 4 failed" >&2; cat "$TMP/zipalign.txt" >&2; exit 1; }
    echo "ok: zipalign -c -P 16 4 verified"
fi
if [ -x "$APKSIGNER" ]; then
    # apksigner skips v1 verification when the manifest minSdk >= 24 (v2/v3 suffice
    # on those platforms), so lower the verification floor to 23 to force the JAR
    # (v1) signature to be checked as well.
    "$APKSIGNER" verify --verbose --min-sdk-version 23 "$APK" > "$TMP/apksigner.txt" 2>&1 \
        || { echo "FAIL: apksigner verify failed" >&2; cat "$TMP/apksigner.txt" >&2; exit 1; }
    grep -q "Verified using v1 scheme (JAR signing): true" "$TMP/apksigner.txt" \
        || { echo "FAIL: APK lacks a v1 (JAR) signature" >&2; cat "$TMP/apksigner.txt" >&2; exit 1; }
    grep -q "Verified using v2 scheme (APK Signature Scheme v2): true" "$TMP/apksigner.txt" \
        || { echo "FAIL: APK lacks a v2 signature" >&2; cat "$TMP/apksigner.txt" >&2; exit 1; }
    grep -q "Verified using v3 scheme (APK Signature Scheme v3): true" "$TMP/apksigner.txt" \
        || { echo "FAIL: APK lacks a v3 signature" >&2; cat "$TMP/apksigner.txt" >&2; exit 1; }
    echo "ok: apksigner verify: v1 + v2 + v3 verified"
fi

echo "APK static checks passed: $APK"
