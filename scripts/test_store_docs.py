#!/usr/bin/env python3
"""Validate store docs: listing character limits, required privacy/Data-safety
facts, asset checklist, release runbook and absence of leaked signing secrets."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STORE = ROOT / "docs" / "store"


def fail(message: str) -> None:
    sys.exit(f"FAIL: {message}")


def read(path: Path) -> str:
    if not path.is_file():
        fail(f"missing file: {path.relative_to(ROOT)}")
    return path.read_text(encoding="utf-8")


def parse_sections(markdown: str) -> dict[str, str]:
    sections: dict[str, str] = {}
    current: str | None = None
    buf: list[str] = []
    for line in markdown.splitlines():
        m = re.match(r"^##\s+(.+?)\s*$", line)
        if m:
            if current is not None:
                sections[current] = "\n".join(buf).strip()
            current = m.group(1)
            buf = []
        elif current is not None:
            buf.append(line)
    if current is not None:
        sections[current] = "\n".join(buf).strip()
    return sections


def parse_fields(section: str) -> dict[str, str]:
    fields: dict[str, str] = {}
    current: str | None = None
    buf: list[str] = []
    for line in section.splitlines():
        m = re.match(r"^###\s+(.+?)\s*$", line)
        if m:
            if current is not None:
                fields[current] = "\n".join(buf).strip()
            current = m.group(1)
            buf = []
        elif current is not None:
            buf.append(line)
    if current is not None:
        fields[current] = "\n".join(buf).strip()
    return fields


def has_persian(text: str) -> bool:
    return bool(re.search(r"[\u0600-\u06FF]", text))


def check_listing() -> None:
    text = read(STORE / "listing.md")
    sections = parse_sections(text)
    expected = {
        "Google Play (en)": 4000,
        "Google Play (fa)": 4000,
        "Bazaar & Myket (fa)": 1000,
    }
    for name, full_limit in expected.items():
        if name not in sections:
            fail(f"listing.md missing section: {name}")
        fields = parse_fields(sections[name])
        for field in ("Title", "Short description", "Full description"):
            if field not in fields or not fields[field]:
                fail(f"listing.md {name}: missing {field}")
        title = fields["Title"]
        short = fields["Short description"]
        full = fields["Full description"]
        if len(title) > 30:
            fail(f"listing.md {name} title is {len(title)} chars (max 30): {title!r}")
        if len(short) > 80:
            fail(f"listing.md {name} short description is {len(short)} chars (max 80)")
        if len(full) > full_limit:
            fail(f"listing.md {name} full description is {len(full)} chars (max {full_limit})")
        if has_persian(name):
            for label, value in (("Title", title), ("Short description", short), ("Full description", full)):
                if not has_persian(value):
                    fail(f"listing.md {name} {label} has no Persian text")
        if name == "Google Play (en)" and has_persian(title):
            fail("listing.md Google Play (en) title must be English")
        for label, value in (("Title", title), ("Short description", short), ("Full description", full)):
            if "TODO" in value or "PLACEHOLDER" in value.upper():
                fail(f"listing.md {name} {label} contains an unfinished placeholder")
        print(
            f"ok: listing {name}: title={len(title)} short={len(short)} full={len(full)}/{full_limit}"
        )

    shared = sections.get("Shared store metadata", "")
    for needle in (
        "io.github.codingparsa.orb",
        "Privacy policy URL: https://coding-parsa.github.io/orb-voice/store/privacy-policy.html",
        "Contact email: codingparsa@gmail.com",
        "Category",
        "Ads: No",
        "In-app purchases: No",
    ):
        if needle not in shared:
            fail(f"listing.md shared metadata missing: {needle}")


def check_privacy_policy() -> None:
    text = read(STORE / "privacy-policy.md")
    for needle in (
        "## English",
        "## فارسی",
        "Last updated",
        "RECORD_AUDIO",
        "INTERNET",
        "ACCESS_NETWORK_STATE",
        "GitHub",
        "Photo Picker",
        "allowBackup",
        "clipboard",
        "میکروفون",
        "هیچ داده",
        "پشتیبان‌گیری",
    ):
        if needle not in text:
            fail(f"privacy-policy.md missing required content: {needle}")
    english, _, persian = text.partition("## فارسی")
    if "we do not collect" not in english.lower():
        fail("privacy-policy.md English section must state no data collection")
    if "never uploaded" not in english.lower() and "never sent" not in english.lower():
        fail("privacy-policy.md English section must state audio is not transmitted")
    if not has_persian(persian):
        fail("privacy-policy.md Persian section has no Persian text")
    html_path = STORE / "privacy-policy.html"
    if not html_path.is_file():
        fail("missing docs/store/privacy-policy.html")
    html_text = html_path.read_text(encoding="utf-8")
    for needle in ("<!doctype html>", "dir=\"rtl\"", "Microphone", "میکروفون", "https://github.com/coding-parsa/orb-voice/issues"):
        if needle not in html_text:
            fail(f"privacy-policy.html missing: {needle}")
    print("ok: privacy policy has en+fa sections, hosted HTML and required facts")


def check_data_safety() -> None:
    text = read(STORE / "data-safety.md")
    for needle in (
        "Google Play — Data safety",
        "Myket — privacy",
        "Cafe Bazaar — privacy",
        "No.",
        "RECORD_AUDIO",
        "INTERNET",
        "ACCESS_NETWORK_STATE",
        "Privacy policy URL",
        "not directed to children",
        "No advertising",
        "In-app purchases: **no**",
        "https://coding-parsa.github.io/orb-voice/store/privacy-policy.html",
    ):
        if needle.lower() not in text.lower():
            fail(f"data-safety.md missing required content: {needle}")
    print("ok: data-safety covers Play, Myket and Bazaar answers")


def check_assets() -> None:
    text = read(STORE / "assets-checklist.md")
    for needle in (
        "512×512",
        "1024×500",
        "2–8",
        "Google Play",
        "Myket",
        "Cafe Bazaar",
        "At least 2 portrait screenshots",
    ):
        if needle not in text:
            fail(f"assets-checklist.md missing required content: {needle}")
    scenes = len(re.findall(r"^- \[ \] ", text, flags=re.M))
    if scenes < 12:
        fail(f"assets-checklist.md has too few checklist items: {scenes}")
    print(f"ok: assets checklist covers all stores ({scenes} checklist items)")


def check_release_readme() -> None:
    text = read(STORE / "README.md")
    cert = read(ROOT / "scripts" / "release-cert.sha256").strip()
    if not re.fullmatch(r"[0-9a-f]{64}", cert):
        fail("scripts/release-cert.sha256 must be a 64-char lowercase hex fingerprint")
    for needle in (
        "Google Play",
        "Myket",
        "Bazaar",
        "ORB_RELEASE_KEYSTORE_BASE64",
        "ORB_RELEASE_STORE_PASSWORD",
        "ORB_RELEASE_KEY_ALIAS",
        "ORB_RELEASE_KEY_PASSWORD",
        "scripts/build-release.sh",
        "scripts/verify-release-artifacts.sh",
        "scripts/release-cert.sha256",
        cert,
        "Back up the keystore",
        "Play App Signing",
        "uninstall",
        "v<versionName>",
    ):
        if needle not in text:
            fail(f"docs/store/README.md missing required content: {needle}")
    print("ok: store release README matches cert fingerprint and secrets")


def check_gitignore_and_no_leaks() -> None:
    gitignore = read(ROOT / ".gitignore")
    for pattern in ("keystore/orb-release.jks", "keystore/release.env", "dist/"):
        if pattern not in gitignore:
            fail(f".gitignore is missing pattern: {pattern}")
    if "keystore/orb-prerelease.jks" in gitignore:
        fail(".gitignore must not ignore the tracked prerelease keystore")
    env_file = ROOT / "keystore" / "release.env"
    if env_file.is_file():
        secrets = []
        for line in env_file.read_text(encoding="utf-8").splitlines():
            m = re.match(r"^ORB_RELEASE_(?:STORE_PASSWORD|KEY_PASSWORD)=(.+)$", line.strip())
            if m:
                secrets.append(m.group(1).strip())
        scanned = [
            STORE / "README.md",
            STORE / "listing.md",
            STORE / "data-safety.md",
            STORE / "privacy-policy.md",
            STORE / "assets-checklist.md",
            ROOT / "README.md",
            ROOT / ".github" / "workflows" / "ci.yml",
        ] + sorted((ROOT / "scripts").glob("*.sh"))
        for secret in secrets:
            if len(secret) < 8:
                continue
            for path in scanned:
                if path.is_file() and secret in path.read_text(encoding="utf-8"):
                    fail(f"signing password leaked into {path.relative_to(ROOT)}")
        print("ok: no local signing passwords found in docs/scripts/CI")
    else:
        print("skip: keystore/release.env not present on this machine")


def main() -> None:
    check_listing()
    check_privacy_policy()
    check_data_safety()
    check_assets()
    check_release_readme()
    check_gitignore_and_no_leaks()
    print("All store doc checks passed")


if __name__ == "__main__":
    main()
