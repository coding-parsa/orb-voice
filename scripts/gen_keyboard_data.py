#!/usr/bin/env python3
"""Generate offline keyboard dictionaries and CJK candidate data.

Outputs (app/src/main/assets/keyboard/):
  dicts/<id>.json   - compact word lists for suggestions, autocorrect and swipe typing
  cjk_zh.json       - pinyin -> simplified/traditional candidate pairs (CC-CEDICT)
  cjk_ja.json       - kana reading -> kanji/word candidates (JMdict)

Optional developer dependencies: `wordfreq` (pip install wordfreq) for frequency-ranked
word lists. Missing wordfreq falls back to open word lists. All downloads are cached in
$ORB_KEYBOARD_CACHE (default ~/.cache/orb-build/keyboard). Source licenses and attribution
are recorded in NOTICE and res/raw/keyboard_notices.txt.
"""
from __future__ import annotations

import gzip
import json
import os
import re
import sys
import time
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/assets/keyboard"
CEDICT_URL = "https://www.mdbg.net/chinese/export/cedict/cedict_1_0_ts_utf-8_mdbg.txt.gz"
JMDICT_URL = "https://www.edrdg.org/pub/Nihongo/JMdict_e.gz"
WOOORM_BASE = "https://raw.githubusercontent.com/wooorm/dictionaries/main/dictionaries/"
ALLWORDS_BASE = "https://raw.githubusercontent.com/eymenefealtun/all-words-in-all-languages/main/"
LO_BASE = "https://raw.githubusercontent.com/LibreOffice/dictionaries/master/"

DICT_IDS = [
    "en", "es", "it", "pt", "uz", "id", "ms", "fr", "de", "tr", "az", "pl", "cs", "sk",
    "sh", "sl", "vi", "nl", "sv", "nb", "da", "is", "af", "hu", "fi", "et", "ro", "sq",
    "lt", "lv", "ku", "tk", "ru", "uk", "bg", "mk", "sr", "be", "kk", "ky", "tt", "mn",
    "tg", "fa", "ar", "ur", "ckb", "he", "el", "hi", "mr", "bn", "as", "pa", "gu", "or",
    "ta", "te", "kn", "ml", "si", "ka", "hy", "am", "km", "th", "lo", "my", "ko", "ja", "zh",
]

WOOORM_IDS = {
    "bg", "cs", "da", "de", "el", "en", "es", "et", "fa", "fr", "he", "hr", "hu", "hy",
    "is", "it", "ka", "ko", "lt", "lv", "mk", "mn", "nb", "nl", "pl", "pt", "ro", "ru",
    "sk", "sl", "sr", "sv", "tk", "tr", "uk", "vi",
}

ALLWORDS_NAMES = {
    "af": "Afrikaans", "am": "Amharic", "az": "Azerbaijani", "be": "Belarusian",
    "bn": "Bengali", "bs": "Bosnian", "gu": "Gujarati", "hi": "Hindi", "hr": "Croatian",
    "id": "Indonesian", "kk": "Kazakh", "km": "Khmer", "kn": "Kannada", "ku": "Kurdish",
    "ky": "Kyrgyz", "lo": "Lao", "ml": "Malayalam", "mr": "Marathi", "ms": "Malay",
    "my": "Myanmar", "or": "Odia", "pa": "Punjabi", "si": "Sinhala", "ta": "Tamil",
    "te": "Telugu", "tg": "Tajik", "th": "Thai", "tk": "Turkmen", "tt": "Tatar",
    "ur": "Urdu", "uz": "Uzbek", "vi": "Vietnamese", "mn": "Mongolian",
}
LIBREOFFICE_DIRS = {"sq": "sq_AL", "as": "as_IN", "ckb": "ckb"}


def cache_dir() -> Path:
    explicit = os.environ.get("ORB_KEYBOARD_CACHE")
    if explicit:
        return Path(explicit)
    xdg = os.environ.get("XDG_CACHE_HOME")
    base = Path(xdg) if xdg else Path.home() / ".cache"
    return base / "orb-build" / "keyboard"


def download(url: str, dest: Path, timeout: int = 180) -> Path:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.is_file() and dest.stat().st_size > 0:
        return dest
    last: Exception | None = None
    req = urllib.request.Request(url, headers={"User-Agent": "orb-keyboard-data-generator"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=timeout) as r:
                data = r.read()
            tmp = dest.with_name(dest.name + ".part")
            tmp.write_bytes(data)
            tmp.replace(dest)
            print(f"downloaded {dest.name}: {len(data)} bytes", flush=True)
            return dest
        except Exception as e:
            last = e
            if attempt < 2:
                time.sleep(2)
    raise RuntimeError(f"failed to download {url}: {last}")


WORD_RE = re.compile(r"^[^\W\d_][^\W\d_'’\-]*$|^[^\W\d_][^\W\d_'’\-]*[^\W\d_]$")


def clean_words(words: list[str], limit: int = 5000) -> list[str]:
    out: list[str] = []
    seen: set[str] = set()
    for raw in words:
        w = raw.strip().lower()
        if not (1 <= len(w) <= 32):
            continue
        if any(ch.isdigit() for ch in w):
            continue
        if not any(ch.isalpha() for ch in w):
            continue
        if any(ch.isspace() for ch in w):
            continue
        if any(p in w for p in "/\\<>[]{}=+*"):
            continue
        if w in seen:
            continue
        seen.add(w)
        out.append(w)
        if len(out) >= limit:
            break
    return out


def from_wordfreq(dict_id: str) -> list[str]:
    try:
        from wordfreq import available_languages, top_n_list  # type: ignore
    except ImportError:
        return []
    wf_id = {"nb": "nb", "sh": "sh"}.get(dict_id, dict_id)
    if wf_id not in available_languages():
        return []
    return clean_words(top_n_list(wf_id, 8000), 5000)


def from_wooorm(dict_id: str, cache: Path) -> list[str]:
    if dict_id not in WOOORM_IDS:
        return []
    try:
        path = download(WOOORM_BASE + f"{dict_id}/index.dic", cache / "wooorm" / f"{dict_id}.dic")
    except RuntimeError:
        return []
    raw = path.read_text(encoding="utf-8", errors="replace").splitlines()
    words = []
    for i, line in enumerate(raw):
        if i == 0 and line.strip().isdigit():
            continue
        w = line.split("/", 1)[0].split("\t", 1)[0].strip()
        if w:
            words.append(w)
    return clean_words(words, 5000)


def from_allwords(dict_id: str, cache: Path) -> list[str]:
    name = ALLWORDS_NAMES.get(dict_id)
    if not name:
        return []
    try:
        path = download(ALLWORDS_BASE + f"{name}/{name}.txt", cache / "allwords" / f"{dict_id}.txt", timeout=300)
    except RuntimeError:
        return []
    raw = path.read_text(encoding="utf-8", errors="replace")
    words = clean_words([w for w in re.split(r"[,\r\n]+", raw)], 100000)
    if len(words) <= 5000:
        return words[:5000]
    # No frequency data: sample evenly across the alphabetically ordered list.
    step = len(words) / 5000.0
    return [words[int(i * step)] for i in range(5000)]


def from_libreoffice(dict_id: str, cache: Path) -> list[str]:
    directory = LIBREOFFICE_DIRS.get(dict_id)
    if not directory:
        return []
    for name in (f"{directory}.dic", "index.dic"):
        try:
            path = download(LO_BASE + f"{directory}/{name}", cache / "libreoffice" / f"{dict_id}.dic", timeout=300)
        except RuntimeError:
            continue
        raw = path.read_text(encoding="utf-8", errors="replace").splitlines()
        words = []
        for i, line in enumerate(raw):
            if i == 0 and line.strip().isdigit():
                continue
            w = line.split("/", 1)[0].strip()
            if w:
                words.append(w)
        if words:
            return clean_words(words, 5000)
    return []


def build_word_dict(dict_id: str, cache: Path) -> list[str]:
    words = from_wordfreq(dict_id)
    source = "wordfreq"
    if len(words) < 100:
        words = from_wooorm(dict_id, cache)
        source = "wooorm/dictionaries"
    if len(words) < 100:
        words = from_allwords(dict_id, cache)
        source = "all-words-in-all-languages"
    if len(words) < 100:
        words = from_libreoffice(dict_id, cache)
        source = "LibreOffice dictionaries"
    if len(words) < 100 and dict_id == "ckb":
        words = from_allwords("ku", cache)
        source = "all-words (Kurdish fallback)"
    print(f"dict {dict_id}: {len(words)} words ({source})", flush=True)
    return words


def collect_wordfreq_ranks(lang: str, limit: int = 50000) -> dict[str, int]:
    try:
        from wordfreq import top_n_list  # type: ignore
    except ImportError:
        return {}
    return {w: i for i, w in enumerate(top_n_list(lang, limit))}


def normalize_pinyin(raw: str) -> str:
    raw = raw.lower().replace("u:", "v").replace("ü", "v")
    out = []
    for token in raw.split():
        token = re.sub(r"[1-5]", "", token)
        if token:
            out.append(token)
    return "".join(out)


def build_chinese(cache: Path) -> None:
    path = download(CEDICT_URL, cache / "cedict.txt.gz")
    ranks = collect_wordfreq_ranks("zh", 40000)
    entries: dict[str, dict[tuple[str, str], int]] = {}
    with gzip.open(path, "rt", encoding="utf-8", errors="replace") as f:
        for line in f:
            if not line or line.startswith("#"):
                continue
            m = re.match(r"^(\S+)\s+(\S+)\s+\[([^\]]+)\]\s+/(.*)/\s*$", line)
            if not m:
                continue
            trad, simp, pinyin = m.group(1), m.group(2), m.group(3)
            key = normalize_pinyin(pinyin)
            if not key:
                continue
            score = min(ranks.get(simp, 1_000_000), ranks.get(trad, 1_000_000))
            bucket = entries.setdefault(key, {})
            pair = (simp, trad)
            if pair not in bucket or score < bucket[pair]:
                bucket[pair] = score
    out: dict[str, list[list[str]]] = {}
    for key, bucket in entries.items():
        items = sorted(bucket.items(), key=lambda kv: (kv[1], len(kv[0][0]), kv[0][0]))
        best = items[0][1]
        # Keep single syllables (needed for character-by-character typing) and common words;
        # prune rare multi-syllable entries so the APK stays compact.
        if len(key) > 6 and best > 40000:
            continue
        if best > 120000:
            continue
        out[key] = [[pair[0], pair[1]] for pair, _ in items[:12]]
    dest = OUT / "cjk_zh.json"
    dest.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps({"v": 1, "d": out}, ensure_ascii=False, separators=(",", ":")) + "\n"
    dest.write_text(text, encoding="utf-8")
    print(f"cjk_zh.json: {len(out)} pinyin keys, {len(text)} bytes", flush=True)


def katakana_to_hiragana(s: str) -> str:
    out = []
    for ch in s:
        cp = ord(ch)
        if 0x30A1 <= cp <= 0x30F6:
            out.append(chr(cp - 0x60))
        else:
            out.append(ch)
    return "".join(out)


def build_japanese(cache: Path) -> None:
    path = download(JMDICT_URL, cache / "jmdict_e.gz")
    ranks = collect_wordfreq_ranks("ja", 40000)
    candidates: dict[str, dict[str, int]] = {}
    with gzip.open(path, "rb") as f:
        context = ET.iterparse(f, events=("end",))
        for _, elem in context:
            if elem.tag != "entry":
                continue
            kebs = [e.text or "" for e in elem.findall("./k_ele/keb")]
            rebs = [e.text or "" for e in elem.findall("./r_ele/reb")]
            pri = [e.text or "" for e in elem.findall("./k_ele/ke_pri")] + [e.text or "" for e in elem.findall("./r_ele/re_pri")]
            elem.clear()
            if not rebs:
                continue
            forms = [k for k in kebs if k] or [rebs[0]]
            for reb in rebs:
                reading = katakana_to_hiragana(reb)
                if not reading:
                    continue
                score = min(ranks.get(reb, 1_000_000), min((ranks.get(f, 1_000_000) for f in forms), default=1_000_000))
                common = bool(pri) or any(p.startswith(("news", "ichi", "spec", "gai", "nf")) for p in pri)
                # Keep common entries and anything reasonably frequent.
                if not common and score > 30000:
                    continue
                if all(p in {"news2", "ichi2", "spec2", "gai2"} for p in pri) and score > 45000:
                    continue
                bucket = candidates.setdefault(reading, {})
                for form in forms:
                    if form not in bucket or score < bucket[form]:
                        bucket[form] = score
    out: dict[str, list[str]] = {}
    for reading, bucket in candidates.items():
        items = sorted(bucket.items(), key=lambda kv: (kv[1], len(kv[0]), kv[0]))
        out[reading] = [form for form, _ in items[:8]]
    dest = OUT / "cjk_ja.json"
    dest.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps({"v": 1, "d": out}, ensure_ascii=False, separators=(",", ":")) + "\n"
    dest.write_text(text, encoding="utf-8")
    print(f"cjk_ja.json: {len(out)} readings, {len(text)} bytes", flush=True)


def main() -> int:
    cache = cache_dir()
    dicts_dir = OUT / "dicts"
    dicts_dir.mkdir(parents=True, exist_ok=True)
    for dict_id in DICT_IDS:
        words = build_word_dict(dict_id, cache)
        dest = dicts_dir / f"{dict_id}.json"
        text = json.dumps({"v": 1, "w": words}, ensure_ascii=False, separators=(",", ":")) + "\n"
        dest.write_text(text, encoding="utf-8")
    build_chinese(cache)
    build_japanese(cache)
    total = sum(p.stat().st_size for p in OUT.rglob("*.json"))
    print(f"keyboard data total JSON size: {total} bytes")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
