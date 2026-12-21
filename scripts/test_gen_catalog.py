#!/usr/bin/env python3
"""Unit tests for scripts/gen_catalog.py (stdlib unittest, no network needed)."""
from __future__ import annotations

import gzip
import hashlib
import io
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gen_catalog as gc  # noqa: E402


def gz(data: bytes) -> bytes:
    out = io.BytesIO()
    with gzip.GzipFile(fileobj=out, mode="wb", mtime=0) as g:
        g.write(data)
    return out.getvalue()


class FakeResponse:
    def __init__(self, data: bytes) -> None:
        self._bio = io.BytesIO(data)

    def read(self, n: int = -1) -> bytes:
        return self._bio.read(n)

    def __enter__(self) -> "FakeResponse":
        return self

    def __exit__(self, *args: object) -> None:
        return None


class ValidateArchiveTest(unittest.TestCase):
    def test_valid_pack_passes(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "en.tzf.gz"
            p.write_bytes(gz(b"TZFpayload" * 10))
            gc.validate_archive(p, is_pack=True)

    def test_valid_helper_without_tzf_magic_passes(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "vad.gz"
            p.write_bytes(gz(b"onnx-bytes"))
            gc.validate_archive(p, is_pack=False)

    def test_wrong_magic_fails(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "bad.tzf.gz"
            p.write_bytes(gz(b"NOT-TZF"))
            with self.assertRaisesRegex(ValueError, "TZF"):
                gc.validate_archive(p, is_pack=True)

    def test_not_gzip_fails(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "bad.gz"
            p.write_bytes(b"definitely not gzip")
            with self.assertRaisesRegex(ValueError, "gzip"):
                gc.validate_archive(p, is_pack=True)

    def test_truncated_gzip_fails(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "cut.tzf.gz"
            raw = gz(b"TZF" + b"x" * 5000)
            p.write_bytes(raw[: len(raw) // 2])
            with self.assertRaises(ValueError):
                gc.validate_archive(p, is_pack=True)

    def test_empty_payload_fails(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "empty.gz"
            p.write_bytes(gz(b""))
            with self.assertRaisesRegex(ValueError, "empty"):
                gc.validate_archive(p, is_pack=False)

    def test_oversized_stream_fails(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "big.tzf.gz"
            p.write_bytes(gz(b"TZF" + b"x" * 100))
            with mock.patch.object(gc, "MAX_PACK_UNCOMPRESSED", 16):
                with self.assertRaisesRegex(ValueError, "exceeds"):
                    gc.validate_archive(p, is_pack=True)


class EnsureFileTest(unittest.TestCase):
    def test_cache_hit_counts_exact_bytes_and_sha(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            cache = Path(d)
            raw = gz(b"TZFhello")
            (cache / "en.tzf.gz").write_bytes(raw)
            with mock.patch.object(gc.urllib.request, "urlopen", side_effect=AssertionError("no network")):
                size, sha = gc.ensure_file("en.tzf.gz", True, cache)
            self.assertEqual(len(raw), size)
            self.assertEqual(hashlib.sha256(raw).hexdigest(), sha)

    def test_invalid_cache_is_replaced_by_download(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            cache = Path(d)
            raw = gz(b"TZFfresh")
            (cache / "en.tzf.gz").write_bytes(b"stale/corrupt")
            with mock.patch.object(gc.urllib.request, "urlopen", return_value=FakeResponse(raw)):
                size, sha = gc.ensure_file("en.tzf.gz", True, cache)
            self.assertEqual(len(raw), size)
            self.assertEqual(hashlib.sha256(raw).hexdigest(), sha)
            self.assertEqual(raw, (cache / "en.tzf.gz").read_bytes())

    def test_download_with_corrupt_bytes_retries_then_fails_cleanly(self) -> None:
        with tempfile.TemporaryDirectory() as d:
            cache = Path(d)
            with mock.patch.object(gc.urllib.request, "urlopen", return_value=FakeResponse(b"not gzip")) as m:
                with mock.patch.object(gc.time, "sleep", return_value=None):
                    with self.assertRaises(SystemExit):
                        gc.ensure_file("fa.tzf.gz", True, cache)
            self.assertEqual(3, m.call_count)
            self.assertFalse((cache / "fa.tzf.gz").exists())
            self.assertEqual([], [p.name for p in cache.iterdir() if p.name.endswith(".part")])


class BuildCatalogTest(unittest.TestCase):
    def make_meta(self, size: int = 123, sha: str = "a" * 64) -> dict[str, tuple[int, str]]:
        return {name: (size, sha) for name, _ in gc.expected_meta_files()}

    def test_uses_actual_file_size_and_sha_not_stale_metadata(self) -> None:
        meta = self.make_meta()
        meta["fa.tzf.gz"] = (35_815_700, "b" * 64)
        catalog = gc.build_catalog(meta)
        fa = next(p for p in catalog["packs"] if p["id"] == "fa")
        self.assertEqual(35_815_700, fa["gzBytes"])
        self.assertEqual("b" * 64, fa["gzSha256"])
        self.assertEqual(gc.RAW_BASE + "fa.tzf.gz", fa["url"])
        self.assertEqual(38, len(catalog["packs"]))
        self.assertEqual(meta["silero_vad.onnx.gz"][0], catalog["helpers"]["vad"]["gzBytes"])

    def test_missing_meta_fails(self) -> None:
        meta = self.make_meta()
        del meta["fa.tzf.gz"]
        with self.assertRaises(SystemExit):
            gc.build_catalog(meta)

    def test_every_catalog_language_has_metadata(self) -> None:
        catalog = gc.build_catalog(self.make_meta())
        for pack in catalog["packs"]:
            self.assertTrue(pack["languages"], pack["id"])
            for lang in pack["languages"]:
                self.assertTrue(lang["code"])
                self.assertTrue(lang["name"])
                self.assertTrue(lang["nativeName"])
                self.assertTrue(lang["short"])
        self.assertTrue(next(p for p in catalog["packs"] if p["id"] == "en-fa")["legacy"])


if __name__ == "__main__":
    unittest.main()
