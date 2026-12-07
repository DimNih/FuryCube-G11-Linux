"""Analisis statis PE: export table, import table, dan string ASCII/UTF-16.

Read-only. Tidak menjalankan atau memuat DLL target.
Pakai: python analyze_pe.py <file.dll|exe> [--min N] [--grep REGEX]
"""

from __future__ import annotations

import argparse
import re
import struct
import sys
from pathlib import Path


class PeError(Exception):
    pass


class Pe:
    def __init__(self, data: bytes):
        self.data = data
        if data[:2] != b"MZ":
            raise PeError("bukan file PE (signature MZ tidak ada)")
        e_lfanew = struct.unpack_from("<I", data, 0x3C)[0]
        if data[e_lfanew : e_lfanew + 4] != b"PE\0\0":
            raise PeError("header PE tidak ditemukan")

        coff = e_lfanew + 4
        (self.machine, self.n_sections, _, _, _, opt_size, _) = struct.unpack_from(
            "<HHIIIHH", data, coff
        )
        opt = coff + 20
        self.magic = struct.unpack_from("<H", data, opt)[0]
        self.is64 = self.magic == 0x20B

        # Data directory 0 = export, 1 = import.
        dd_off = opt + (112 if self.is64 else 96)
        self.export_rva, self.export_size = struct.unpack_from("<II", data, dd_off)
        self.import_rva, self.import_size = struct.unpack_from("<II", data, dd_off + 8)

        self.sections = []
        sec = opt + opt_size
        for i in range(self.n_sections):
            base = sec + i * 40
            name = data[base : base + 8].rstrip(b"\0").decode("latin-1")
            vsize, vaddr, rsize, raddr = struct.unpack_from("<IIII", data, base + 8)
            chars = struct.unpack_from("<I", data, base + 36)[0]
            self.sections.append(
                {
                    "name": name,
                    "vaddr": vaddr,
                    "vsize": vsize,
                    "raddr": raddr,
                    "rsize": rsize,
                    "exec": bool(chars & 0x20000000),
                }
            )

    def rva_to_off(self, rva: int) -> int | None:
        for s in self.sections:
            if s["vaddr"] <= rva < s["vaddr"] + max(s["vsize"], s["rsize"]):
                off = rva - s["vaddr"] + s["raddr"]
                return off if off < len(self.data) else None
        return None

    def cstr(self, rva: int, limit: int = 512) -> str:
        off = self.rva_to_off(rva)
        if off is None:
            return ""
        end = self.data.find(b"\0", off, off + limit)
        end = end if end != -1 else off + limit
        return self.data[off:end].decode("latin-1")

    def exports(self) -> list[tuple[int, str, int]]:
        if not self.export_rva:
            return []
        off = self.rva_to_off(self.export_rva)
        if off is None:
            return []
        base, n_func, n_name, func_rva, name_rva, ord_rva = struct.unpack_from(
            "<16xIIIIII", self.data, off
        )
        funcs_off = self.rva_to_off(func_rva)
        if funcs_off is None:
            return []

        names: dict[int, str] = {}
        names_off = self.rva_to_off(name_rva)
        ords_off = self.rva_to_off(ord_rva)
        if names_off is not None and ords_off is not None:
            for i in range(n_name):
                nrva = struct.unpack_from("<I", self.data, names_off + i * 4)[0]
                idx = struct.unpack_from("<H", self.data, ords_off + i * 2)[0]
                names[idx] = self.cstr(nrva)

        out = []
        for i in range(n_func):
            addr = struct.unpack_from("<I", self.data, funcs_off + i * 4)[0]
            if addr:
                out.append((base + i, names.get(i, ""), addr))
        return out

    def imports(self) -> dict[str, list[str]]:
        if not self.import_rva:
            return {}
        off = self.rva_to_off(self.import_rva)
        if off is None:
            return {}

        result: dict[str, list[str]] = {}
        ptr_size = 8 if self.is64 else 4
        hint_mask = 1 << (63 if self.is64 else 31)
        fmt = "<Q" if self.is64 else "<I"

        i = 0
        while True:
            base = off + i * 20
            if base + 20 > len(self.data):
                break
            lookup, _, _, name_rva, thunk = struct.unpack_from("<IIIII", self.data, base)
            if not name_rva and not thunk:
                break
            dll = self.cstr(name_rva)
            table = self.rva_to_off(lookup or thunk)
            funcs: list[str] = []
            if table is not None:
                j = 0
                while table + (j + 1) * ptr_size <= len(self.data):
                    entry = struct.unpack_from(fmt, self.data, table + j * ptr_size)[0]
                    if not entry:
                        break
                    if entry & hint_mask:
                        funcs.append(f"#{entry & 0xFFFF}")
                    else:
                        funcs.append(self.cstr((entry & 0x7FFFFFFF) + 2))
                    j += 1
            result[dll] = funcs
            i += 1
        return result

    def strings(self, minimum: int = 5):
        """Yield (offset, section, encoding, text)."""
        pattern_a = re.compile(rb"[\x20-\x7e]{%d,}" % minimum)
        pattern_w = re.compile(rb"(?:[\x20-\x7e]\x00){%d,}" % minimum)

        for m in pattern_a.finditer(self.data):
            yield m.start(), self._section_of(m.start()), "a", m.group().decode("latin-1")
        for m in pattern_w.finditer(self.data):
            text = m.group().decode("utf-16-le", "replace")
            yield m.start(), self._section_of(m.start()), "w", text

    def _section_of(self, off: int) -> str:
        for s in self.sections:
            if s["raddr"] <= off < s["raddr"] + s["rsize"]:
                return s["name"]
        return "?"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("file")
    ap.add_argument("--min", type=int, default=5, help="panjang minimum string")
    ap.add_argument("--grep", help="regex filter string (case-insensitive)")
    ap.add_argument("--limit", type=int, default=0, help="batasi jumlah string")
    args = ap.parse_args()

    path = Path(args.file)
    try:
        pe = Pe(path.read_bytes())
    except (PeError, OSError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1

    arch = {0x14C: "x86", 0x8664: "x64", 0xAA64: "arm64"}.get(pe.machine, hex(pe.machine))
    print(f"== {path.name}  {arch}  {len(pe.data)} byte")

    print("\n-- sections")
    for s in pe.sections:
        flag = " exec" if s["exec"] else ""
        print(f"  {s['name']:<8} vaddr={s['vaddr']:#010x} vsize={s['vsize']:<8}{flag}")

    exports = pe.exports()
    if exports:
        print(f"\n-- exports ({len(exports)})")
        for ordinal, name, rva in exports:
            print(f"  #{ordinal:<5} {rva:#010x}  {name}")

    imports = pe.imports()
    if imports:
        print("\n-- imports")
        for dll, funcs in imports.items():
            print(f"  {dll} ({len(funcs)})")
            for f in funcs:
                print(f"      {f}")

    print("\n-- strings")
    rx = re.compile(args.grep, re.I) if args.grep else None
    shown = 0
    seen = set()
    for off, sect, enc, text in pe.strings(args.min):
        text = text.strip()
        if not text or (rx and not rx.search(text)):
            continue
        key = (enc, text)
        if key in seen:
            continue
        seen.add(key)
        print(f"  {off:#08x} {sect:<8} {enc}  {text}")
        shown += 1
        if args.limit and shown >= args.limit:
            print("  ... (dibatasi --limit)")
            break
    if not shown:
        print("  (tidak ada yang cocok)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
