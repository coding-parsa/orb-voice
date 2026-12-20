#!/usr/bin/env python3
"""Unit tests for scripts/check_apk_16k.py (stdlib unittest, no Android SDK needed)."""
from __future__ import annotations

import struct
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_apk_16k as checker  # noqa: E402


def make_elf32(aligns: list[int], machine: int = checker.EM_ARM) -> bytes:
    """Builds a minimal ELF32 little-endian image with one PT_LOAD per align value."""
    e_phoff = 52
    e_phentsize = 32
    header = bytearray(52)
    header[0:4] = b"\x7fELF"
    header[4] = checker.ELFCLASS32
    header[5] = checker.ELFDATA2LSB
    struct.pack_into("<H", header, 18, machine)
    struct.pack_into("<I", header, 0x1C, e_phoff)
    struct.pack_into("<HH", header, 0x2A, e_phentsize, len(aligns))
    phdrs = bytearray()
    for align in aligns:
        ph = bytearray(e_phentsize)
        struct.pack_into("<I", ph, 0, checker.PT_LOAD)
        struct.pack_into("<I", ph, 28, align)
        phdrs += ph
    return bytes(header) + bytes(phdrs)


def make_elf64(aligns: list[int], machine: int = checker.EM_AARCH64) -> bytes:
    """Builds a minimal ELF64 little-endian image with one PT_LOAD per align value."""
    e_phoff = 64
    e_phentsize = 56
    header = bytearray(64)
    header[0:4] = b"\x7fELF"
    header[4] = checker.ELFCLASS64
    header[5] = checker.ELFDATA2LSB
    struct.pack_into("<H", header, 18, machine)
    struct.pack_into("<Q", header, 0x20, e_phoff)
    struct.pack_into("<HH", header, 0x36, e_phentsize, len(aligns))
    phdrs = bytearray()
    for align in aligns:
        ph = bytearray(e_phentsize)
        struct.pack_into("<I", ph, 0, checker.PT_LOAD)
        struct.pack_into("<Q", ph, 48, align)
        phdrs += ph
    return bytes(header) + bytes(phdrs)


def make_apk(
    path: Path,
    libs: dict[str, bytes],
    *,
    stored: bool = True,
    pad_before: bytes = b"",
    zip_align: bool = True,
) -> None:
    """Writes a test ZIP; with zip_align it pads each lib entry to a 16 KB data boundary."""
    method = zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED
    with zipfile.ZipFile(path, "w") as z:
        if pad_before:
            z.writestr(zipfile.ZipInfo("pad.bin"), pad_before, compress_type=zipfile.ZIP_STORED)
        for name, data in libs.items():
            info = zipfile.ZipInfo(name)
            info.compress_type = method
            if zip_align:
                header_offset = z.fp.tell()
                pad = (-(header_offset + 30 + len(name))) % checker.PAGE_16K
                info.extra = b"\x00" * pad
            z.writestr(info, data)


class ElfCheckTest(unittest.TestCase):
    def test_16k_and_64k_alignment_passes(self) -> None:
        self.assertEqual(checker.check_elf_bytes("lib.so", make_elf64([0x4000, 0x10000])), [])

    def test_4k_alignment_fails(self) -> None:
        errors = checker.check_elf_bytes("lib.so", make_elf64([0x1000]))
        self.assertEqual(len(errors), 1)
        self.assertIn("0x1000", errors[0])
        self.assertIn("0x4000", errors[0])

    def test_mixed_segments_fails_if_any_load_segment_is_4k(self) -> None:
        errors = checker.check_elf_bytes("lib.so", make_elf64([0x4000, 0x1000]))
        self.assertEqual(len(errors), 1)

    def test_non_elf_fails(self) -> None:
        errors = checker.check_elf_bytes("lib.so", b"not an elf")
        self.assertTrue(errors)

    def test_wrong_machine_fails(self) -> None:
        errors = checker.check_elf_bytes("lib.so", make_elf64([0x4000], machine=62))
        self.assertTrue(any("AArch64" in e for e in errors))

    def test_elf32_arm_16k_passes(self) -> None:
        self.assertEqual(checker.check_elf_bytes("lib.so", make_elf32([0x4000, 0x10000])), [])

    def test_elf32_arm_4k_fails(self) -> None:
        errors = checker.check_elf_bytes("lib.so", make_elf32([0x1000]))
        self.assertEqual(len(errors), 1)
        self.assertIn("0x1000", errors[0])

    def test_elf32_wrong_machine_fails(self) -> None:
        errors = checker.check_elf_bytes("lib.so", make_elf32([0x4000], machine=checker.EM_AARCH64))
        self.assertTrue(any("ARM" in e for e in errors))

    def test_elf32_with_aarch64_machine_mismatch_fails(self) -> None:
        # A 32-bit ELF declaring AArch64 is malformed for Android ABI purposes.
        errors = checker.check_elf_bytes("lib.so", make_elf64([0x4000], machine=checker.EM_ARM))
        self.assertTrue(any("AArch64" in e for e in errors))


class ApkCheckTest(unittest.TestCase):
    def test_good_apk_passes(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            apk = Path(td) / "good.apk"
            make_apk(apk, {"lib/arm64-v8a/liborb.so": make_elf64([0x4000])})
            self.assertEqual(checker.check_apk(apk), [])

    def test_good_apk_with_both_arm_abis_passes(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            apk = Path(td) / "universal.apk"
            make_apk(
                apk,
                {
                    "lib/arm64-v8a/liborb.so": make_elf64([0x4000]),
                    "lib/armeabi-v7a/liborb.so": make_elf32([0x4000]),
                },
            )
            self.assertEqual(checker.check_apk(apk), [])

    def test_4k_elf_fails(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            apk = Path(td) / "old.apk"
            make_apk(apk, {"lib/arm64-v8a/liborb.so": make_elf64([0x1000])})
            errors = checker.check_apk(apk)
            self.assertEqual(len(errors), 1)
            self.assertIn("p_align is 0x1000", errors[0])

    def test_compressed_lib_fails(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            apk = Path(td) / "deflated.apk"
            make_apk(apk, {"lib/arm64-v8a/liborb.so": make_elf64([0x4000])}, stored=False)
            errors = checker.check_apk(apk)
            self.assertTrue(any("compressed" in e for e in errors))

    def test_unaligned_zip_data_fails(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            apk = Path(td) / "unaligned.apk"
            # 3 bytes of padding shifts the following lib entry off 16 KB alignment.
            make_apk(apk, {"lib/arm64-v8a/liborb.so": make_elf64([0x4000])}, pad_before=b"abc", zip_align=False)
            errors = checker.check_apk(apk)
            self.assertTrue(any("not 16 KB aligned" in e for e in errors))

    def test_no_libs_fails(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            apk = Path(td) / "empty.apk"
            with zipfile.ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"x")
            self.assertTrue(checker.check_apk(apk))


if __name__ == "__main__":
    unittest.main()
