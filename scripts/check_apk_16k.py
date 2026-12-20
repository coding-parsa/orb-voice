#!/usr/bin/env python3
"""Checks that an APK is compatible with 16 KB memory-page Android devices.

Two things must hold for an APK that ships uncompressed native libraries
(android:extractNativeLibs="false"):

1. Every native library is stored (uncompressed) in the ZIP and its data
   starts on a 16 KB boundary inside the APK.
2. Every ELF32 ARM and ELF64 AArch64 shared object has all PT_LOAD program
   headers aligned to at least 16 KB (0x4000) so the dynamic linker can map
   the segments when the kernel page size is 16 KB.

Usage: scripts/check_apk_16k.py <path/to/app.apk>
Prints one line per problem and exits non-zero on failure.
"""
from __future__ import annotations

import struct
import sys
import zipfile
from pathlib import Path

PAGE_16K = 0x4000
PT_LOAD = 1
ELFCLASS32 = 1
ELFCLASS64 = 2
ELFDATA2LSB = 1
EM_ARM = 40
EM_AARCH64 = 183


def parse_elf_load_aligns(data: bytes) -> list[int]:
    """Returns PT_LOAD p_align values from an ELF32 or ELF64 little-endian image."""
    if len(data) < 52 or data[:4] != b"\x7fELF":
        raise ValueError("not an ELF file")
    elf_class = data[4]
    if data[5] != ELFDATA2LSB:
        raise ValueError("not a little-endian ELF file")
    if elf_class == ELFCLASS64:
        if len(data) < 64:
            raise ValueError("invalid ELF64 header")
        e_phoff = struct.unpack_from("<Q", data, 0x20)[0]
        e_phentsize, e_phnum = struct.unpack_from("<HH", data, 0x36)
        if e_phentsize < 56 or e_phoff + e_phentsize * e_phnum > len(data):
            raise ValueError("invalid ELF64 program header table")
        aligns: list[int] = []
        for i in range(e_phnum):
            off = e_phoff + i * e_phentsize
            if struct.unpack_from("<I", data, off)[0] == PT_LOAD:
                aligns.append(struct.unpack_from("<Q", data, off + 48)[0])
        return aligns
    if elf_class == ELFCLASS32:
        e_phoff = struct.unpack_from("<I", data, 0x1C)[0]
        e_phentsize, e_phnum = struct.unpack_from("<HH", data, 0x2A)
        if e_phentsize < 32 or e_phoff + e_phentsize * e_phnum > len(data):
            raise ValueError("invalid ELF32 program header table")
        aligns = []
        for i in range(e_phnum):
            off = e_phoff + i * e_phentsize
            if struct.unpack_from("<I", data, off)[0] == PT_LOAD:
                aligns.append(struct.unpack_from("<I", data, off + 28)[0])
        return aligns
    raise ValueError(f"unsupported ELF class {elf_class}")


def check_elf_bytes(name: str, data: bytes) -> list[str]:
    errors: list[str] = []
    if len(data) < 20 or data[:4] != b"\x7fELF":
        return [f"{name}: not an ELF file"]
    elf_class = data[4]
    if elf_class == ELFCLASS64:
        expected_machine, expected_label = EM_AARCH64, "AArch64"
    elif elf_class == ELFCLASS32:
        expected_machine, expected_label = EM_ARM, "ARM"
    else:
        return [f"{name}: unsupported ELF class {elf_class}"]
    e_machine = struct.unpack_from("<H", data, 18)[0]
    if e_machine != expected_machine:
        errors.append(
            f"{name}: ELF machine is {e_machine}, expected {expected_label} ({expected_machine})"
        )
    try:
        aligns = parse_elf_load_aligns(data)
    except ValueError as exc:
        return errors + [f"{name}: {exc}"]
    if not aligns:
        return errors + [f"{name}: no PT_LOAD segments"]
    for align in aligns:
        if align < PAGE_16K:
            errors.append(
                f"{name}: PT_LOAD p_align is 0x{align:x}, expected at least 0x{PAGE_16K:x} (16 KB)"
            )
    return errors


def check_apk(path: Path) -> list[str]:
    errors: list[str] = []
    with zipfile.ZipFile(path) as z, path.open("rb") as raw:
        lib_entries = [info for info in z.infolist() if info.filename.startswith("lib/") and info.filename.endswith(".so")]
        if not lib_entries:
            return ["APK contains no native libraries under lib/"]
        for info in lib_entries:
            name = info.filename
            if info.compress_type != zipfile.ZIP_STORED:
                errors.append(f"{name}: is compressed in the APK (must be stored uncompressed)")
                continue
            # Local file header: 30 fixed bytes + filename + extra, located at info.header_offset.
            raw.seek(info.header_offset)
            header = raw.read(30)
            if len(header) != 30 or header[:4] != b"PK\x03\x04":
                errors.append(f"{name}: cannot read local file header")
                continue
            fn_len, extra_len = struct.unpack_from("<HH", header, 26)
            data_offset = info.header_offset + 30 + fn_len + extra_len
            if data_offset % PAGE_16K != 0:
                errors.append(
                    f"{name}: ZIP data offset 0x{data_offset:x} is not 16 KB aligned "
                    f"(remainder 0x{data_offset % PAGE_16K:x})"
                )
            errors.extend(check_elf_bytes(name, z.read(info)))
    return errors


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print(f"usage: {argv[0]} <app.apk>", file=sys.stderr)
        return 2
    apk = Path(argv[1])
    if not apk.is_file():
        print(f"FAIL: APK not found: {apk}", file=sys.stderr)
        return 1
    errors = check_apk(apk)
    if errors:
        for err in errors:
            print(f"FAIL: {err}", file=sys.stderr)
        return 1
    print(f"ok: all native libraries are stored, 16 KB ZIP-aligned and ELF PT_LOAD-aligned (>= 0x{PAGE_16K:x}): {apk}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
