#!/usr/bin/env bash
# Builds TinyASR's C static library from the pinned upstream commit and places
# it where CMake expects it. Usage:
#   scripts/build-native.sh                 # arm64-v8a Android library
#   scripts/build-native.sh --host          # host x86_64 test library too
# Environment: ANDROID_NDK_HOME (default ~/Android/Sdk/ndk/27.0.12077973)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMMIT="fcb04d3b46fde69a6f73461a75567f94d613f0f9"
UPSTREAM="${ORB_TINYASR_SRC:-$ROOT/third_party/tinyasr}"
NDK="${ANDROID_NDK_HOME:-$HOME/Android/Sdk/ndk/27.0.12077973}"
HOST=0
[ "${1:-}" = "--host" ] && HOST=1

if [ ! -f "$UPSTREAM/Cargo.toml" ] || [ ! -d "$UPSTREAM/src" ]; then
    echo "Fetching TinyASR source at $COMMIT (source only; models are excluded)…"
    rm -rf "$UPSTREAM"
    mkdir -p "$UPSTREAM"
    git -C "$UPSTREAM" init -q
    git -C "$UPSTREAM" remote add origin https://github.com/dkaraush/tinyasr.git
    git -C "$UPSTREAM" config core.sparseCheckout true
    printf '/Cargo.toml\n/Cargo.lock\n/build.rs\n/src/\n/include/\n' > "$UPSTREAM/.git/info/sparse-checkout"
    git -C "$UPSTREAM" fetch --depth=1 --filter=blob:none origin "$COMMIT"
    git -C "$UPSTREAM" checkout -q FETCH_HEAD
fi
ACTUAL="$(git -C "$UPSTREAM" rev-parse HEAD)"
if [ "$ACTUAL" != "$COMMIT" ]; then
    echo "TinyASR checkout is $ACTUAL but this build is pinned to $COMMIT" >&2
    exit 1
fi

if [ ! -x "$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang" ]; then
    echo "Android NDK r27 not found at $NDK (set ANDROID_NDK_HOME)" >&2
    exit 1
fi

if ! ls "$(rustc --print target-libdir --target aarch64-linux-android)"/libstd-*.rlib >/dev/null 2>&1; then
    echo "Rust target aarch64-linux-android is not installed." >&2
    echo "Install it with: rustup target add aarch64-linux-android" >&2
    exit 1
fi

export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_AR="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-ar"
export CARGO_TARGET_DIR="${ORB_CARGO_TARGET_DIR:-$ROOT/third_party/tinyasr-target}"

echo "Building tinyasr (c-api) for aarch64-linux-android…"
(cd "$UPSTREAM" && cargo build --release --features c-api --target aarch64-linux-android)

mkdir -p "$ROOT/app/src/main/cpp/prebuilt/arm64-v8a"
cp "$CARGO_TARGET_DIR/aarch64-linux-android/release/libtinyasr.a" \
   "$ROOT/app/src/main/cpp/prebuilt/arm64-v8a/libtinyasr.a"
cp "$UPSTREAM/include/tinyasr.h" "$ROOT/app/src/main/cpp/tinyasr.h"
ls -lh "$ROOT/app/src/main/cpp/prebuilt/arm64-v8a/libtinyasr.a"

if [ "$HOST" = "1" ]; then
    echo "Building tinyasr (c-api) for the host…"
    (cd "$UPSTREAM" && cargo build --release --features c-api)
    mkdir -p "$ROOT/.host-build"
    cp "$CARGO_TARGET_DIR/release/libtinyasr.a" "$ROOT/.host-build/libtinyasr.a"
    ls -lh "$ROOT/.host-build/libtinyasr.a"
fi
