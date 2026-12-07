#!/usr/bin/env python3
"""Slot/frame alignment audit for added-machine GUIs.

The dedicated-server smoke test cannot see client GUI bugs, and this
project has now shipped three of them in a row (raw title keys, a
256x256-sheet UV stretch, and - found while writing this check -
misplaced player inventories and an overlapped discharge slot).
This script therefore compares, for every added GUI:

  * the set of 18x18 slot frames actually present in the background
    PNG (detected from the bevelled border pixels), against
  * the set of slot positions the container code creates (parsed
    from the container sources, including inherited player-inventory
    and electric-machine discharge slots).

Both directions are reported: a slot without a frame renders as a
floating item, a frame without a slot is a dead clickable-looking
hole, and two slots on one frame shadow each other.

Ground truth for the inherited slots (decoded from the upstream
2.2.828 bytecode):
  * ContainerElectricMachine(player, base, H, X, Y) adds a discharge
    slot at (X, Y) and the player inventory for height H.
  * ContainerBase.addPlayerInventorySlots(player, H) delegates to
    (player, 178, H); the (player, W, H) form places slots at
    x = (W-162)/2 + col*18, y = H-82/…, hotbar at H-24.

Run from the repository root: python3 scripts/check_gui_slots.py
"""
import glob
import os
import re
import struct
import sys
import zlib

TEX_ROOT = "src/main/resources/assets/ic2/textures"
problems = []


# ---------------------------------------------------------------- PNG
def load_png(path):
    with open(path, "rb") as fh:
        data = fh.read()
    pos = 8
    idat = b""
    width = height = ctype = None
    while pos < len(data):
        (length,) = struct.unpack_from(">I", data, pos)
        typ = data[pos + 4:pos + 8]
        if typ == b"IHDR":
            width, height, _bd, ctype = struct.unpack_from(">IIBB", data, pos + 8)
        elif typ == b"IDAT":
            idat += data[pos + 8:pos + 8 + length]
        pos += 12 + length
    raw = zlib.decompress(idat)
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = width * channels
    rows = []
    prev = bytearray(stride)
    off = 0
    for _y in range(height):
        filt = raw[off]
        off += 1
        line = bytearray(raw[off:off + stride])
        off += stride
        if filt == 1:
            for i in range(channels, stride):
                line[i] = (line[i] + line[i - channels]) & 255
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 255
        elif filt == 3:
            for i in range(stride):
                a = line[i - channels] if i >= channels else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 255
        elif filt == 4:
            for i in range(stride):
                a = line[i - channels] if i >= channels else 0
                b = prev[i]
                c = prev[i - channels] if i >= channels else 0
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pred = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pred) & 255
        rows.append(bytes(line))
        prev = line

    def px(x, y):
        return rows[y][x * channels]

    return width, height, px


def detect_frames(path):
    """Slot positions (x, y of the slot, i.e. frame origin + 1)."""
    width, height, px = load_png(path)
    frames = set()
    for y in range(height - 17):
        for x in range(width - 17):
            if (all(px(x + i, y) < 170 for i in range(17))
                    and all(px(x, y + i) < 170 for i in range(17))
                    and all(px(x + i, y + 17) > 200 for i in range(18))
                    and all(px(x + 17, y + i) > 200 for i in range(18))
                    and 90 < px(x + 9, y + 9) < 190):
                frames.add((x + 1, y + 1))
    return frames


# ------------------------------------------------------- container parse
def read(path):
    with open(path, encoding="utf-8", errors="ignore") as fh:
        return fh.read()


def player_slots(x0, height):
    slots = set()
    for row in range(3):
        for col in range(9):
            slots.add((x0 + col * 18, height - 82 + row * 18))
    for col in range(9):
        slots.add((x0 + col * 18, height - 24))
    return slots


def eval_expr(expr, var, value):
    expr = expr.strip()
    m = re.fullmatch(r"(\d+)", expr)
    if m:
        return int(m.group(1))
    m = re.fullmatch(r"(\d+)\s*\+\s*\(?\s*" + var + r"\s*%\s*(\d+)\s*\)?\s*\*\s*(\d+)", expr)
    if m:
        return int(m.group(1)) + (value % int(m.group(2))) * int(m.group(3))
    m = re.fullmatch(r"(\d+)\s*\+\s*\(?\s*" + var + r"\s*/\s*(\d+)\s*\)?\s*\*\s*(\d+)", expr)
    if m:
        return int(m.group(1)) + (value // int(m.group(2))) * int(m.group(3))
    m = re.fullmatch(r"(\d+)\s*\+\s*" + var + r"\s*\*\s*(\d+)", expr)
    if m:
        return int(m.group(1)) + value * int(m.group(2))
    raise ValueError("unsupported slot expression: %r" % expr)


def split_args(text):
    args, depth, cur = [], 0, ""
    for ch in text:
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
        if ch == "," and depth == 0:
            args.append(cur)
            cur = ""
        else:
            cur += ch
    if cur.strip():
        args.append(cur)
    return [a.strip() for a in args]


def container_slots(path, seen=None):
    """All slot positions a container class creates (with inheritance)."""
    text = read(path)
    slot_list = []

    def add(slot):
        slot_list.append(slot)

    def add_all(new_slots):
        slot_list.extend(new_slots)

    # electric-machine parent: discharge slot + player inventory
    m = re.search(r"super\(player,\s*\w+,\s*(\d+),\s*(\d+),\s*(\d+)\)", text)
    if m and "ContainerElectricMachine" in text:
        height, dx, dy = (int(g) for g in m.groups())
        add((dx, dy))
        add_all(player_slots(8, height))

    # player inventory, both overloads
    for m in re.finditer(r"addPlayerInventorySlots\(player,\s*(\d+)\s*(?:,\s*(\d+)\s*)?\)", text):
        if m.group(2) is not None:
            width, height = int(m.group(1)), int(m.group(2))
            add_all(player_slots((width - 162) // 2, height))
        else:
            add_all(player_slots(8, int(m.group(1))))

    # all addSlotToContainer calls, with balanced-paren arg extraction
    calls = []  # (start, [args])
    for call in re.finditer(r"addSlotToContainer\(new\s+[\w.]*Slot[\w.]*\(", text):
        start = call.end()
        depth = 1
        i = start
        while i < len(text) and depth:
            if text[i] == "(":
                depth += 1
            elif text[i] == ")":
                depth -= 1
            i += 1
        calls.append((call.start(), split_args(text[start:i - 1])))

    # loop slots
    loop_spans = []
    for m in re.finditer(
            r"for\s*\(\s*int\s+(\w+)\s*=\s*0\s*;\s*\1\s*<\s*(\d+)\s*;\s*\1\+\+\s*\)\s*\{([^}]*)\}",
            text, re.S):
        var, count = m.group(1), int(m.group(2))
        loop_spans.append(m.span())
        for start, args in calls:
            if not (m.start() <= start < m.end()) or len(args) < 4:
                continue
            for value in range(count):
                add((eval_expr(args[-2], var, value),
                     eval_expr(args[-1], var, value)))

    # standalone slots (not part of a loop body)
    for start, args in calls:
        if any(lo <= start < hi for lo, hi in loop_spans):
            continue
        if len(args) >= 4 and re.fullmatch(r"\d+", args[-2]) and re.fullmatch(r"\d+", args[-1]):
            add((int(args[-2]), int(args[-1])))

    # inheritance from our own container classes
    if seen is None:
        seen = set()
    m = re.search(r"class\s+\w+\s+extends\s+([\w.]+)", text)
    if m and m.group(1) not in seen:
        parent = m.group(1).split(".")[-1]
        for candidate in glob.glob("src/main/java/**/Container*.java", recursive=True):
            if os.path.basename(candidate) == parent + ".java" and candidate != path:
                add_all(container_slots(candidate, seen | {parent}))
    from collections import Counter
    for slot, count in Counter(slot_list).items():
        if count > 1:
            problems.append("%s: %d slots stacked at %s (one shadows the other)"
                            % (path, count, slot))
    return set(slot_list)


# ------------------------------------------------------------------ map
GUI_MAP = {
    "gui/container/chunk_loader.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerChunkLoader.java"],
    "gui/container/batch_crafter.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerBatchCrafter.java"],
    "gui/container/industrial_workbench.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerIndustrialWorkbench.java"],
    "gui/container/item_buffer_2.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerCompactBuffer.java"],
    "gui/container/rci.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerRci.java"],
    "gui/container/steam_repressurizer.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerSteamRepressurizer.java"],
    "gui/container/weighted_item_distributor.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerWeightedItemDistributor.java"],
    "gui/container/weighted_fluid_distributor.png":
        ["src/main/java/ic2/core/block/machine/container/ContainerWeightedFluidDistributor.java"],
    "gui/container/trading_terminal.png":
        ["src/main/java/ic2/core/block/personal/container/ContainerTradingTerminal.java"],
    "gui/container/upgrade_filter.png":
        ["src/main/java/ic2/core/item/upgrade/container/ContainerUpgradeFilter.java"],
    "gui/container/tank.png":
        ["src/main/java/ic2/core/block/storage/container/ContainerTank.java"],
    "gui/container/coke_kiln.png":
        ["src/main/java/ic2/core/block/steam/container/ContainerCokeKiln.java"],
    "gui/container/coke_kiln_grate.png":
        ["src/main/java/ic2/core/block/steam/container/ContainerCokeKilnGrate.java"],
    "gui/container/coke_kiln_hatch.png":
        ["src/main/java/ic2/core/block/steam/container/ContainerCokeKilnHatch.java"],
    # GUIFluidElectrolyzer.png is intentionally not audited: it is a
    # legacy upstream-style 256x256 sheet whose slots are not drawn as
    # bevelled frames, so the frame detector cannot see them.
}


def storage_box_slots(size):
    """ContainerStorageBox math: size = slot count, 18 cols if iridium."""
    if size > 63:
        cols, rows, height, width = 18, 7, 238, 338
    else:
        cols, rows = 9, size // 9
        height, width = 112 + rows * 18, 176
    slots = set()
    for index in range(cols * rows):
        slots.add((8 + (index % cols) * 18, 17 + (index // cols) * 18))
    slots |= player_slots((width - 162) // 2 if width > 176 else 8, height)
    return slots


def check(texture, containers):
    path = os.path.join(TEX_ROOT, texture)
    frames = detect_frames(path)
    slots = set()
    for container in containers:
        slots |= container_slots(container)
    for slot in sorted(slots - frames):
        problems.append("%s: slot at %s has no frame in %s" % (containers, slot, texture))
    for frame in sorted(frames - slots):
        problems.append("%s: frame at %s in %s has no slot" % (containers, frame, texture))
    # duplicates across containers sharing one GUI are fine (variants),
    # but two different slot sources on one cell within one container
    # shadow each other; container_slots() is a set, so detect via
    # per-container recount below in main for the electric overlap case.


def main():
    for texture, containers in sorted(GUI_MAP.items()):
        check(texture, containers)
    for size, texture in ((27, "gui/container/storage_box_27.png"),
                          (45, "gui/container/storage_box_45.png"),
                          (63, "gui/container/storage_box_63.png"),
                          (126, "gui/container/storage_box_iridium.png")):
        path = os.path.join(TEX_ROOT, texture)
        frames = detect_frames(path)
        slots = storage_box_slots(size)
        for slot in sorted(slots - frames):
            problems.append("ContainerStorageBox(%d): slot at %s has no frame in %s"
                            % (size, slot, texture))
        for frame in sorted(frames - slots):
            problems.append("ContainerStorageBox(%d): frame at %s in %s has no slot"
                            % (size, frame, texture))

    for problem in sorted(set(problems)):
        print(problem)
    print("problems: %d" % len(set(problems)))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
