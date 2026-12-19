#!/usr/bin/env bash
# Downloads the two archives scripts/test-host-engine.sh needs (the en-ru-uk
# TinyASR pack and the Silero VAD model) into the model cache and verifies each
# against the pinned size and SHA-256 in app/src/main/assets/catalog.json.
#
# Usage: scripts/fetch-test-models.sh
# Cache: $ORB_MODEL_CACHE, else ${XDG_CACHE_HOME:-$HOME/.cache}/orb-build/models
# Already-cached files with the right size and hash are kept without network use.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CACHE="${ORB_MODEL_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/orb-build/models}"
CATALOG="$ROOT/app/src/main/assets/catalog.json"

python3 - "$CATALOG" "$CACHE" <<'PY'
import hashlib, json, os, sys, tempfile, urllib.request
from pathlib import Path

catalog_path, cache = Path(sys.argv[1]), Path(sys.argv[2])
catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
pack = next(p for p in catalog["packs"] if p["id"] == "en-ru-uk")
vad = catalog["helpers"]["vad"]
cache.mkdir(parents=True, exist_ok=True)


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def ensure(entry: dict, label: str) -> None:
    dest = cache / entry["file"]
    want_size, want_sha = int(entry["gzBytes"]), entry["gzSha256"]
    if dest.is_file() and dest.stat().st_size == want_size and sha256(dest) == want_sha:
        print(f"cached {label}: {dest} ({want_size} bytes, sha256 verified)")
        return
    if dest.exists():
        print(f"removing invalid cached {label}: {dest}")
        dest.unlink()

    print(f"downloading {label}: {entry['url']}")
    req = urllib.request.Request(entry["url"], headers={"User-Agent": "orb-fetch-test-models"})
    fd, tmp_name = tempfile.mkstemp(prefix=dest.name + ".", suffix=".part", dir=cache)
    tmp = Path(tmp_name)
    try:
        h = hashlib.sha256()
        n = 0
        with os.fdopen(fd, "wb") as out, urllib.request.urlopen(req, timeout=120) as resp:
            while True:
                chunk = resp.read(1 << 20)
                if not chunk:
                    break
                n += len(chunk)
                if n > want_size:
                    raise SystemExit(f"{label} download exceeded expected size {want_size}: {entry['url']}")
                h.update(chunk)
                out.write(chunk)
        if n != want_size or h.hexdigest() != want_sha:
            raise SystemExit(
                f"{label} verification failed: size {n}/{want_size}, "
                f"sha256 {h.hexdigest()} != {want_sha}"
            )
        tmp.replace(dest)
        print(f"downloaded and verified {label}: {dest} ({n} bytes)")
    finally:
        if tmp.exists():
            tmp.unlink()


ensure(pack, pack["id"])
ensure(vad, "vad")
PY
