#!/usr/bin/env python3
"""Verify built release jars carry a readable coremod @MCVersion.

For every jar in the given directory this checks that:
* ic2/core/coremod/IC2core.class has a RuntimeVisibleAnnotations
  attribute whose annotation type is
  Lcpw/mods/fml/relauncher/IFMLLoadingPlugin$MCVersion; with element
  value "1.7.10" (fully decoded from the constant pool - a mere
  substring search is not enough: SpecialSource reobfuscation once
  corrupted the appended entries so FML read garbage as the version
  string and ignored the coremod, which also broke nested lib/ loading),
* all EJML classes are bundled directly and the old nested jar is absent.

Exits non-zero with a clear message on the first problem found.

Usage: python3 scripts/check_jar_metadata.py build/release
"""

import json
import re
import struct
import sys
import zipfile
from pathlib import Path

EXPECTED_TYPE = "Lcpw/mods/fml/relauncher/IFMLLoadingPlugin$MCVersion;"
EXPECTED_VALUE = "1.7.10"
NESTED_LIB = "lib/EJML-core-0.26.jar"
CORE_ENTRY = "ic2/core/coremod/IC2core.class"
LANG_ENTRIES = (
    "ic2/lang/ru_RU.properties",
    "ic2/lang/ru_IC.properties",
    "assets/minecraft/lang/ru_IC.lang",
)
JAR_NAME_RE = re.compile(r"Industrial\.Craft\.2-v(.+)-(?:client|server)\.jar$")


def parse_cp(data):
    """Return (cp_count, cp_end, utf8_by_index, string_target_by_index)."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        raise ValueError("not a class file (bad magic)")
    (cp_count,) = struct.unpack_from(">H", data, 8)
    off = 10
    utf8 = {}
    strings = {}
    idx = 1
    while idx < cp_count:
        tag = data[off]
        off += 1
        if tag == 1:
            (ln,) = struct.unpack_from(">H", data, off)
            off += 2
            utf8[idx] = data[off:off + ln].decode("utf-8", "replace")
            off += ln
        elif tag == 8:  # CONSTANT_String
            (target,) = struct.unpack_from(">H", data, off)
            strings[idx] = target
            off += 2
        elif tag in (7, 16, 19, 20):
            off += 2
        elif tag in (9, 10, 11, 12, 17, 18):
            off += 4
        elif tag in (3, 4):
            off += 4
        elif tag in (5, 6):
            off += 8
            idx += 1
        elif tag == 15:
            off += 3
        else:
            raise ValueError(f"unknown constant pool tag {tag} at index {idx}")
        idx += 1
    return cp_count, off, utf8, strings


def read_element_value(data, off, utf8, strings):
    """Decode one element_value; return (python_value, next_offset)."""
    tag = chr(data[off])
    off += 1
    if tag == "s":  # CONSTANT_Utf8 directly (JVMS 4.7.16.1, not CONSTANT_String)
        (ci,) = struct.unpack_from(">H", data, off)
        off += 2
        if ci not in utf8:
            raise ValueError(f"element value indexes non-Utf8 CP entry {ci}")
        return utf8[ci], off
    if tag in "ZBCSIF":
        return ("<primitive>", off + 2)
    if tag == "J":
        return ("<long>", off + 8)
    if tag == "D":
        return ("<double>", off + 8)
    if tag == "c":  # class
        (ci,) = struct.unpack_from(">H", data, off)
        return (utf8.get(ci), off + 2)
    if tag == "e":  # enum
        type_idx, const_idx = struct.unpack_from(">HH", data, off)
        return (f"<enum {utf8.get(type_idx)}.{utf8.get(const_idx)}>", off + 4)
    if tag == "@":  # nested annotation
        value, off = read_annotation(data, off, utf8, strings)
        return (value, off)
    if tag == "[":  # array
        (n,) = struct.unpack_from(">H", data, off)
        off += 2
        values = []
        for _ in range(n):
            v, off = read_element_value(data, off, utf8, strings)
            values.append(v)
        return (values, off)
    raise ValueError(f"unknown element_value tag {tag!r}")


def read_annotation(data, off, utf8, strings):
    """Decode one annotation; return ((type, {name: value}), next_offset)."""
    type_idx, pairs = struct.unpack_from(">HH", data, off)
    off += 4
    elements = {}
    for _ in range(pairs):
        (name_idx,) = struct.unpack_from(">H", data, off)
        off += 2
        value, off = read_element_value(data, off, utf8, strings)
        elements[utf8.get(name_idx)] = value
    return (utf8.get(type_idx), elements), off


def find_mcversion(data):
    """Return the @MCVersion value from class-level RuntimeVisibleAnnotations."""
    _, cp_end, utf8, strings = parse_cp(data)
    off = cp_end + 6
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
    (attr_count,) = struct.unpack_from(">H", data, off)
    off += 2
    for _ in range(attr_count):
        name_idx, ln = struct.unpack_from(">HI", data, off)
        body_off = off + 6
        off += 6 + ln
        if utf8.get(name_idx) != "RuntimeVisibleAnnotations":
            continue
        (n,) = struct.unpack_from(">H", data, body_off)
        pos = body_off + 2
        for _ in range(n):
            (ann_type, elements), pos = read_annotation(data, pos, utf8, strings)
            if ann_type == EXPECTED_TYPE:
                return elements.get("value")
        return None
    return None


def check_jar(path):
    problems = []
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        if NESTED_LIB in names:
            problems.append(f"obsolete nested library {NESTED_LIB} is still bundled")
        ejml_jar = Path("lib/EJML-core-0.26.jar")
        with zipfile.ZipFile(ejml_jar) as ejml:
            expected = {name for name in ejml.namelist()
                        if name.startswith("org/ejml/") and name.endswith(".class")}
        missing = sorted(expected - set(names))
        if not expected or missing:
            problems.append(f"bundled EJML classes missing: {missing[:8]}")
        if "META-INF/LICENSE-EJML.txt" not in names or "META-INF/NOTICE-EJML.txt" not in names:
            problems.append("EJML license or notice missing")
        setup = "ic2/core/coremod/Setup.class"
        if setup not in names or b"ic2/core/init/Libraries" in z.read(setup):
            problems.append("coremod setup still invokes the old library extractor")
        # mcmod.info version must match the jar filename version, otherwise
        # client and server report different mod versions and FML rejects
        # the connection ("Mod rejections [FMLMod:IC2{...}]").
        match = JAR_NAME_RE.search(path.name)
        if match:
            expected_version = match.group(1)
            if "mcmod.info" not in names:
                problems.append("mcmod.info missing")
            else:
                try:
                    info = json.loads(z.read("mcmod.info").decode("utf-8"))
                    entry = info[0] if isinstance(info, list) else info
                    found_version = entry.get("version")
                except Exception as exc:
                    found_version = f"<unparseable: {exc}>"
                if found_version != expected_version:
                    problems.append(f"mcmod.info version is {found_version!r}, "
                                    f"expected {expected_version!r} from jar filename")
        for lang in LANG_ENTRIES:
            if lang not in names:
                problems.append(f"bundled localization {lang} missing")
        # The NEI hiding of nameless technical blocks must be wired into IC2.
        if "ic2/core/IC2.class" in names:
            ic2_class = z.read("ic2/core/IC2.class")
            for token in (b"blockHarz", b"blockDoorAlloy", b"blockCable", b"blockDynamite",
                          b"blockDynamiteRemote", b"NotEnoughItems", b"codechicken.nei.api.API"):
                if token not in ic2_class:
                    problems.append(f"IC2.class does not hide {token.decode()} from NEI")
        # The bundled Russian localization must cover the full en_US key set:
        # official ru_RU overlaid on en_US, missing keys translated.
        if "ic2/lang/en_US.properties" in names and "ic2/lang/ru_RU.properties" in names:
            def prop_keys(entry):
                keys = set()
                text = z.read(entry).decode("utf-8", errors="replace")
                for line in text.splitlines():
                    line = line.strip()
                    if line and not line.startswith("#") and "=" in line:
                        keys.add(line.split("=", 1)[0].strip())
                return keys
            en_keys = prop_keys("ic2/lang/en_US.properties")
            ru_keys = prop_keys("ic2/lang/ru_RU.properties")
            missing_keys = en_keys - ru_keys
            if missing_keys:
                problems.append(f"ru_RU localization misses {len(missing_keys)} en_US keys: "
                                f"{sorted(missing_keys)[:5]}...")
            # Colored construction foam wall subtypes need per-color names.
            wall_colors = ("black", "red", "green", "brown", "blue", "purple", "cyan",
                           "lightGray", "gray", "pink", "lime", "yellow", "lightBlue",
                           "magenta", "orange", "white")
            wall_keys = {"blockWall"} | {f"blockWall.{color}" for color in wall_colors}
            for entry, keys in (("en_US", en_keys), ("ru_RU", ru_keys)):
                absent = wall_keys - keys
                if absent:
                    problems.append(f"{entry} localization misses foam wall keys: {sorted(absent)[:5]}...")
        # The per-color foam wall naming must be wired into ItemBlockIC2.
        if "ic2/core/item/block/ItemBlockIC2.class" in names:
            item_class = z.read("ic2/core/item/block/ItemBlockIC2.class")
            if b"IC2:blockWall" not in item_class:
                problems.append("ItemBlockIC2 does not resolve foam wall color names")
        # The obscurator must reject non-opaque reference blocks (scaffold
        # texture on construction foam would be transparent; SRG name of
        # Block.isOpaqueCube is func_149662_c).
        if "ic2/core/item/tool/ItemObscurator.class" in names:
            obscurator_class = z.read("ic2/core/item/tool/ItemObscurator.class")
            if b"func_149662_c" not in obscurator_class:
                problems.append("ItemObscurator does not check isOpaqueCube "
                                "(scaffold retexture x-ray fix missing)")
        # Content ported from 2.8.222 (AddedContent) must survive into the
        # release jars: registration class, item textures and lang keys.
        added_entries = (
            "ic2/core/init/AddedContent.class",
            "ic2/core/item/ItemAdded.class",
            "assets/ic2/textures/items/resource/ingot/steel.png",
            "ic2/core/block/BlockAddedMetal.class",
            "assets/ic2/textures/blocks/resource/steel_block.png",
            "assets/ic2/textures/blocks/resource/silver_block.png",
            "assets/ic2/textures/items/resource/dust/emerald.png",
            "assets/ic2/textures/items/resource/dust/small_emerald.png",
            "assets/ic2/textures/items/resource/dust/ender_eye.png",
            "assets/ic2/textures/items/resource/dust/ender_pearl.png",
            "assets/ic2/textures/items/resource/dust/netherrack.png",
            "assets/ic2/textures/items/resource/dust/milk.png",
            "assets/ic2/textures/items/resource/dust/tin_hydrated.png",
            "ic2/core/item/resources/ItemBronzeRotor.class",
            "assets/ic2/textures/items/rotor/bronze_rotor.png",
            "assets/ic2/textures/items/rotor/bronze_rotor_model.png",
            "assets/ic2/textures/items/crafting/bronze_rotor_blade.png",
            "assets/ic2/textures/items/crafting/bronze_shaft.png",
            "assets/ic2/textures/items/resource/coke.png",
            "assets/ic2/textures/items/resource/iodine.png",
            "assets/ic2/textures/items/iodine_tablet.png",
            "ic2/core/item/ItemIodineTablet.class",
            "ic2/core/item/reactor/ItemIridiumReflector.class",
            "assets/ic2/textures/items/reactor/iridium_reflector.png",
            "ic2/core/item/reactor/ItemHeatpack.class",
            "assets/ic2/textures/items/reactor/heatpack.png",
            "ic2/core/item/armor/jetpack/JetpackHandler.class",
            "ic2/core/item/armor/jetpack/JetpackAttachmentRecipe.class",
            "assets/ic2/textures/items/crafting/jetpack_attachment_plate.png",
            "assets/ic2/textures/items/resource/plate/steel.png",
            "assets/ic2/textures/items/resource/plate/dense_steel.png",
            "assets/ic2/textures/items/resource/casing/steel.png",
            "assets/ic2/textures/items/crafting/steel_shaft.png",
            "assets/ic2/textures/items/crafting/steel_block_cutting_blade.png",
            "ic2/core/block/BlockAddedFluid.class",
            "assets/ic2/textures/blocks/fluids/hydrogen_still.png",
            "assets/ic2/textures/blocks/fluids/hydrogen_flow.png",
            "assets/ic2/textures/blocks/fluids/oxygen_still.png",
            "assets/ic2/textures/blocks/fluids/oxygen_flow.png",
            "ic2/core/block/BlockElectrolyzer.class",
            "ic2/core/block/machine/tileentity/TileEntityFluidElectrolyzer.class",
            "ic2/core/block/machine/container/ContainerFluidElectrolyzer.class",
            "ic2/core/block/machine/gui/GuiFluidElectrolyzer.class",
            "assets/ic2/textures/blocks/machine/electrolyzer_sides.png",
            "assets/ic2/textures/blocks/machine/electrolyzer_sides_active.png",
            "assets/ic2/textures/blocks/machine/electrolyzer_top.png",
            "assets/ic2/textures/blocks/machine/electrolyzer_bottom.png",
            "assets/ic2/textures/gui/GUIFluidElectrolyzer.png",
            "assets/ic2/textures/blocks/fluids/creosote_still.png",
            "assets/ic2/textures/blocks/fluids/creosote_flow.png",
            "assets/ic2/textures/blocks/fluids/heavywater_still.png",
            "assets/ic2/textures/blocks/fluids/heavywater_flow.png",
            "assets/ic2/textures/blocks/fluids/milk_still.png",
            "assets/ic2/textures/blocks/fluids/milk_flow.png",
            "ic2/core/init/AddedContent$FluidCellRecipeInput.class",
            "ic2/core/block/BlockStorageBox.class",
            "ic2/core/block/storage/tileentity/TileEntityStorageBox.class",
            "ic2/core/block/storage/container/ContainerStorageBox.class",
            "ic2/core/block/storage/gui/GuiStorageBox.class",
            "assets/ic2/textures/blocks/storage/storage_box.png",
            "assets/ic2/textures/blocks/storage/storage_box_iridium.png",
            "assets/ic2/textures/gui/container/storage_box_27.png",
            "assets/ic2/textures/gui/container/storage_box_45.png",
            "assets/ic2/textures/gui/container/storage_box_63.png",
            "assets/ic2/textures/gui/container/storage_box_iridium.png",
            "ic2/core/block/BlockTank.class",
            "ic2/core/block/storage/tileentity/TileEntityTankAdded.class",
            "ic2/core/block/storage/container/ContainerTank.class",
            "ic2/core/block/storage/gui/GuiTank.class",
            "assets/ic2/textures/blocks/storage/bronze_tank_side.png",
            "assets/ic2/textures/blocks/storage/bronze_tank_cap.png",
            "assets/ic2/textures/blocks/machine/fluid/tank_side.png",
            "assets/ic2/textures/gui/container/tank.png",
            "ic2/core/block/BlockChunkLoader.class",
            "ic2/core/block/machine/tileentity/TileEntityChunkLoaderAdded.class",
            "ic2/core/block/machine/container/ContainerChunkLoader.class",
            "ic2/core/block/machine/gui/GuiChunkLoader.class",
            "assets/ic2/textures/blocks/machine/chunk_loader_side.png",
            "assets/ic2/textures/blocks/machine/chunk_loader_side_active.png",
            "assets/ic2/textures/gui/container/chunk_loader.png",
            "ic2/core/block/BlockCompactBuffer.class",
            "ic2/core/block/machine/tileentity/TileEntityCompactBuffer.class",
            "ic2/core/block/machine/container/ContainerCompactBuffer.class",
            "ic2/core/block/machine/gui/GuiCompactBuffer.class",
            "assets/ic2/textures/blocks/machine/misc/item_buffer_2.png",
            "assets/ic2/textures/gui/container/item_buffer_2.png",
            "ic2/core/block/BlockWeightedDistributor.class",
            "ic2/core/block/machine/tileentity/TileEntityWeightedDistributor.class",
            "ic2/core/block/machine/tileentity/TileEntityWeightedItemDistributorAdded.class",
            "ic2/core/block/machine/container/ContainerWeightedDistributor.class",
            "ic2/core/block/machine/container/ContainerWeightedItemDistributor.class",
            "ic2/core/block/machine/gui/GuiWeightedItemDistributor.class",
            "assets/ic2/textures/blocks/machine/misc/weighted_item_distributor_in.png",
            "assets/ic2/textures/gui/container/weighted_item_distributor.png",
            "ic2/core/block/machine/tileentity/TileEntityWeightedFluidDistributorAdded.class",
            "ic2/core/block/machine/container/ContainerWeightedFluidDistributor.class",
            "ic2/core/block/machine/gui/GuiWeightedFluidDistributor.class",
            "assets/ic2/textures/blocks/machine/fluid/weighted_fluid_distributor_in.png",
            "assets/ic2/textures/gui/container/weighted_fluid_distributor.png",
            "ic2/core/block/BlockCokeKiln.class",
            "ic2/core/block/BlockCokeKilnPart.class",
            "ic2/core/block/steam/tileentity/TileEntityCokeKilnAdded.class",
            "ic2/core/block/steam/tileentity/TileEntityCokeKilnHatchAdded.class",
            "ic2/core/block/steam/tileentity/TileEntityCokeKilnGrateAdded.class",
            "ic2/core/block/steam/container/ContainerCokeKiln.class",
            "ic2/core/block/steam/gui/GuiCokeKiln.class",
            "assets/ic2/textures/blocks/steam/coke_kiln.png",
            "assets/ic2/textures/blocks/steam/coke_kiln_active.png",
            "assets/ic2/textures/blocks/steam/refractory_bricks.png",
            "assets/ic2/textures/gui/container/coke_kiln.png",
            "ic2/core/block/BlockSteamRepressurizer.class",
            "ic2/core/block/machine/tileentity/TileEntitySteamRepressurizerAdded.class",
            "ic2/core/block/machine/container/ContainerSteamRepressurizer.class",
            "ic2/core/block/machine/gui/GuiSteamRepressurizer.class",
            "assets/ic2/textures/gui/container/steam_repressurizer.png",
            "ic2/core/block/BlockIndustrialWorkbench.class",
            "ic2/core/block/machine/tileentity/TileEntityIndustrialWorkbenchAdded.class",
            "ic2/core/block/machine/container/ContainerIndustrialWorkbench.class",
            "ic2/core/block/machine/gui/GuiIndustrialWorkbench.class",
            "assets/ic2/textures/blocks/machine/misc/industrial_workbench_front.png",
            "assets/ic2/textures/gui/container/industrial_workbench.png",
            "ic2/core/block/BlockBatchCrafter.class",
            "ic2/core/block/machine/tileentity/TileEntityBatchCrafterAdded.class",
            "ic2/core/block/machine/container/ContainerBatchCrafter.class",
            "ic2/core/block/machine/gui/GuiBatchCrafter.class",
            "assets/ic2/textures/gui/container/batch_crafter.png",
            "ic2/core/block/BlockTradingTerminal.class",
            "ic2/core/block/personal/TileEntityTradingTerminalAdded.class",
            "ic2/core/block/personal/container/ContainerTradingTerminal.class",
            "ic2/core/block/personal/gui/GuiTradingTerminal.class",
            "assets/ic2/textures/blocks/personal/trading_terminal_front.png",
            "assets/ic2/textures/blocks/personal/trading_terminal_top.png",
            "assets/ic2/textures/blocks/personal/trading_terminal_bottom.png",
            "assets/ic2/textures/blocks/personal/trading_terminal_leftrightback.png",
            "assets/ic2/textures/gui/container/trading_terminal.png",
            "ic2/core/block/BlockUuAssemblyBench.class",
            "ic2/core/block/machine/tileentity/TileEntityUuAssemblyBenchAdded.class",
            "ic2/core/block/machine/container/ContainerUuAssemblyBench.class",
            "ic2/core/block/machine/gui/GuiUuAssemblyBench.class",
            "assets/ic2/textures/blocks/machine/uu/uu_assembly_bench_top.png",
            "assets/ic2/textures/blocks/machine/uu/uu_assembly_bench_side.png",
            "assets/ic2/textures/blocks/machine/uu/uu_assembly_bench_bottom.png",
            "ic2/core/block/BlockReactorCoolantInjector.class",
            "ic2/core/block/reactor/tileentity/TileEntityRciAdded.class",
            "ic2/core/block/reactor/tileentity/TileEntityRciRshAdded.class",
            "ic2/core/block/reactor/tileentity/TileEntityRciLzhAdded.class",
            "ic2/core/block/machine/container/ContainerRci.class",
            "ic2/core/block/machine/gui/GuiRci.class",
            "assets/ic2/textures/blocks/machine/misc/rci_rsh_sides.png",
            "assets/ic2/textures/blocks/machine/misc/rci_rsh_back.png",
            "assets/ic2/textures/blocks/machine/misc/rci_lzh_sides.png",
            "assets/ic2/textures/blocks/machine/misc/rci_lzh_back.png",
            "assets/ic2/textures/gui/container/rci.png",
            "ic2/core/block/BlockFluidPipe.class",
            "ic2/core/block/transport/TileEntityFluidPipeAdded.class",
            "ic2/core/item/block/ItemBlockFluidPipe.class",
            "assets/ic2/textures/blocks/transport/pipe_tiny.png",
            "assets/ic2/textures/blocks/transport/pipe_small.png",
            "assets/ic2/textures/blocks/transport/pipe_medium.png",
            "assets/ic2/textures/blocks/transport/pipe_large.png",
            "assets/ic2/textures/blocks/transport/pipe_side.png",
            "ic2/core/item/logistics/ItemPumpCoverAdded.class",
            "assets/ic2/textures/items/cover/pump_background.png",
            "assets/ic2/textures/items/cover/pump_foreground.png",
            "ic2/core/item/upgrade/ItemAdvancedUpgradeAdded.class",
            "assets/ic2/textures/items/upgrade/advanced_ejector.png",
            "assets/ic2/textures/items/upgrade/advanced_pulling.png",
            "assets/ic2/textures/items/upgrade/advanced_fluid_ejector.png",
            "assets/ic2/textures/items/upgrade/advanced_fluid_pulling.png",
            "assets/ic2/textures/items/upgrade/fluid_pulling.png",
            "assets/ic2/textures/items/upgrade/remote_interface.png",
            "ic2/core/item/upgrade/HandHeldUpgradeFilter.class",
            "ic2/core/item/upgrade/container/ContainerUpgradeFilter.class",
            "ic2/core/item/upgrade/gui/GuiUpgradeFilter.class",
            "assets/ic2/textures/gui/container/upgrade_filter.png",
            "ic2/core/crop/GenericCropAdded.class",
            "assets/ic2/textures/blocks/crop/blazereed.1.png",
            "assets/ic2/textures/blocks/crop/withereed.1.png",
            "assets/ic2/textures/blocks/crop/flax.1.png",
            "assets/ic2/textures/items/crop/bobs_yer_uncle_ranks_berry.png",
            "assets/ic2/textures/items/crop/milk_wart.png",
            "assets/ic2/textures/items/crop/oil_berry.png",
            "ic2/core/item/ItemAddedFood.class",
            "assets/ic2/textures/blocks/crop/oak_sapling.1.png",
            "assets/ic2/textures/blocks/crop/dark_oak_sapling.5.png",
            "assets/ic2/textures/blocks/crop/beetroots.1.png",
            "assets/ic2/textures/items/crop/beetroot.png",
            "ic2/core/IC2Achievements.class",
            "ic2/core/block/machine/container/ContainerIronFurnace.class",
            "ic2/core/block/machine/container/ContainerIronFurnace$SlotExperience.class",
            "ic2/core/profile/ClassicTexturePack.class",
            "ic2/core/profile/TextureProfiles.class",
            "ic2/api/recipe/RecipeApiVersion.class",
            "ic2/api/info/Info.class",
            "ic2/core/block/BlockCreativeGeneratorAdded.class",
            "ic2/core/block/machine/tileentity/TileEntityCreativeGeneratorAdded.class",
            "assets/ic2/textures/blocks/generator/blockCreativeGenerator.png",
            "assets/ic2classic/blocks/generator/blockGenerator.png",
            "assets/ic2classic/blocks/machine/blockMacerator.png",
            "assets/ic2classic/armor/hazmat_1.png",
            "assets/ic2classic/items/itemToolDrill.png",
            "ic2/core/config/ConfigGuiFactory.class",
            "ic2/core/audio/CannerSoundHandler.class",
            "ic2/sounds/Machines/CannerOp.ogg",
            "ic2/sounds/Machines/CannerReverseOp.ogg",
            "ic2/sounds/Tools/Crowbar.ogg",
        )
        for entry in added_entries:
            if entry not in names:
                problems.append(f"added 2.8.222 content entry {entry} missing")
        if "ic2/core/init/AddedContent.class" in names:
            added_class = z.read("ic2/core/init/AddedContent.class")
            if b"itemIngotSteel" not in added_class:
                problems.append("AddedContent does not register the steel ingot")
            for token in (b"blockSteel", b"itemPlateSteel", b"itemDensePlateSteel",
                          b"itemCasingSteel", b"itemShaftSteel", b"itemBlockCuttingBladeSteel", b"blockSilver",
                          b"itemDustEmerald", b"itemDustEnderEye", b"itemDustEnderPearl",
                          b"itemDustNetherrack", b"itemDustMilk", b"itemDustTinHydrated",
                          b"itemRotorBladeBronze", b"itemShaftBronze", b"itemCoalCoke",
                          b"itemIodine", b"itemJetpackAttachmentPlate",
                          b"fluidHydrogen", b"fluidOxygen", b"FluidElectrolyzer", b"fluidCreosote", b"fluidHeavyWater", b"fluidMilk",
                          b"wooden_storage_box", b"StorageBox", b"bronze_tank", b"TankIridium", b"chunkLoaderBlock", b"ChunkLoaderAdded", b"compactBufferBlock", b"CompactItemBuffer", b"weightedItemDistributorBlock", b"WeightedItemDistributorAdded", b"weightedFluidDistributorBlock", b"WeightedFluidDistributorAdded", b"cokeKilnBlock", b"CokeKilnAdded", b"refractory_bricks", b"steamRepressurizerBlock", b"SteamRepressurizerAdded", b"industrialWorkbenchBlock", b"IndustrialWorkbenchAdded", b"batchCrafterBlock", b"BatchCrafterAdded", b"tradingTerminalBlock", b"TradingTerminalAdded", b"uuAssemblyBenchBlock", b"UuAssemblyBenchAdded", b"rciRshBlock", b"RciRshAdded", b"rciLzhBlock", b"RciLzhAdded", b"fluidPipeBlock", b"FluidPipeAdded", b"pumpCoverItem", b"advancedUpgradeItem", b"bobsBerry", b"blazereed", b"initCrops", b"beetrootItem", b"oak_sapling", b"creativeGeneratorBlock"):
                if token not in added_class:
                    problems.append(f"AddedContent does not register {token.decode()}")
            # Items with their own classes carry their registry name in
            # their own class file (passed to the ItemAdded constructor).
            for entry, token in (
                    ("ic2/core/item/resources/ItemBronzeRotor.class", b"itemRotorBronze"),
                    ("ic2/core/item/ItemIodineTablet.class", b"itemIodineTablet"),
                    ("ic2/core/item/reactor/ItemIridiumReflector.class", b"itemReactorIridiumReflector"),
                    ("ic2/core/item/reactor/ItemHeatpack.class", b"itemReactorHeatpack"),
                    ("ic2/core/block/BlockElectrolyzer.class", b"blockElectrolyzer")):
                if entry in names and token not in z.read(entry):
                    problems.append(f"{entry} does not register {token.decode()}")
            # Point 35: achievement names live in the achievements class.
            if "ic2/core/IC2Achievements.class" in names:
                ach_class = z.read("ic2/core/IC2Achievements.class")
                for token in (b"buildIDrill", b"buildJetpack", b"fallWithJetpack",
                              b"replicateObject", b"explodeMachine", b"getZapped",
                              b"compressUranium", b"acquireMatter"):
                    if token not in ach_class:
                        problems.append(f"IC2Achievements does not register {token.decode()}")
        if CORE_ENTRY not in names:
            problems.append(f"{CORE_ENTRY} missing")
            return problems
        data = z.read(CORE_ENTRY)
    try:
        value = find_mcversion(data)
    except (ValueError, struct.error, IndexError, KeyError) as exc:
        problems.append(f"{CORE_ENTRY} annotation undecodable: {exc}")
        return problems
    if value != EXPECTED_VALUE:
        problems.append(f"@MCVersion value is {value!r}, expected {EXPECTED_VALUE!r} "
                        "(FML would ignore the coremod)")
    return problems


def main():
    release_dir = Path(sys.argv[1] if len(sys.argv) > 1 else "build/release")
    jars = sorted(release_dir.glob("*.jar"))
    if not jars:
        raise SystemExit(f"No JARs found in {release_dir}")
    failed = False
    for jar in jars:
        if jar.name.endswith("-sources.jar"):
            # Sources jar: patched/added .java sources only. It must carry
            # the entry-point and added-content sources and no binaries.
            with zipfile.ZipFile(jar) as z:
                names = z.namelist()
                problems = []
                if "ic2/core/IC2.java" not in names:
                    problems.append("sources jar misses ic2/core/IC2.java")
                if "ic2/core/init/AddedContent.java" not in names:
                    problems.append("sources jar misses ic2/core/init/AddedContent.java")
                if any(n.endswith(".class") for n in names):
                    problems.append("sources jar must not contain .class files")
            if problems:
                failed = True
                for problem in problems:
                    print(f"FAIL {jar.name}: {problem}")
            else:
                print(f"OK {jar.name}: sources jar (full-mod checks skipped)")
            continue
        if jar.name.endswith("-api.jar"):
            # API-only jar (UniDict, IC2-FORK-TASK-2 P5): carries just
            # ic2/api/** + AdvRecipe classes by design, so the full-mod
            # checks (nested EJML, mcmod.info, content) do not apply. The
            # API contract itself is verified by check_api_contract.py.
            with zipfile.ZipFile(jar) as z:
                names = z.namelist()
                problems = []
                if "ic2/api/recipe/RecipeApiVersion.class" not in names:
                    problems.append("api jar misses ic2/api/recipe/RecipeApiVersion.class")
                if "ic2/api/recipe/Recipes.class" not in names:
                    problems.append("api jar misses ic2/api/recipe/Recipes.class")
                if "ic2/core/IC2.class" in names:
                    problems.append("api jar must not contain the full mod (ic2/core/IC2.class found)")
            if problems:
                failed = True
                for problem in problems:
                    print(f"FAIL {jar.name}: {problem}")
            else:
                print(f"OK {jar.name}: API-only jar (full-mod checks skipped)")
            continue
        if jar.name.endswith("-dev.jar"):
            # Dev jar (UniDict, IC2-FORK-TASK): MCP-named by design, so the
            # SRG-oriented checks in check_jar do not apply. It only has to
            # carry the API flavour marker and the ported content classes.
            with zipfile.ZipFile(jar) as z:
                names = z.namelist()
                problems = []
                if "ic2/api/recipe/RecipeApiVersion.class" not in names:
                    problems.append("dev jar misses ic2/api/recipe/RecipeApiVersion.class")
                elif b"API_FLAVOUR" not in z.read("ic2/api/recipe/RecipeApiVersion.class"):
                    problems.append("RecipeApiVersion misses the API_FLAVOUR marker")
                if "ic2/api/info/Info.class" not in names or b"API_FLAVOUR" not in z.read("ic2/api/info/Info.class"):
                    problems.append("Info misses the API_FLAVOUR marker")
                if "ic2/core/init/AddedContent.class" not in names:
                    problems.append("dev jar misses AddedContent")
            if problems:
                failed = True
                for problem in problems:
                    print(f"FAIL {jar.name}: {problem}")
            else:
                print(f"OK {jar.name}: dev jar with API_FLAVOUR marker (MCP names, checks skipped)")
            continue
        problems = check_jar(jar)
        if problems:
            failed = True
            for problem in problems:
                print(f"FAIL {jar.name}: {problem}")
        else:
            print(f"OK {jar.name}: IFMLLoadingPlugin.MCVersion={EXPECTED_VALUE!r}, EJML classes bundled directly")
    if failed:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
