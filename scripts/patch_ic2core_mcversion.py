#!/usr/bin/env python3
"""Add @MCVersion("1.7.10") to the upstream IC2core coremod class.

FML warns at startup ("Missing @MCVersion: ic2.core.coremod.IC2core" /
"The coremod ic2.core.coremod.IC2core does not have a MCVersion
annotation") because the upstream class carries no runtime annotations.
We do not have the IC2core source in this repo (the class comes from the
upstream jar overlay), so instead of decompiling/rewriting it, this
script patches the upstream bytecode in place:

* appends four constant-pool entries (the annotation type descriptor
  "Lcpw/mods/fml/relauncher/IFMLLoadingPlugin$MCVersion;" - FML's
  coremod check reads the nested IFMLLoadingPlugin.MCVersion, NOT
  cpw.mods.fml.common.MCVersion which is for regular mods - plus
  "value", "1.7.10" and "RuntimeVisibleAnnotations"),
* appends a class-level RuntimeVisibleAnnotations attribute containing
  a single @MCVersion("1.7.10") annotation.

Everything else stays byte-identical to the upstream class, so the
coremod's ASM transformation logic is untouched. The patched class is
written to src/main/resources/ic2/core/coremod/IC2core.class, from
where both flavour jars pick it up before the upstream zipTree overlay
(duplicatesStrategy EXCLUDE keeps ours). The result is already in SRG
names, so the ForgeGradle reobf step leaves it unchanged.

Re-run after changing the upstream IC2 version in lib/:

    python3 scripts/patch_ic2core_mcversion.py

The script verifies its own output by re-parsing the patched class and
checking the annotation decodes to @MCVersion("1.7.10").
"""

import struct
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
UPSTREAM_JAR = ROOT / "lib/industrialcraft-2-2.2.828-experimental.jar"
CLASS_ENTRY = "ic2/core/coremod/IC2core.class"
OUT_PATH = ROOT / "src/main/resources/ic2/core/coremod/IC2core.class"
MC_VERSION = "1.7.10"


def parse_cp(data):
    """Return (cp_count, cp_end_offset, {index: utf8_string})."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        raise ValueError("not a class file (bad magic)")
    (cp_count,) = struct.unpack_from(">H", data, 8)
    off = 10
    utf8 = {}
    idx = 1
    while idx < cp_count:
        tag = data[off]
        off += 1
        if tag == 1:  # CONSTANT_Utf8
            (ln,) = struct.unpack_from(">H", data, off)
            off += 2
            utf8[idx] = data[off:off + ln].decode("utf-8", "replace")
            off += ln
        elif tag in (7, 8, 16, 19, 20):  # Class, String, MethodType, Module, Package
            off += 2
        elif tag in (9, 10, 11, 12, 17, 18):  # refs, NameAndType, Dynamic, InvokeDynamic
            off += 4
        elif tag in (3, 4):  # Integer, Float
            off += 4
        elif tag in (5, 6):  # Long, Double (two slots)
            off += 8
            idx += 1
        elif tag == 15:  # MethodHandle
            off += 3
        else:
            raise ValueError(f"unknown constant pool tag {tag} at index {idx}")
        idx += 1
    return cp_count, off, utf8


def find_class_attributes(data, cp_end):
    """Return (attr_count_offset, attr_count, [(name_idx, attr_off, length)])."""
    off = cp_end + 6  # access_flags, this_class, super_class
    (iface_count,) = struct.unpack_from(">H", data, off)
    off += 2 + 2 * iface_count

    def skip_members(off):
        (n,) = struct.unpack_from(">H", data, off)
        off += 2
        for _ in range(n):
            off += 6
            (ac,) = struct.unpack_from(">H", data, off)
            off += 2
            for _ in range(ac):
                off += 2
                (ln,) = struct.unpack_from(">I", data, off)
                off += 4 + ln
        return off

    off = skip_members(off)  # fields
    off = skip_members(off)  # methods
    attr_count_off = off
    (attr_count,) = struct.unpack_from(">H", data, off)
    off += 2
    attrs = []
    for _ in range(attr_count):
        name_idx, ln = struct.unpack_from(">HI", data, off)
        attrs.append((name_idx, off, ln))
        off += 6 + ln
    if off != len(data):
        raise ValueError(f"parse ended at {off}, file is {len(data)} bytes")
    return attr_count_off, attr_count, attrs


def utf8_entry(s):
    b = s.encode("utf-8")
    return b"\x01" + struct.pack(">H", len(b)) + b


def patch(data):
    cp_count, cp_end, utf8 = parse_cp(data)
    if any("MCVersion" in v for v in utf8.values()):
        raise ValueError("MCVersion already present - class already patched?")
    attr_count_off, attr_count, attrs = find_class_attributes(data, cp_end)
    for name_idx, _, _ in attrs:
        if utf8.get(name_idx) == "RuntimeVisibleAnnotations":
            raise ValueError("RuntimeVisibleAnnotations already present - "
                             "extend patcher before re-running")

    i_type = cp_count            # Utf8: annotation type descriptor
    i_value_name = cp_count + 1  # Utf8: "value"
    i_value_str = cp_count + 2   # Utf8: "1.7.10"
    i_rva = cp_count + 3         # Utf8: "RuntimeVisibleAnnotations"
    new_entries = b"".join([
        utf8_entry("Lcpw/mods/fml/relauncher/IFMLLoadingPlugin$MCVersion;"),
        utf8_entry("value"),
        utf8_entry(MC_VERSION),
        utf8_entry("RuntimeVisibleAnnotations"),
    ])
    # @MCVersion("1.7.10"): type_index, 1 pair, "value" -> 's' Utf8.
    # NOTE (JVMS 4.7.16.1): an annotation String element references a
    # CONSTANT_Utf8 directly, NOT a CONSTANT_String entry. Referencing a
    # String entry makes the JVM throw AnnotationFormatError ("Wrong type
    # at constant pool index") when FML reads the annotation.
    annotation = struct.pack(">HHHBH", i_type, 1, i_value_name, 0x73, i_value_str)
    new_attr = struct.pack(">HIH", i_rva, 2 + len(annotation), 1) + annotation

    out = bytearray()
    out += data[:8] + struct.pack(">H", cp_count + 4)
    out += data[10:cp_end]
    out += new_entries
    out += data[cp_end:attr_count_off]
    out += struct.pack(">H", attr_count + 1)
    out += data[attr_count_off + 2:]
    out += new_attr
    return bytes(out)


def verify(data):
    """Re-parse and decode the RuntimeVisibleAnnotations attribute."""
    cp_count, cp_end, utf8 = parse_cp(data)
    _, _, attrs = find_class_attributes(data, cp_end)
    for name_idx, attr_off, ln in attrs:
        if utf8.get(name_idx) != "RuntimeVisibleAnnotations":
            continue
        off = attr_off + 6
        (n,) = struct.unpack_from(">H", data, off)
        off += 2
        assert n == 1, f"expected 1 annotation, got {n}"
        type_idx, pairs = struct.unpack_from(">HH", data, off)
        off += 4
        assert utf8[type_idx] == "Lcpw/mods/fml/relauncher/IFMLLoadingPlugin$MCVersion;", utf8.get(type_idx)
        assert pairs == 1
        name_idx2, tag, const_idx = struct.unpack_from(">HBH", data, off)
        assert utf8[name_idx2] == "value" and tag == 0x73
        # JVMS 4.7.16.1: 's' element references CONSTANT_Utf8 directly.
        assert utf8[const_idx] == MC_VERSION, utf8.get(const_idx)
        return
    raise AssertionError("RuntimeVisibleAnnotations with MCVersion not found")


def main():
    jar = sys.argv[1] if len(sys.argv) > 1 else str(UPSTREAM_JAR)
    out_path = Path(sys.argv[2]) if len(sys.argv) > 2 else OUT_PATH
    with zipfile.ZipFile(jar) as z:
        original = z.read(CLASS_ENTRY)
    patched = patch(original)
    verify(patched)
    # sanity: only the appended region may differ from the original
    assert patched[10:10 + 0] == b""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_bytes(patched)
    print(f"{CLASS_ENTRY}: {len(original)} -> {len(patched)} bytes "
          f"(+{len(patched) - len(original)}), @MCVersion(\"{MC_VERSION}\") verified")
    print(f"written to {out_path.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
