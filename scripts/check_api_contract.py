#!/usr/bin/env python3
"""UniDict API contract checks (IC2-FORK-TASK-2 items P1 and P2).

The fork's addon compatibility rests on the release jars silently
inheriting ic2/api/** and ic2/core/AdvRecipe*.class from the upstream
2.2.828 jar via the zipTree overlay. Any change to copy order,
duplicatesStrategy or the upstream jar breaks addons (UniDict first)
without a compile error. This script makes that breakage loud:

  python3 scripts/check_api_contract.py source
      P2: the API_FLAVOUR marker (ic2.api.recipe.RecipeApiVersion and
      ic2.api.info.Info) must agree with the source tree layout. If
      ic2/core/recipe/AdvRecipe.java (the 1.12.2 layout) exists while the
      marker still says "legacy" - or the marker says "modern" without
      the new classes - the build fails: update the marker and notify
      UniDict BEFORE changing the recipe API layout.

  python3 scripts/check_api_contract.py jars <dir>
      P1: every jar in <dir> (client, server, dev, api) must contain the
      legacy recipe API classes; ic2.api.recipe.Recipes must keep all its
      public static manager fields (including the historical misspelling
      "blastfurance" and the "blockCutter" alias); AdvRecipe /
      AdvShapelessRecipe must keep their public "input" field;
      IMachineRecipeManager must keep getRecipes(); and the compiled
      API_FLAVOUR constant must equal the marker in the sources.

Run from the repository root.
"""
import re
import struct
import sys
import zipfile
from pathlib import Path

RECIPE_API_VERSION_JAVA = Path("src/main/java/ic2/api/recipe/RecipeApiVersion.java")
INFO_JAVA = Path("src/main/java/ic2/api/info/Info.java")
RECIPES_JAVA = Path("src/main/java/ic2/api/recipe/Recipes.java")
IC2_JAVA = Path("src/main/java/ic2/core/IC2.java")
MODERN_ADV_RECIPE = Path("src/main/java/ic2/core/recipe/AdvRecipe.java")

REQUIRED_CLASSES = (
    "ic2/api/recipe/Recipes.class",
    "ic2/api/recipe/IRecipeInput.class",
    "ic2/api/recipe/RecipeOutput.class",
    "ic2/api/recipe/IMachineRecipeManager.class",
    "ic2/api/recipe/RecipeApiVersion.class",
    "ic2/api/info/Info.class",
    "ic2/core/AdvRecipe.class",
    "ic2/core/AdvShapelessRecipe.class",
)

# All public static manager fields of the 2.2.828 Recipes class plus the
# blockCutter compatibility alias (P4). Renaming or dropping any of these
# breaks addons; "blastfurance" is a historical misspelling and part of
# the API.
REQUIRED_RECIPES_FIELDS = (
    "macerator", "extractor", "compressor", "centrifuge", "blockcutter",
    "blastfurance", "recycler", "metalformerExtruding", "metalformerCutting",
    "metalformerRolling", "oreWashing", "cannerBottle", "cannerEnrich",
    "matterAmplifier", "scrapboxDrops", "recyclerBlacklist",
    "recyclerWhitelist", "advRecipes", "semiFluidGenerator",
    "FluidHeatGenerator", "liquidCooldownManager", "liquidHeatupManager",
    "blockCutter",
)

NOTIFY = ("update API_FLAVOUR and notify UniDict before changing the "
          "recipe API layout (обнови маркер и уведоми UniDict)")


# ------------------------------------------------------------------ source
def source_flavour():
    flavours = {}
    for path in (RECIPE_API_VERSION_JAVA, INFO_JAVA):
        m = re.search(r'API_FLAVOUR\s*=\s*"([^"]+)"', path.read_text(encoding="utf-8"))
        if not m:
            raise SystemExit(f"FAIL source: no API_FLAVOUR constant in {path}")
        flavours[str(path)] = m.group(1)
    values = set(flavours.values())
    if len(values) != 1:
        raise SystemExit(f"FAIL source: API_FLAVOUR markers disagree: {flavours} - {NOTIFY}")
    return values.pop()


def check_source():
    flavour = source_flavour()
    if flavour not in ("legacy", "modern"):
        raise SystemExit(f"FAIL source: unknown API_FLAVOUR {flavour!r} - {NOTIFY}")
    modern = MODERN_ADV_RECIPE.exists()
    if flavour == "legacy" and modern:
        raise SystemExit(
            f"FAIL source: {MODERN_ADV_RECIPE} exists (1.12.2 package layout) but "
            f"API_FLAVOUR is still \"legacy\" - {NOTIFY}")
    if flavour == "modern" and not modern:
        raise SystemExit(
            f"FAIL source: API_FLAVOUR is \"modern\" but {MODERN_ADV_RECIPE} does not "
            f"exist - {NOTIFY}")
    # P4 guards: the alias must stay declared and stay wired to
    # metalformerCutting, otherwise it silently decays to null.
    if not RECIPES_JAVA.exists():
        raise SystemExit(f"FAIL source: {RECIPES_JAVA} missing (Recipes must stay "
                         "source-visible so the contract can evolve safely)")
    if not re.search(r"\bblockCutter\b", RECIPES_JAVA.read_text(encoding="utf-8")):
        raise SystemExit("FAIL source: Recipes.java lost the blockCutter alias field (P4)")
    if not re.search(r"Recipes\.blockCutter\s*=\s*Recipes\.metalformerCutting",
                     IC2_JAVA.read_text(encoding="utf-8")):
        raise SystemExit("FAIL source: IC2.init no longer assigns "
                         "Recipes.blockCutter = Recipes.metalformerCutting (P4)")
    print(f"OK source: API_FLAVOUR={flavour!r}, layout "
          f"{'modern (ic2.core.recipe)' if modern else 'legacy (ic2.core)'}, "
          "blockCutter alias wired")
    return flavour


# -------------------------------------------------------------- class parse
def parse_class(data):
    """Return {'fields': {name: (descriptor, constant)}, 'methods': {(name, desc)}}."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        raise ValueError("not a class file")
    (cp_count,) = struct.unpack_from(">H", data, 8)
    utf8, strings = {}, {}
    off, idx = 10, 1
    while idx < cp_count:
        tag = data[off]
        off += 1
        if tag == 1:
            (ln,) = struct.unpack_from(">H", data, off)
            off += 2
            utf8[idx] = data[off:off + ln].decode("utf-8", "replace")
            off += ln
        elif tag == 8:
            (strings[idx],) = struct.unpack_from(">H", data, off)
            off += 2
        elif tag in (7, 16, 19, 20):
            off += 2
        elif tag == 15:
            off += 3
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            off += 4
        elif tag in (5, 6):
            off += 8
            idx += 1
        else:
            raise ValueError(f"unknown constant pool tag {tag}")
        idx += 1

    def skip_attributes(off):
        (count,) = struct.unpack_from(">H", data, off)
        off += 2
        attrs = {}
        for _ in range(count):
            (name_idx, ln) = struct.unpack_from(">HI", data, off)
            body = data[off + 6:off + 6 + ln]
            attrs[utf8.get(name_idx)] = body
            off += 6 + ln
        return attrs, off

    off += 6  # access, this, super
    (iface_count,) = struct.unpack_from(">H", data, off)
    off += 2 + 2 * iface_count

    fields = {}
    (count,) = struct.unpack_from(">H", data, off)
    off += 2
    for _ in range(count):
        _, name_idx, desc_idx = struct.unpack_from(">HHH", data, off)
        off += 6
        attrs, off = skip_attributes(off)
        constant = None
        if "ConstantValue" in attrs:
            (ci,) = struct.unpack_from(">H", attrs["ConstantValue"], 0)
            if ci in strings:
                constant = utf8.get(strings[ci])
            elif ci in utf8:
                constant = utf8[ci]
        fields[utf8.get(name_idx)] = (utf8.get(desc_idx), constant)

    methods = set()
    (count,) = struct.unpack_from(">H", data, off)
    off += 2
    for _ in range(count):
        _, name_idx, desc_idx = struct.unpack_from(">HHH", data, off)
        off += 6
        _, off = skip_attributes(off)
        methods.add((utf8.get(name_idx), utf8.get(desc_idx)))
    return {"fields": fields, "methods": methods}


# -------------------------------------------------------------------- jars
def check_jar(path, flavour):
    problems = []
    with zipfile.ZipFile(path) as z:
        names = set(z.namelist())
        for entry in REQUIRED_CLASSES:
            if entry not in names:
                problems.append(f"missing class {entry} (API silently lost from overlay?)")
        if "ic2/api/recipe/Recipes.class" in names:
            recipes = parse_class(z.read("ic2/api/recipe/Recipes.class"))
            for field in REQUIRED_RECIPES_FIELDS:
                if field not in recipes["fields"]:
                    problems.append(f"Recipes lost field {field!r}")
        if "ic2/api/recipe/IMachineRecipeManager.class" in names:
            manager = parse_class(z.read("ic2/api/recipe/IMachineRecipeManager.class"))
            if ("getRecipes", "()Ljava/util/Map;") not in manager["methods"]:
                problems.append("IMachineRecipeManager lost getRecipes() - the 1.12.2 "
                                "layout must not replace it silently")
        for cls in ("ic2/core/AdvRecipe.class", "ic2/core/AdvShapelessRecipe.class"):
            if cls in names and "input" not in parse_class(z.read(cls))["fields"]:
                problems.append(f"{cls} lost its public 'input' field")
        for cls in ("ic2/api/recipe/RecipeApiVersion.class", "ic2/api/info/Info.class"):
            if cls in names:
                field = parse_class(z.read(cls))["fields"].get("API_FLAVOUR")
                if field is None:
                    problems.append(f"{cls} lost the API_FLAVOUR field")
                elif field[1] != flavour:
                    problems.append(f"{cls} API_FLAVOUR is {field[1]!r}, sources say "
                                    f"{flavour!r} - {NOTIFY}")
    return problems


def check_jars(directory):
    flavour = source_flavour()
    jars = sorted(Path(directory).glob("*.jar"))
    if not jars:
        raise SystemExit(f"No JARs found in {directory}")
    failed = False
    for jar in jars:
        if jar.name.endswith("-sources.jar"):
            # Sources jar carries .java files only; the class-level API
            # contract does not apply (same reasoning as the sources
            # branch in check_jar_metadata.py).
            print(f"OK {jar.name}: sources jar (API contract checks skipped)")
            continue
        problems = check_jar(jar, flavour)
        if problems:
            failed = True
            for problem in problems:
                print(f"FAIL {jar.name}: {problem}")
        else:
            print(f"OK {jar.name}: legacy recipe API contract intact "
                  f"(API_FLAVOUR={flavour!r})")
    if failed:
        raise SystemExit(1)


def main():
    if len(sys.argv) >= 2 and sys.argv[1] == "source":
        check_source()
    elif len(sys.argv) >= 3 and sys.argv[1] == "jars":
        check_jars(sys.argv[2])
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main()
