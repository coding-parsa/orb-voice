#!/usr/bin/env bash
# Builds TinyASR's C static libraries from the pinned upstream commit and places
# them where CMake expects them. Usage:
#   scripts/build-native.sh                 # arm64-v8a + armeabi-v7a Android libraries
#   scripts/build-native.sh --host          # ...and the host x86_64 test library too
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

TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
if [ ! -x "$TOOLCHAIN/aarch64-linux-android26-clang" ] || [ ! -x "$TOOLCHAIN/armv7a-linux-androideabi26-clang" ]; then
    echo "Android NDK r27 not found at $NDK (set ANDROID_NDK_HOME)" >&2
    exit 1
fi

require_rust_target() {
    local target="$1"
    if ! ls "$(rustc --print target-libdir --target "$target")"/libstd-*.rlib >/dev/null 2>&1; then
        echo "Rust target $target is not installed." >&2
        echo "Install it with: rustup target add $target" >&2
        exit 1
    fi
}

export CARGO_TARGET_DIR="${ORB_CARGO_TARGET_DIR:-$ROOT/third_party/tinyasr-target}"

build_android() {
    local rust_target="$1" abi="$2" linker="$3" env_suffix="$4"
    require_rust_target "$rust_target"
    export "CARGO_TARGET_${env_suffix}_LINKER=$TOOLCHAIN/$linker"
    export "CARGO_TARGET_${env_suffix}_AR=$TOOLCHAIN/llvm-ar"
    if [ "$rust_target" = "armv7-linux-androideabi" ]; then
        # Rust's baseline armv7 Android target omits NEON, but TinyASR's ARM kernels use
        # NEON unconditionally. NDK r27 also defaults armeabi-v7a to NEON.
        export "CARGO_TARGET_${env_suffix}_RUSTFLAGS=${RUSTFLAGS:-} -C target-feature=+neon"
    fi
    echo "Building tinyasr (c-api) for $rust_target…"
    (cd "$UPSTREAM" && cargo build --release --features c-api --target "$rust_target")
    mkdir -p "$ROOT/app/src/main/cpp/prebuilt/$abi"
    cp "$CARGO_TARGET_DIR/$rust_target/release/libtinyasr.a" \
       "$ROOT/app/src/main/cpp/prebuilt/$abi/libtinyasr.a"
    ls -lh "$ROOT/app/src/main/cpp/prebuilt/$abi/libtinyasr.a"
}

build_android aarch64-linux-android arm64-v8a aarch64-linux-android26-clang AARCH64_LINUX_ANDROID
build_android armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi26-clang ARMV7_LINUX_ANDROIDEABI

cp "$UPSTREAM/include/tinyasr.h" "$ROOT/app/src/main/cpp/tinyasr.h"

if [ "$HOST" = "1" ]; then
    echo "Building tinyasr (c-api) for the host…"
    (cd "$UPSTREAM" && cargo build --release --features c-api)
    mkdir -p "$ROOT/.host-build"
    cp "$CARGO_TARGET_DIR/release/libtinyasr.a" "$ROOT/.host-build/libtinyasr.a"
    ls -lh "$ROOT/.host-build/libtinyasr.a"
fi
