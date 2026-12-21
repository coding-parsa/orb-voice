#!/usr/bin/env python3
"""Generate app/src/main/assets/keyboard/emoji.json from Unicode emoji-test + CLDR comments.

Sources (cached in $ORB_EMOJI_CACHE, default ~/.cache/orb-build/emoji):
  - https://www.unicode.org/Public/emoji/latest/emoji-test.txt
  - CLDR en/fa annotations XML (Unicode License v3; see NOTICE)
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/assets/keyboard/emoji.json"
EMOJI_TEST_URL = "https://www.unicode.org/Public/emoji/latest/emoji-test.txt"
CLDR_URL = "https://raw.githubusercontent.com/unicode-org/cldr/main/common/annotations/{locale}.xml"

CATEGORY_ORDER = [
    ("smileys", "Smileys & Emotion", "ایموجی‌های چهره"),
    ("people", "People & Body", "افراد و بدن"),
    ("animals", "Animals & Nature", "حیوانات و طبیعت"),
    ("food", "Food & Drink", "غذا و نوشیدنی"),
    ("travel", "Travel & Places", "سفر و مکان‌ها"),
    ("activities", "Activities", "فعالیت‌ها"),
    ("objects", "Objects", "اشیا"),
    ("symbols", "Symbols", "نمادها"),
    ("flags", "Flags", "پرچم‌ها"),
]
GROUP_TO_CATEGORY = {
    "Smileys & Emotion": "smileys",
    "People & Body": "people",
    "Animals & Nature": "animals",
    "Food & Drink": "food",
    "Travel & Places": "travel",
    "Activities": "activities",
    "Objects": "objects",
    "Symbols": "symbols",
    "Flags": "flags",
}
SKIN_TONES = ["🏻", "🏼", "🏽", "🏾", "🏿"]


def cache_dir() -> Path:
    explicit = os.environ.get("ORB_EMOJI_CACHE")
    if explicit:
        return Path(explicit)
    xdg = os.environ.get("XDG_CACHE_HOME")
    base = Path(xdg) if xdg else Path.home() / ".cache"
    return base / "orb-build" / "emoji"


def fetch(url: str, name: str, cache: Path) -> Path:
    cache.mkdir(parents=True, exist_ok=True)
    dest = cache / name
    if dest.is_file() and dest.stat().st_size > 0:
        return dest
    req = urllib.request.Request(url, headers={"User-Agent": "orb-emoji-generator"})
    with urllib.request.urlopen(req, timeout=120) as r:
        data = r.read()
    tmp = dest.with_name(dest.name + ".part")
    tmp.write_bytes(data)
    tmp.replace(dest)
    print(f"downloaded {name}: {len(data)} bytes", flush=True)
    return dest


def parse_cldr(path: Path) -> dict[str, list[str]]:
    """Maps emoji string -> list of annotation words (tts first, then keywords), lowercased."""
    out: dict[str, list[str]] = {}
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError as e:
        raise SystemExit(f"failed to parse {path}: {e}")
    for ann in root.iter("annotation"):
        cp = ann.attrib.get("cp")
        if not cp:
            continue
        text = (ann.text or "").strip()
        if not text:
            continue
        words = [w.strip().lower() for w in text.split("|") if w.strip()]
        if ann.attrib.get("type") == "tts":
            out.setdefault(cp, [])
            out[cp] = words + [w for w in out[cp] if w not in words]
        else:
            merged = out.setdefault(cp, [])
            for w in words:
                if w not in merged:
                    merged.append(w)
    return out


def parse_emoji_test(path: Path) -> list[tuple[str, str, str, float]]:
    """Returns ordered (emoji, name, category, emoji_version) for base emojis (skin tones folded separately)."""
    entries: list[tuple[str, str, str, float]] = []
    group = ""
    seen: set[str] = set()
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if line.startswith("# group:"):
            group = line.split(":", 1)[1].strip()
            continue
        if not line or line.startswith("#"):
            continue
        left, _, comment = line.partition("#")
        parts = [p.strip() for p in left.split(";")]
        if len(parts) < 2 or parts[1] != "fully-qualified":
            continue
        try:
            emoji = "".join(chr(int(cp, 16)) for cp in parts[0].split())
        except ValueError:
            continue
        if not emoji:
            continue
        if any(t in emoji for t in SKIN_TONES):
            continue
        if group == "Component":
            continue
        cat = GROUP_TO_CATEGORY.get(group)
        if cat is None:
            continue
        rest = comment.strip()
        # comment looks like: "😀 E1.0 grinning face" (version may be E0.6/E1.0/E13.1 or missing)
        tokens = rest.split()
        if tokens and tokens[0] == emoji:
            tokens = tokens[1:]
        version = 0.0
        if tokens and tokens[0].startswith("E") and any(ch.isdigit() for ch in tokens[0]):
            try:
                version = float(tokens[0][1:])
            except ValueError:
                version = 0.0
            tokens = tokens[1:]
        name = " ".join(tokens).strip()
        if not name or emoji in seen:
            continue
        seen.add(emoji)
        entries.append((emoji, name.lower(), cat, version))
    return entries


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    cache = cache_dir()
    emoji_file = fetch(EMOJI_TEST_URL, "emoji-test.txt", cache)
    en_file = fetch(CLDR_URL.format(locale="en"), "annotations-en.xml", cache)
    fa_file = fetch(CLDR_URL.format(locale="fa"), "annotations-fa.xml", cache)
    en_ann = parse_cldr(en_file)
    fa_ann = parse_cldr(fa_file)
    entries = parse_emoji_test(emoji_file)

    # Fold skin-tone variants under their base emoji.
    tone_map: dict[str, list[str]] = {}
    for base, _, _, _ in entries:
        variants = []
        for tone in SKIN_TONES:
            # Insert the tone modifier after the base sequence's first code point is not
            # always correct (ZWJ sequences); emoji-test lists explicit variants, so we
            # only expose single-codepoint bases with directly appended tones.
            if len(base) == 1 and 0x1F000 <= ord(base) <= 0x1FAFF:
                variants.append(base + tone)
        if variants:
            tone_map[base] = variants

    out_emojis = []
    for emoji, name, cat, version in entries:
        keywords_en = en_ann.get(emoji, [])
        keywords_fa = fa_ann.get(emoji, [])
        if name not in keywords_en:
            keywords_en = [name] + keywords_en
        item = {
            "e": emoji,
            "n": name,
            "c": cat,
            "k": keywords_en,
        }
        if keywords_fa:
            item["f"] = keywords_fa
        if version > 0:
            item["v"] = version
        if emoji in tone_map:
            item["t"] = tone_map[emoji]
        out_emojis.append(item)

    data = {
        "version": 1,
        "categories": [{"id": cid, "name": name, "nameFa": fa} for cid, name, fa in CATEGORY_ORDER],
        "emojis": out_emojis,
    }
    text = json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n"
    if args.check:
        current = OUT.read_text(encoding="utf-8") if OUT.exists() else ""
        if current != text:
            print("emoji.json is out of date; run scripts/gen_emoji.py", file=sys.stderr)
            return 1
        print(f"emoji.json is up to date ({len(out_emojis)} emojis)")
        return 0
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(text, encoding="utf-8")
    print(f"wrote {OUT.relative_to(ROOT)}: {len(out_emojis)} emojis, {len(text)} bytes")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
