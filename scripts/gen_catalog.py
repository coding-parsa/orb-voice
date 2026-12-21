#!/usr/bin/env python3
"""Generate app/src/main/assets/catalog.json from the pinned TinyASR release files.

Usage:
    python3 scripts/gen_catalog.py            # download (or reuse cache) and write catalog.json
    python3 scripts/gen_catalog.py --check    # verify committed catalog matches the pinned files

The upstream model files are pinned to ENGINE_COMMIT (the same bytes served by
dkaraush/tinyasr/models at that commit). Sizes and SHA-256 values are computed from
the exact compressed bytes that the app downloads and verifies on-device, so the
catalog can never disagree with the pinned GitHub raw URLs.

Downloads are cached in $ORB_CATALOG_CACHE (default: $ORB_MODEL_CACHE or
${XDG_CACHE_HOME:-$HOME/.cache}/orb-build/models) and verified as valid gzip data
(a TinyASR .tzf model for packs, an ONNX model for the VAD helper) before they are
accepted into the catalog.
"""
from __future__ import annotations

import argparse
import concurrent.futures
import gzip
import hashlib
import json
import os
import sys
import tempfile
import time
import urllib.request
from pathlib import Path

ENGINE_COMMIT = "fcb04d3b46fde69a6f73461a75567f94d613f0f9"
RAW_BASE = f"https://raw.githubusercontent.com/dkaraush/tinyasr/{ENGINE_COMMIT}/models/"
ENGINE_API_VERSION = 9
ROOT = Path(__file__).resolve().parent.parent
CATALOG_PATH = ROOT / "app/src/main/assets/catalog.json"
MAX_PACK_UNCOMPRESSED = 256 * 1024 * 1024
MAX_HELPER_UNCOMPRESSED = 64 * 1024 * 1024


def cache_dir() -> Path:
    explicit = os.environ.get("ORB_CATALOG_CACHE") or os.environ.get("ORB_MODEL_CACHE")
    if explicit:
        return Path(explicit)
    xdg = os.environ.get("XDG_CACHE_HOME")
    base = Path(xdg) if xdg else Path.home() / ".cache"
    return base / "orb-build" / "models"


# code: (English name, native name, short label for the 56 dp circle)
LANGS: dict[str, tuple[str, str, str]] = {
    "en": ("English", "English", "EN"),
    "ru": ("Russian", "Русский", "RU"),
    "uk": ("Ukrainian", "Українська", "UK"),
    "es": ("Spanish", "Español", "ES"),
    "it": ("Italian", "Italiano", "IT"),
    "pt": ("Portuguese", "Português", "PT"),
    "uz-Latn": ("Uzbek (Latin)", "Oʻzbekcha", "UZ"),
    "uz-Latin-Russian": ("Uzbek (mixed)", "Oʻzbekcha", "UZ-M"),
    "uz-Cyrl": ("Uzbek (Cyrillic)", "Ўзбекча", "UZ-C"),
    "fa": ("Persian", "فارسی", "FA"),
    "km": ("Khmer", "ខ្មែរ", "KM"),
    "ar": ("Arabic (Standard)", "العربية", "AR"),
    "ar-EG": ("Arabic (Egyptian)", "العربية", "AR-EG"),
    "ar-Levantine": ("Arabic (Levantine)", "العربية", "AR-LV"),
    "ar-Gulf": ("Arabic (Gulf)", "العربية", "AR-GU"),
    "ar-IQ": ("Arabic (Iraqi)", "العربية", "AR-IQ"),
    "ar-MA": ("Arabic (Moroccan)", "العربية", "AR-MA"),
    "ar-DZ": ("Arabic (Algerian)", "العربية", "AR-DZ"),
    "ar-TN": ("Arabic (Tunisian)", "العربية", "AR-TN"),
    "ar-LY": ("Arabic (Libyan)", "العربية", "AR-LY"),
    "ar-SD": ("Arabic (Sudanese)", "العربية", "AR-SD"),
    "ar-YE": ("Arabic (Yemeni)", "العربية", "AR-YE"),
    "ar-MR": ("Arabic (Mauritanian)", "العربية", "AR-MR"),
    "id": ("Indonesian", "Bahasa Indonesia", "ID"),
    "ms": ("Malay", "Bahasa Melayu", "MS"),
    "fr": ("French", "Français", "FR"),
    "de": ("German", "Deutsch", "DE"),
    "zh-Hans": ("Chinese (Simplified)", "简体中文", "ZH"),
    "zh-Hant": ("Chinese (Traditional)", "繁體中文", "ZH-T"),
    "tr": ("Turkish", "Türkçe", "TR"),
    "az": ("Azerbaijani", "Azərbaycanca", "AZ"),
    "hi": ("Hindi", "हिन्दी", "HI"),
    "hi-Deva": ("Hindi (Devanagari)", "हिन्दी", "HI-D"),
    "mr": ("Marathi", "मराठी", "MR"),
    "mr-Deva": ("Marathi (Devanagari)", "मराठी", "MR-D"),
    "ur": ("Urdu", "اردو", "UR"),
    "pl": ("Polish", "Polski", "PL"),
    "cs": ("Czech", "Čeština", "CS"),
    "sk": ("Slovak", "Slovenčina", "SK"),
    "bg": ("Bulgarian", "Български", "BG"),
    "sr": ("Serbian (Cyrillic)", "Српски", "SR"),
    "sr_latn": ("Serbian (Latin)", "Srpski", "SR-L"),
    "hr": ("Croatian", "Hrvatski", "HR"),
    "bs": ("Bosnian", "Bosanski", "BS"),
    "sl": ("Slovenian", "Slovenščina", "SL"),
    "mk": ("Macedonian", "Македонски", "MK"),
    "ko": ("Korean", "한국어", "KO"),
    "vi": ("Vietnamese", "Tiếng Việt", "VI"),
    "nl": ("Dutch", "Nederlands", "NL"),
    "sv": ("Swedish", "Svenska", "SV"),
    "no-Bokmål": ("Norwegian (Bokmål)", "Norsk", "NO"),
    "no-Nynorsk": ("Norwegian (Nynorsk)", "Norsk", "NN"),
    "da": ("Danish", "Dansk", "DA"),
    "is": ("Icelandic", "Íslenska", "IS"),
    "af": ("Afrikaans", "Afrikaans", "AF"),
    "ja": ("Japanese", "日本語", "JA"),
    "ja-Hira": ("Japanese (Hiragana)", "日本語", "JA-H"),
    "ja-Kana": ("Japanese (Katakana)", "日本語", "JA-K"),
    "he": ("Hebrew", "עברית", "HE"),
    "kk": ("Kazakh", "Қазақша", "KK"),
    "ky": ("Kyrgyz", "Кыргызча", "KY"),
    "th": ("Thai", "ไทย", "TH"),
    "lo": ("Lao", "ລາວ", "LO"),
    "my": ("Burmese", "မြန်မာ", "MY"),
    "gu": ("Gujarati", "ગુજરાતી", "GU"),
    "bn": ("Bengali", "বাংলা", "BN"),
    "pa": ("Punjabi", "ਪੰਜਾਬੀ", "PA"),
    "si": ("Sinhala", "සිංහල", "SI"),
    "or": ("Odia", "ଓଡ଼ିଆ", "OR"),
    "as": ("Assamese", "অসমীয়া", "AS"),
    "ta": ("Tamil", "தமிழ்", "TA"),
    "te": ("Telugu", "తెలుగు", "TE"),
    "kn": ("Kannada", "ಕನ್ನಡ", "KN"),
    "ml": ("Malayalam", "മലയാളം", "ML"),
    "hu": ("Hungarian", "Magyar", "HU"),
    "fi": ("Finnish", "Suomi", "FI"),
    "et": ("Estonian", "Eesti", "ET"),
    "ro": ("Romanian", "Română", "RO"),
    "sq": ("Albanian", "Shqip", "SQ"),
    "el": ("Greek", "Ελληνικά", "EL"),
    "ka": ("Georgian", "ქართული", "KA"),
    "hy": ("Armenian", "Հայերեն", "HY"),
    "yue": ("Cantonese", "廣東話", "YUE"),
    "lt": ("Lithuanian", "Lietuvių", "LT"),
    "lv": ("Latvian", "Latviešu", "LV"),
    "ku-Kurmanji": ("Kurdish (Kurmanji)", "Kurmancî", "KU"),
    "ku-Sorani": ("Kurdish (Sorani)", "کوردیی ناوەندی", "CKB"),
    "tt": ("Tatar", "Татарча", "TT"),
    "ba": ("Bashkir", "Башҡортса", "BA"),
    "mn": ("Mongolian", "Монгол", "MN"),
    "tg": ("Tajik", "Тоҷикӣ", "TG"),
    "tk": ("Turkmen", "Türkmençe", "TK"),
    "am": ("Amharic", "አማርኛ", "AM"),
    "be": ("Belarusian", "Беларуская", "BE"),
}

# id/file base: (display name, short summary or None, language codes)
PACKS: list[tuple[str, str, str | None, list[str]]] = [
    ("en-ru-uk", "English, Russian & Ukrainian", "One shared model for three languages", ["en", "ru", "uk"]),
    ("en-es-it-pt", "English, Spanish, Italian & Portuguese", None, ["en", "es", "it", "pt"]),
    ("uz", "Uzbek", "Latin, mixed and Cyrillic scripts", ["uz-Latn", "uz-Latin-Russian", "uz-Cyrl"]),
    ("fa", "Persian", "Farsi, with common English words kept", ["fa"]),
    ("en-km", "English & Khmer", None, ["en", "km"]),
    ("ar", "Arabic", "Modern Standard plus 11 regional dialects", [
        "ar", "ar-EG", "ar-Levantine", "ar-Gulf", "ar-IQ", "ar-MA",
        "ar-DZ", "ar-TN", "ar-LY", "ar-SD", "ar-YE", "ar-MR",
    ]),
    ("id-ms", "Indonesian & Malay", None, ["id", "ms"]),
    ("fr-de", "French & German", None, ["fr", "de"]),
    ("zh", "Chinese", "Simplified and Traditional from the same model", ["zh-Hans", "zh-Hant"]),
    ("tr-az", "Turkish & Azerbaijani", None, ["tr", "az"]),
    ("hi-mr-ur", "Hindi, Marathi & Urdu", None, ["hi", "hi-Deva", "mr", "mr-Deva", "ur"]),
    ("pl-cs-sk", "Polish, Czech & Slovak", None, ["pl", "cs", "sk"]),
    ("bg-sr-hr-bs-sl-mk", "South Slavic", "Bulgarian, Serbian, Croatian, Bosnian, Slovenian & Macedonian",
     ["bg", "sr", "sr_latn", "hr", "bs", "sl", "mk"]),
    ("ko", "Korean", None, ["ko"]),
    ("vi", "Vietnamese", None, ["vi"]),
    ("nl-sv-no-da-is-af", "Dutch & Nordic", "Dutch, Swedish, Norwegian, Danish, Icelandic & Afrikaans",
     ["nl", "sv", "no-Bokmål", "no-Nynorsk", "da", "is", "af"]),
    ("ja", "Japanese", "Standard, Hiragana and Katakana", ["ja", "ja-Hira", "ja-Kana"]),
    ("he", "Hebrew", None, ["he"]),
    ("kk-ky", "Kazakh & Kyrgyz", None, ["kk", "ky"]),
    ("th-lo", "Thai & Lao", None, ["th", "lo"]),
    ("my", "Burmese", None, ["my"]),
    ("gu-bn-pa-si-or-as", "East Indic & Sinhala", "Gujarati, Bengali, Punjabi, Sinhala, Odia & Assamese",
     ["gu", "bn", "pa", "si", "or", "as"]),
    ("ta-te-kn-ml", "Dravidian", "Tamil, Telugu, Kannada & Malayalam", ["ta", "te", "kn", "ml"]),
    ("hu-fi-et", "Hungarian, Finnish & Estonian", None, ["hu", "fi", "et"]),
    ("ro-sq", "Romanian & Albanian", None, ["ro", "sq"]),
    ("el", "Greek", None, ["el"]),
    ("ka-hy", "Georgian & Armenian", None, ["ka", "hy"]),
    ("yue", "Cantonese", "Traditional written Cantonese", ["yue"]),
    ("lt-lv", "Lithuanian & Latvian", None, ["lt", "lv"]),
    ("ku", "Kurdish", "Kurmanji and Sorani", ["ku-Kurmanji", "ku-Sorani"]),
    ("tt-ba", "Tatar & Bashkir", None, ["tt", "ba"]),
    ("mn", "Mongolian", None, ["mn"]),
    ("tg", "Tajik", None, ["tg"]),
    ("tk", "Turkmen", None, ["tk"]),
    ("am", "Amharic", None, ["am"]),
    ("be", "Belarusian", None, ["be"]),
    ("bn", "Bengali", None, ["bn"]),
    ("en-fa", "English & Persian (legacy)", "Older bilingual pack. Persian (fa) is newer and recommended for Persian.",
     ["en", "fa"]),
]

# Legacy pack stays downloadable but sorted last.
LEGACY = {"en-fa"}
VAD_FILE = "silero_vad.onnx.gz"


def expected_meta_files() -> list[tuple[str, bool]]:
    """Returns (file name, is_tinyasr_pack) for every pinned file in the catalog."""
    return [(f"{pid}.tzf.gz", True) for pid, *_ in PACKS] + [(VAD_FILE, False)]


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def quick_gzip_check(path: Path, is_pack: bool) -> bool:
    try:
        with gzip.open(path, "rb") as gz:
            head = gz.read(3 if is_pack else 1)
        return len(head) > 0 and (not is_pack or head == b"TZF")
    except (OSError, EOFError):
        return False


def validate_archive(path: Path, is_pack: bool) -> None:
    """Fully decodes the gzip stream and bounds its size before trusting a fresh download."""
    limit = MAX_PACK_UNCOMPRESSED if is_pack else MAX_HELPER_UNCOMPRESSED
    total = 0
    head = b""
    try:
        with gzip.open(path, "rb") as gz:
            while True:
                chunk = gz.read(1 << 20)
                if not chunk:
                    break
                total += len(chunk)
                if total > limit:
                    raise ValueError(f"unpacked size exceeds {limit} bytes")
                if len(head) < 3:
                    head += chunk[: 3 - len(head)]
    except (OSError, EOFError) as e:
        raise ValueError(f"not a valid gzip archive: {e}") from e
    if total <= 0:
        raise ValueError("unpacked archive is empty")
    if is_pack and head != b"TZF":
        raise ValueError(f"unpacked model does not start with TZF magic (got {head!r})")


def ensure_file(name: str, is_pack: bool, cache: Path) -> tuple[int, str]:
    """Returns the exact (bytes, sha256) of the pinned file, downloading and validating if needed."""
    cache.mkdir(parents=True, exist_ok=True)
    dest = cache / name
    if dest.is_file() and dest.stat().st_size > 0 and quick_gzip_check(dest, is_pack):
        return dest.stat().st_size, sha256_file(dest)
    if dest.exists():
        dest.unlink()

    url = RAW_BASE + name
    last_error: Exception | None = None
    for attempt in range(1, 4):
        fd, tmp_name = tempfile.mkstemp(prefix=dest.name + ".", suffix=".part", dir=cache)
        tmp = Path(tmp_name)
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "orb-catalog-generator"})
            with os.fdopen(fd, "wb") as out, urllib.request.urlopen(req, timeout=300) as resp:
                while True:
                    chunk = resp.read(1 << 20)
                    if not chunk:
                        break
                    out.write(chunk)
            validate_archive(tmp, is_pack)
            tmp.replace(dest)
            size, sha = dest.stat().st_size, sha256_file(dest)
            print(f"downloaded {name}: {size} bytes sha256 {sha[:16]}...", flush=True)
            return size, sha
        except Exception as e:  # retry transient network/validation failures
            last_error = e
            if tmp.exists():
                tmp.unlink()
            if attempt < 3:
                time.sleep(attempt * 2)
    raise SystemExit(f"failed to fetch {url}: {last_error}")


def fetch_metadata() -> dict[str, tuple[int, str]]:
    cache = cache_dir()
    files = expected_meta_files()
    meta: dict[str, tuple[int, str]] = {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        futures = {pool.submit(ensure_file, name, is_pack, cache): name for name, is_pack in files}
        for fut in concurrent.futures.as_completed(futures):
            name = futures[fut]
            meta[name] = fut.result()
    return meta


def build_catalog(meta: dict[str, tuple[int, str]]) -> dict:
    packs = []
    files_expected = {f"{pid}.tzf.gz" for pid, *_ in PACKS} | {VAD_FILE}
    missing = files_expected - set(meta)
    if missing:
        raise SystemExit(f"metadata missing files: {sorted(missing)}")
    for pid, name, summary, codes in PACKS:
        fname = f"{pid}.tzf.gz"
        size, sha = meta[fname]
        langs = []
        for code in codes:
            if code not in LANGS:
                raise SystemExit(f"missing language metadata for {code}")
            en, native, short = LANGS[code]
            langs.append({"code": code, "name": en, "nativeName": native, "short": short})
        entry = {
            "id": pid,
            "file": fname,
            "name": name,
            "gzBytes": size,
            "gzSha256": sha,
            "url": RAW_BASE + fname,
            "languages": langs,
        }
        if summary:
            entry["summary"] = summary
        if pid in LEGACY:
            entry["legacy"] = True
        packs.append(entry)
    v_size, v_sha = meta[VAD_FILE]
    return {
        "catalogVersion": 1,
        "engineCommit": ENGINE_COMMIT,
        "engineApiVersion": ENGINE_API_VERSION,
        "generatedFrom": "TinyASR pinned model files and verified gzip archives at the engine commit",
        "packs": packs,
        "helpers": {
            "vad": {
                "id": "vad",
                "file": VAD_FILE,
                "gzBytes": v_size,
                "gzSha256": v_sha,
                "url": RAW_BASE + VAD_FILE,
                "outputName": "silero_vad.onnx",
            }
        },
    }


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true", help="verify the committed catalog instead of writing it")
    args = ap.parse_args()
    meta = fetch_metadata()
    catalog = build_catalog(meta)
    text = json.dumps(catalog, ensure_ascii=False, indent=2) + "\n"
    if args.check:
        current = CATALOG_PATH.read_text(encoding="utf-8") if CATALOG_PATH.exists() else ""
        if current != text:
            print("catalog.json is out of date; run scripts/gen_catalog.py", file=sys.stderr)
            return 1
        print(f"catalog.json is up to date ({len(catalog['packs'])} packs)")
        return 0
    CATALOG_PATH.parent.mkdir(parents=True, exist_ok=True)
    CATALOG_PATH.write_text(text, encoding="utf-8")
    lang_count = sum(len(p["languages"]) for p in catalog["packs"])
    print(f"wrote {CATALOG_PATH.relative_to(ROOT)}: {len(catalog['packs'])} packs, {lang_count} language entries")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
