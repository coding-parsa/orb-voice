#!/usr/bin/env bash
# Runs the JVM unit tests AND the real native engine host test:
#   - verifies the official TinyASR model/VAD archives against catalog.json
#   - unpacks them into .host-build/test-models/
#   - builds the host JNI bridge (.host-build/liborb_tinyasr_jni.so)
#   - runs ./gradlew :app:testDebugUnitTest with ORB_REQUIRE_NATIVE=true
#
# The model cache (default ~/.cache/orb-build/models) must contain the gzip
# archives named in catalog.json: en-ru-uk.tzf.gz and silero_vad.onnx.gz.
# Override the cache with ORB_MODEL_CACHE=/path/to/dir.
# Extra Gradle flags can be passed as arguments, e.g.:
#   scripts/test-host-engine.sh -PorbGoogleMaven=https://maven.aliyun.com/repository/google
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
CACHE="${ORB_MODEL_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/orb-build/models}"
WORK="$ROOT/.host-build"
TEST_MODELS="$WORK/test-models"
CATALOG="$ROOT/app/src/main/assets/catalog.json"

mkdir -p "$TEST_MODELS"

echo "==> Verifying cached model archives against catalog.json ($CACHE)"
python3 - "$CACHE" "$TEST_MODELS" "$CATALOG" <<'PY'
import gzip, hashlib, json, shutil, sys
from pathlib import Path

cache, out, catalog_path = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
pack = next(p for p in catalog["packs"] if p["id"] == "en-ru-uk")
vad = catalog["helpers"]["vad"]

def verify(gz_file, expected_bytes, expected_sha, label):
    if not gz_file.is_file():
        sys.exit(f"missing {label} archive: {gz_file} (set ORB_MODEL_CACHE or download it from the catalog URL)")
    size = gz_file.stat().st_size
    if size != expected_bytes:
        sys.exit(f"{label} size mismatch: {size} != {expected_bytes} ({gz_file})")
    h = hashlib.sha256()
    with open(gz_file, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    if h.hexdigest() != expected_sha:
        sys.exit(f"{label} sha256 mismatch: {h.hexdigest()} != {expected_sha}")
    print(f"  ok {label}: {size} bytes sha256 {h.hexdigest()[:16]}...")

verify(cache / pack["file"], pack["gzBytes"], pack["gzSha256"], pack["id"])
verify(cache / vad["file"], vad["gzBytes"], vad["gzSha256"], "vad")

def unpack(gz_file, dest):
    info = gzip.open(gz_file, "rb")
    tmp = dest.with_name(dest.name + ".tmp")
    with info as src, open(tmp, "wb") as dst:
        shutil.copyfileobj(src, dst, 1 << 20)
    tmp.replace(dest)
    print(f"  unpacked {gz_file.name} -> {dest.relative_to(out.parent.parent)} ({dest.stat().st_size} bytes)")

unpack(cache / pack["file"], out / f"{pack['id']}.tzf")
unpack(cache / vad["file"], out / vad["outputName"])
PY

# Host JNI library needs the host libtinyasr.a (built with: scripts/build-native.sh --host).
if [ ! -f "$WORK/libtinyasr.a" ]; then
    echo "==> .host-build/libtinyasr.a missing; building host TinyASR library"
    scripts/build-native.sh --host
fi

if [ ! -f "$WORK/liborb_tinyasr_jni.so" ] || [ app/src/main/cpp/tinyasr_jni.c -nt "$WORK/liborb_tinyasr_jni.so" ] || [ app/src/main/cpp/tinyasr.h -nt "$WORK/liborb_tinyasr_jni.so" ] || [ "$WORK/libtinyasr.a" -nt "$WORK/liborb_tinyasr_jni.so" ]; then
    echo "==> Building host JNI bridge"
    JAVA_HOME="${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")}"
    if [ ! -d "$JAVA_HOME/include" ]; then
        echo "JDK headers not found at $JAVA_HOME/include (set JAVA_HOME)" >&2
        exit 1
    fi
    gcc -O2 -shared -fPIC -Wall -Wextra \
        -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" -Iapp/src/main/cpp \
        app/src/main/cpp/tinyasr_jni.c "$WORK/libtinyasr.a" \
        -lpthread -ldl -lm -o "$WORK/liborb_tinyasr_jni.so"
    echo "  built $WORK/liborb_tinyasr_jni.so"
fi

export ORB_NATIVE_LIB="$WORK/liborb_tinyasr_jni.so"
export ORB_TEST_MODEL_DIR="$TEST_MODELS"
export ORB_REQUIRE_NATIVE=true

echo "==> Running all unit tests + real engine host test"
./gradlew :app:testDebugUnitTest --console=plain "$@"

REPORT="$ROOT/app/build/test-results/testDebugUnitTest/TEST-io.github.codingparsa.orb.engine.NativeBridgeHostTest.xml"
python3 - "$REPORT" <<'PY'
import sys, xml.etree.ElementTree as ET
from pathlib import Path

report = Path(sys.argv[1])
if not report.is_file():
    sys.exit(f"missing host test report: {report}")
root = ET.parse(report).getroot()
tests = int(root.attrib.get("tests", "0"))
skipped = int(root.attrib.get("skipped", "0"))
failures = int(root.attrib.get("failures", "0"))
errors = int(root.attrib.get("errors", "0"))
print(f"NativeBridgeHostTest: tests={tests} skipped={skipped} failures={failures} errors={errors}")
if tests <= 0 or skipped != 0 or failures != 0 or errors != 0:
    sys.exit("native host engine test did not run cleanly")
PY
