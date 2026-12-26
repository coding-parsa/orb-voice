#!/usr/bin/env bash
# Fast tests for the release helper scripts (version parsing, fail-fast signing
# validation, production-cert enforcement). Does not invoke Gradle.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TMP="$(mktemp -d "${TMPDIR:-/tmp}/orb-release-tests.XXXXXX")"
trap 'rm -rf "$TMP"' EXIT
fail() { echo "FAIL: $*" >&2; exit 1; }
pass() { echo "ok: $*"; }

# --- 1. release-version.sh ---
write_gradle() { printf '%s\n' "$1" > "$TMP/build.gradle.kts"; }

write_gradle 'android {
    defaultConfig {
        versionCode = 123
        versionName = "9.8.7"
    }
}'
out="$(ORB_BUILD_GRADLE="$TMP/build.gradle.kts" "$ROOT/scripts/release-version.sh")"
[ "$out" = "9.8.7 123" ] || fail "version parse got: $out"
pass "valid version parsed ($out)"

expect_version_fail() {
    local label="$1" content="$2" pattern="$3"
    write_gradle "$content"
    if ORB_BUILD_GRADLE="$TMP/build.gradle.kts" "$ROOT/scripts/release-version.sh" >"$TMP/v.out" 2>"$TMP/v.err"; then
        fail "version parser accepted $label"
    fi
    grep -q "$pattern" "$TMP/v.err" || { cat "$TMP/v.err" >&2; fail "unexpected parser error for $label"; }
    pass "rejected $label"
}

expect_version_fail "missing versionName" 'android { defaultConfig { versionCode = 5 } }' "versionName"
expect_version_fail "duplicate versionCode" 'versionCode = 5
versionCode = 6
versionName = "1.0.0"' "versionCode"
expect_version_fail "bad versionName" 'versionCode = 5
versionName = "v1"' "invalid versionName"
expect_version_fail "zero versionCode" 'versionCode = 0
versionName = "1.0.0"' "versionCode"
expect_version_fail "huge versionCode" 'versionCode = 2100000001
versionName = "1.0.0"' "exceeds Play maximum"

# --- 2. build-release.sh fails fast before Gradle ---
run_build() {
    # Always run with a clean signing env, an empty env file path by default,
    # a non-existent Gradle binary and a temp dist dir.
    env \
        -u ORB_RELEASE_STORE_FILE -u ORB_RELEASE_STORE_PASSWORD \
        -u ORB_RELEASE_KEY_ALIAS -u ORB_RELEASE_KEY_PASSWORD \
        -u ORB_RELEASE_ENV_FILE \
        ORB_GRADLE_BIN="$TMP/no-gradle" \
        ORB_DIST_DIR="$TMP/dist" \
        "$@" \
        "$ROOT/scripts/build-release.sh"
}

expect_build_fail() {
    local label="$1" pattern="$2"
    shift 2
    if run_build "$@" >"$TMP/b.out" 2>"$TMP/b.err"; then
        fail "build-release accepted $label"
    fi
    grep -q "$pattern" "$TMP/b.err" || { cat "$TMP/b.err" >&2; fail "unexpected build-release error for $label"; }
    pass "rejected $label"
}

expect_build_fail "missing signing env" "missing production release signing env" \
    ORB_RELEASE_ENV_FILE="$TMP/absent.env"

expect_build_fail "partial signing env" "missing production release signing env" \
    ORB_RELEASE_ENV_FILE="$TMP/absent.env" ORB_RELEASE_STORE_FILE=keystore/orb-release.jks

expect_build_fail "missing keystore file" "does not exist" \
    ORB_RELEASE_ENV_FILE="$TMP/absent.env" \
    ORB_RELEASE_STORE_FILE="$TMP/no-such.jks" \
    ORB_RELEASE_STORE_PASSWORD=x \
    ORB_RELEASE_KEY_ALIAS=orb-release \
    ORB_RELEASE_KEY_PASSWORD=x

expect_build_fail "prerelease keystore as production" "does not match production fingerprint" \
    ORB_RELEASE_ENV_FILE="$TMP/absent.env" \
    ORB_RELEASE_STORE_FILE="$ROOT/keystore/orb-prerelease.jks" \
    ORB_RELEASE_STORE_PASSWORD=orbprerelease \
    ORB_RELEASE_KEY_ALIAS=orb \
    ORB_RELEASE_KEY_PASSWORD=orbprerelease

cat > "$TMP/wrong.env" <<EOF
# test env file
ORB_RELEASE_STORE_FILE=keystore/orb-prerelease.jks
ORB_RELEASE_STORE_PASSWORD=orbprerelease
ORB_RELEASE_KEY_ALIAS=orb
ORB_RELEASE_KEY_PASSWORD=orbprerelease
EOF
expect_build_fail "env file with prerelease keystore" "does not match production fingerprint" \
    ORB_RELEASE_ENV_FILE="$TMP/wrong.env"

expect_build_fail "env vars override env file" "does not exist" \
    ORB_RELEASE_ENV_FILE="$TMP/wrong.env" ORB_RELEASE_STORE_FILE="$TMP/override.jks"

expect_build_fail "missing cert fingerprint file" "fingerprint file not found" \
    ORB_RELEASE_ENV_FILE="$TMP/wrong.env" ORB_RELEASE_CERT_FILE="$TMP/no-cert.txt"

printf 'not-a-fingerprint\n' > "$TMP/bad-cert.txt"
expect_build_fail "malformed cert fingerprint file" "not a 64-char SHA-256" \
    ORB_RELEASE_ENV_FILE="$TMP/wrong.env" ORB_RELEASE_CERT_FILE="$TMP/bad-cert.txt"

# --- 3. verify-release-artifacts.sh rejects wrong cert / bad args ---
if "$ROOT/scripts/verify-release-artifacts.sh" >"$TMP/va.out" 2>"$TMP/va.err"; then
    fail "verify-release-artifacts accepted missing args"
fi
grep -q "usage:" "$TMP/va.err" || { cat "$TMP/va.err" >&2; fail "missing usage error"; }
pass "verify-release-artifacts rejects missing args"

APK_FIXTURE="$ROOT/app/build/outputs/apk/release/app-release.apk"
AAB_FIXTURE="$ROOT/app/build/outputs/bundle/release/app-release.aab"
if [ -f "$APK_FIXTURE" ] && [ -f "$AAB_FIXTURE" ]; then
    SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
    APKSIGNER="${ORB_APKSIGNER:-$SDK/build-tools/36.0.0/apksigner}"
    if [ -x "$APKSIGNER" ]; then
        fixture_cert="$("$APKSIGNER" verify --print-certs "$APK_FIXTURE" 2>/dev/null \
            | sed -nE 's/^Signer #1 certificate SHA-256 digest:[[:space:]]*([0-9a-fA-F]+).*/\1/p' | head -1 | tr 'A-F' 'a-f')"
        expected_cert="$(tr -d '[:space:]' < "$ROOT/scripts/release-cert.sha256" | tr 'A-F' 'a-f')"
        if [ "$fixture_cert" = "$expected_cert" ]; then
            "$ROOT/scripts/verify-release-artifacts.sh" "$APK_FIXTURE" "$AAB_FIXTURE" >/dev/null
            pass "current release artifacts accepted as production-signed"
            # Valid production artifacts must still fail against a different expected cert.
            printf '%064d\n' 0 > "$TMP/other-cert.txt"
            if ORB_RELEASE_CERT_FILE="$TMP/other-cert.txt" "$ROOT/scripts/verify-release-artifacts.sh" \
                "$APK_FIXTURE" "$AAB_FIXTURE" >"$TMP/va.out" 2>"$TMP/va.err"; then
                fail "verify-release-artifacts accepted production artifacts against wrong cert"
            fi
            grep -q "not signed with the production key" "$TMP/va.err" \
                || { cat "$TMP/va.err" >&2; fail "unexpected wrong-cert rejection"; }
            pass "valid artifacts rejected against wrong expected cert"
        elif [ -n "$fixture_cert" ]; then
            if "$ROOT/scripts/verify-release-artifacts.sh" "$APK_FIXTURE" "$AAB_FIXTURE" >"$TMP/va.out" 2>"$TMP/va.err"; then
                fail "verify-release-artifacts accepted non-production release artifacts"
            fi
            grep -q "not signed with the production key" "$TMP/va.err" \
                || { cat "$TMP/va.err" >&2; fail "unexpected non-production rejection"; }
            pass "non-production (prerelease-signed) artifacts rejected"
        else
            echo "skip: could not read fixture cert"
        fi
    else
        echo "skip: apksigner not found for artifact fixture test"
    fi
else
    echo "skip: no built release APK/AAB fixture for cert rejection test"
fi

echo "All release script tests passed"
