#!/usr/bin/env bash
# Print "<versionName> <versionCode>" parsed from app/build.gradle.kts.
# Env: ORB_BUILD_GRADLE overrides the build file path (tests only).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLE_FILE="${ORB_BUILD_GRADLE:-$ROOT/app/build.gradle.kts}"

fail() { echo "FAIL: $*" >&2; exit 1; }

[ -f "$GRADLE_FILE" ] || fail "build file not found: $GRADLE_FILE"

names="$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)"[[:space:]]*$/\1/p' "$GRADLE_FILE")"
codes="$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+)[[:space:]]*$/\1/p' "$GRADLE_FILE")"

name_count="$(printf '%s\n' "$names" | grep -c . || true)"
code_count="$(printf '%s\n' "$codes" | grep -c . || true)"
[ "$name_count" -eq 1 ] || fail "expected exactly one versionName in $GRADLE_FILE, found $name_count"
[ "$code_count" -eq 1 ] || fail "expected exactly one versionCode in $GRADLE_FILE, found $code_count"

VERSION_NAME="$(printf '%s' "$names" | tr -d '\r\n')"
VERSION_CODE="$(printf '%s' "$codes" | tr -d '\r\n')"

[[ "$VERSION_NAME" =~ ^[0-9]+(\.[0-9]+){1,3}(-[A-Za-z0-9.]+)?$ ]] \
    || fail "invalid versionName: '$VERSION_NAME'"
[ "$VERSION_CODE" -ge 1 ] || fail "versionCode must be >= 1 (got $VERSION_CODE)"
# Google Play rejects versionCode above 2100000000.
[ "$VERSION_CODE" -le 2100000000 ] || fail "versionCode exceeds Play maximum 2100000000 (got $VERSION_CODE)"

printf '%s %s\n' "$VERSION_NAME" "$VERSION_CODE"
