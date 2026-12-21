#!/usr/bin/env python3
"""Validates the bundled offline keyboard data (dictionaries, emoji, CJK candidates)."""
from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
KB = ROOT / "app/src/main/assets/keyboard"


class KeyboardDataTest(unittest.TestCase):
    def test_dictionary_files_are_complete_and_valid(self) -> None:
        sys.path.insert(0, str(Path(__file__).resolve().parent))
        import gen_keyboard_data as gen

        dict_dir = KB / "dicts"
        files = sorted(p.stem for p in dict_dir.glob("*.json"))
        self.assertEqual(sorted(gen.DICT_IDS), files)
        self.assertEqual(71, len(files))
        for dict_id in gen.DICT_IDS:
            data = json.loads((dict_dir / f"{dict_id}.json").read_text(encoding="utf-8"))
            self.assertEqual(1, data["v"], dict_id)
            words = data["w"]
            self.assertGreaterEqual(len(words), 1000, f"{dict_id} has too few words")
            self.assertEqual(len(words), len(set(words)), f"{dict_id} has duplicate words")
            self.assertTrue(all(isinstance(w, str) and w for w in words), dict_id)

    def test_emoji_catalog_has_categories_keywords_and_versions(self) -> None:
        data = json.loads((KB / "emoji.json").read_text(encoding="utf-8"))
        self.assertGreater(len(data["emojis"]), 1500)
        self.assertEqual(
            ["smileys", "people", "animals", "food", "travel", "activities", "objects", "symbols", "flags"],
            [c["id"] for c in data["categories"]],
        )
        by_emoji = {e["e"]: e for e in data["emojis"]}
        self.assertIn("😀", by_emoji)
        self.assertIn("خنده", by_emoji["😀"].get("f", []))
        self.assertIn("face", by_emoji["😀"]["k"])
        self.assertTrue(any(e.get("v", 0) >= 15 for e in data["emojis"]))
        self.assertTrue(any("t" in e for e in data["emojis"]))
        # Persian search coverage: a healthy fraction of emojis carry Persian keywords.
        self.assertGreater(sum(1 for e in data["emojis"] if e.get("f")), 800)

    def test_cjk_candidate_data(self) -> None:
        zh = json.loads((KB / "cjk_zh.json").read_text(encoding="utf-8"))
        self.assertEqual(1, zh["v"])
        self.assertIn("nihao", zh["d"])
        self.assertTrue(any(pair[0] == "你好" for pair in zh["d"]["nihao"]))
        ja = json.loads((KB / "cjk_ja.json").read_text(encoding="utf-8"))
        self.assertEqual(1, ja["v"])
        self.assertIn("にほん", ja["d"])
        self.assertIn("日本", ja["d"]["にほん"])


if __name__ == "__main__":
    unittest.main()
