#!/usr/bin/env python3
"""Static audit for content added by this build (points 1-38).

Catches the two client-visual bug classes that the dedicated-server smoke
test cannot see:

1. Missing textures: every icon registered for added blocks/items must
   resolve to an existing PNG. In 1.7.10 the block/item atlases already
   prepend textures/blocks/ resp. textures/items/, so registering
   "ic2:blocks/..." or "ic2:items/..." (double prefix) yields the magenta
   missing-texture cube.
2. Missing names: every runtime localization key used by added content
   must exist in ic2/lang/en_US.properties AND ic2/lang/ru_RU.properties.
   ic2.core.init.Localization prefixes every file key with "ic2." (except
   achievement./itemGroup./death.), so a file key that itself starts with
   "ic2." or looks like a vanilla "tile.<x>.name" key is dead and the game
   shows the raw key instead of a name.

Run from the repository root: python3 scripts/check_added_content.py
Exits non-zero and prints every problem found.
"""
import glob
import os
import re
import struct
import sys

RES = os.path.join("src/main/resources/assets/ic2/textures")
LANG_EN = "src/main/resources/ic2/lang/en_US.properties"
LANG_RU = "src/main/resources/ic2/lang/ru_RU.properties"

problems = []


def png_exists(base, path):
    return os.path.exists(os.path.join(RES, base, path + ".png"))


# ---------------------------------------------------------------- icons
def check_icons():
    for java in glob.glob("src/main/java/**/*.java", recursive=True):
        text = open(java, encoding="utf-8", errors="ignore").read()
        # registered icon literals: atlas prepends textures/<base>/
        for m in re.finditer(r'registerIcon\("ic2:([^"]+)"\)', text):
            path = m.group(1)
            start = text.rfind("void register", 0, m.start())
            seg = text[start:m.start()] if start >= 0 else ""
            base = "blocks" if ("registerBlockIcons" in seg
                                or "registerSprites" in seg) else "items"
            if path.startswith(("blocks/", "items/")):
                problems.append(
                    f"{java}: double-prefix icon 'ic2:{path}'")
            elif not png_exists(base, path):
                problems.append(
                    f"{java}: 'ic2:{path}' -> textures/{base}/{path}.png missing")
        # double-prefix in concatenation prefixes and String base vars
        for m in re.finditer(r'"ic2:(blocks|items)/', text):
            problems.append(f"{java}: double-prefix literal 'ic2:{m.group(1)}/...'")
        for m in re.finditer(r'String base = "ic2:([^"]+)"', text):
            if m.group(1).startswith(("blocks/", "items/")):
                problems.append(
                    f"{java}: double-prefix base 'ic2:{m.group(1)}'")
        # ItemAdded subclasses: icon path is the 2nd super(...) argument
        for m in re.finditer(r'super\("[A-Za-z0-9_]+",\s*"([a-z0-9_/]+)"', text):
            if not png_exists("items", m.group(1)):
                problems.append(f"{java}: items/{m.group(1)}.png missing (iconPath)")

    # expansions of dynamic registrations used by added content
    dynamic = []
    adv = read_java("ic2/core/item/upgrade/ItemAdvancedUpgradeAdded.java")
    if adv:
        types = strings_in(adv, "TYPES")
        sides = ["_down", "_up", "_north", "_south", "_west", "_east"]
        for t in types:
            dynamic.append(("items", f"upgrade/{t}"))
            if t != "remote_interface":
                dynamic += [("items", f"upgrade/{t}{s}") for s in sides]
    pipe = read_java("ic2/core/block/BlockFluidPipe.java")
    if pipe:
        for s in strings_in(pipe, "SIZES"):
            dynamic.append(("blocks", f"transport/pipe_{s}"))
    for base, path in [
        ("blocks", "storage/storage_box"),
        ("blocks", "storage/storage_box_iridium"),
        ("blocks", "machine/fluid/weighted_fluid_distributor_in"),
        ("blocks", "machine/fluid/weighted_fluid_distributor_out"),
        ("blocks", "machine/misc/weighted_item_distributor_in"),
        ("blocks", "machine/misc/weighted_item_distributor_out"),
        ("blocks", "fluids/hydrogen_still"), ("blocks", "fluids/oxygen_still"),
        ("blocks", "fluids/creosote_still"), ("blocks", "fluids/creosote_flow"),
        ("blocks", "fluids/heavywater_still"), ("blocks", "fluids/heavywater_flow"),
        ("blocks", "fluids/milk_still"), ("blocks", "fluids/milk_flow"),
    ]:
        dynamic.append((base, path))
    for base, path in dynamic:
        if not png_exists(base, path):
            problems.append(f"dynamic icon textures/{base}/{path}.png missing")


def png_size(path):
    with open(path, "rb") as fh:
        head = fh.read(24)
    if len(head) < 24 or head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return struct.unpack(">II", head[16:24])


def check_gui_textures():
    # 1.7.10's Gui.drawTexturedModalRect divides UVs by a hard-coded
    # 256x256 sheet, so a background drawn from a non-256 texture is
    # stretched and its right/bottom parts never render (v2.2.889: the
    # industrial workbench lost its result/tool slots this way, since
    # the 2.8.222 textures are exactly window-sized). Added GUIs must
    # use drawModalRectWithCustomSizedTexture for such textures.
    gui_root = os.path.join("src/main/resources/assets/ic2/textures/gui/container")
    for java in glob.glob("src/main/java/**/*.java", recursive=True):
        text = open(java, encoding="utf-8", errors="ignore").read()
        if "drawTexturedModalRect(" not in text:
            continue
        textures = set()
        for m in re.finditer(r'textures/gui/container/([a-z0-9_]+)\.png', text):
            textures.add(os.path.join(gui_root, m.group(1) + ".png"))
        if "storage_box_" in text:
            textures.update(glob.glob(os.path.join(gui_root, "storage_box_*.png")))
        for m in re.finditer(r'"(weighted_[a-z_]+)\.png"', text):
            textures.add(os.path.join(gui_root, m.group(1) + ".png"))
        for tex in sorted(textures):
            if not os.path.exists(tex):
                continue  # missing texture is reported by check_icons
            if png_size(tex) != (256, 256):
                problems.append(
                    f"{java}: draws {os.path.basename(tex)} "
                    f"({png_size(tex)[0]}x{png_size(tex)[1]}) with "
                    "drawTexturedModalRect, which assumes a 256x256 sheet "
                    "(use ic2.core.client.gui.CustomTexture.draw)")


def read_java(rel):
    path = os.path.join("src/main/java", rel)
    if not os.path.exists(path):
        return None
    return open(path, encoding="utf-8", errors="ignore").read()


def strings_in(text, varname):
    m = re.search(varname + r'\s*=\s*\{([^}]+)\}', text)
    return re.findall(r'"([a-z0-9_]+)"', m.group(1)) if m else []


# ---------------------------------------------------------------- lang
def load_keys(path):
    out = {}
    for line in open(path, encoding="utf-8", errors="ignore"):
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            k, v = line.split("=", 1)
            out[k.strip()] = v.strip()
    return out


def check_lang():
    en = load_keys(LANG_EN)
    ru = load_keys(LANG_RU)

    # dead-key guards: Localization turns file key K into runtime "ic2."+K,
    # so these key shapes can never be looked up.
    for keys, path in ((en, LANG_EN), (ru, LANG_RU)):
        for k in keys:
            if k.startswith("ic2."):
                problems.append(f"{path}: dead key '{k}' (would become ic2.{k})")
            if k.startswith("tile.") and k.endswith(".name"):
                problems.append(f"{path}: dead key '{k}' (use '{k[5:-5]}')")

    needed = {}  # runtime key -> where

    def need(rk, where):
        needed.setdefault(rk, where)

    for java in glob.glob("src/main/java/**/*.java", recursive=True):
        text = open(java, encoding="utf-8", errors="ignore").read()
        # ItemAdded item names
        for m in re.finditer(
                r'new (?:ic2\.core\.item\.)?ItemAdded(?:Food)?\("([A-Za-z0-9_]+)"', text):
            need("ic2." + m.group(1), java)
        if "ItemAdded" in text:
            for m in re.finditer(r'super\("([A-Za-z0-9_]+)",', text):
                need("ic2." + m.group(1), java)
        # explicit lookups
        for m in re.finditer(r'translateToLocal\("([a-zA-Z0-9_.]+)"\)', text):
            if m.group(1).startswith("ic2."):
                need(m.group(1), java)
        # blocks whose item form is ItemBlockAdded: display key ic2.<block name>
        if "ItemBlockAdded" in text:
            for m in re.finditer(r'registerBlock\(this,[^;]*?"([a-z0-9_]+)"\)', text):
                need("ic2." + m.group(1), java)
            for m in re.finditer(r'setBlockName\("([a-z0-9_]+)"\)', text):
                need("ic2." + m.group(1), java)
            for m in re.finditer(r'setBlockName\([^)]*\?\s*"([a-z0-9_]+)"\s*:\s*"([a-z0-9_]+)"\)', text):
                need("ic2." + m.group(1), java)
                need("ic2." + m.group(2), java)
            for m in re.finditer(r'String name = [^;]*', text):
                for name in re.findall(r'"([a-z0-9_]+)"', m.group(0)):
                    need("ic2." + name, java)

    # GUI-title guards (v2.2.888): ic2.core.init.Localization turns file key
    # K into runtime "ic2."+K, so a vanilla-style "tile.<x>.name" title key
    # exists in no language file and the GUI prints the raw key (this hit
    # every added machine's title, first reported on the chunk loader).
    for java in glob.glob("src/main/java/**/*.java", recursive=True):
        text = open(java, encoding="utf-8", errors="ignore").read()
        for m in re.finditer(r'return\s+"(tile\.[a-z0-9_.]+)"', text):
            problems.append(
                f"{java}: getInventoryName returns dead key '{m.group(1)}' "
                "(use the ic2.<name> namespace)")
        for m in re.finditer(r'translateToLocal\("(tile\.[a-z0-9_.]+)"\)', text):
            problems.append(
                f"{java}: translateToLocal dead key '{m.group(1)}'")
        if 'getUnlocalizedName() + ".name"' in text:
            problems.append(
                f"{java}: builds a vanilla tile.*.name title key "
                "(use the ic2.<name> namespace)")
        # inventory names in the ic2.* namespace must have a file key
        for m in re.finditer(r'return\s+"(ic2\.[a-z0-9_]+)"\s*;', text):
            need(m.group(1), java)

    added = open("src/main/java/ic2/core/init/AddedContent.java",
                 encoding="utf-8", errors="ignore").read()
    # blocks constructed with the registry name as first constructor argument
    for m in re.finditer(
            r'new (?:ic2\.core\.block\.)?Block(?:Tank|StorageBox|AddedMetal|AddedFluid)'
            r'\("([A-Za-z0-9_]+)"', added):
        need("ic2." + m.group(1), "AddedContent")

    # subtype items
    adv = read_java("ic2/core/item/upgrade/ItemAdvancedUpgradeAdded.java")
    if adv:
        for t in strings_in(adv, "TYPES"):
            need("ic2.upgrade." + t, "ItemAdvancedUpgradeAdded")
    pump = read_java("ic2/core/item/logistics/ItemPumpCoverAdded.java")
    if pump:
        for t in strings_in(pump, "TYPES"):
            need("ic2.cover." + t, "ItemPumpCoverAdded")
    pipe = read_java("ic2/core/block/BlockFluidPipe.java")
    if pipe:
        for mat in strings_in(pipe, "TYPES"):
            for size in strings_in(pipe, "SIZES"):
                need(f"ic2.pipe.{mat}_pipe_{size}", "ItemBlockFluidPipe")

    for rk, where in sorted(needed.items()):
        if rk.startswith(("achievement.", "itemGroup.", "death.")):
            file_key = rk
        else:
            assert rk.startswith("ic2."), rk
            file_key = rk[4:]
        if file_key not in en:
            problems.append(f"{where}: en_US missing file key '{file_key}' (runtime '{rk}')")
        if file_key not in ru:
            problems.append(f"{where}: ru_RU missing file key '{file_key}' (runtime '{rk}')")


def main():
    check_icons()
    check_lang()
    check_gui_textures()
    for p in sorted(set(problems)):
        print(p)
    print(f"problems: {len(set(problems))}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
