#!/usr/bin/env python3
"""Static flavour-isolation check for the client/server split.

Fails (exit 1) when:

* a shared (``src/main/java``) or client (``src/client/java``) source
  references EventHelper (``com.gamerforea.eventhelper``) or Bukkit
  (``org.bukkit``) classes -- the client jar must stay free of both;
* the server sources (``src/server/java``) stop referencing EventHelper
  (sanity check: the server flavour must keep its Bukkit-event behaviour);
* the client and server ``EventConfig`` classes declare different config
  fields, or the client/server ``ModUtils`` / ``FakePlayerContainer`` /
  ``ModNexusFactory`` facades expose different public methods -- the shared
  sources must compile unchanged against either flavour.

Run locally or in CI before the Gradle build:  python3 scripts/check_variant_isolation.py
The Gradle ``verifyClientJar``/``verifyServerJar`` tasks repeat the
reference check against the compiled jars.
"""

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "src/main/java"
CLIENT = ROOT / "src/client/java"
SERVER = ROOT / "src/server/java"

FORBIDDEN = ("com.gamerforea.eventhelper", "org.bukkit")

errors = []


def java_files(base):
    return sorted(base.rglob("*.java")) if base.is_dir() else []


def check_no_forbidden(base, label):
    for path in java_files(base):
        text = path.read_text(encoding="utf-8", errors="ignore")
        for token in FORBIDDEN:
            if token in text:
                errors.append(f"{label}: {path.relative_to(ROOT)} references {token}")


def public_api(path):
    """Public method signatures (name + parameter types, annotations stripped)."""
    text = path.read_text(encoding="utf-8", errors="ignore")
    text = re.sub(r"//.*", "", text)
    text = re.sub(r"/\*.*?\*/", "", text, flags=re.S)
    sigs = set()
    for m in re.finditer(
        r"public\s+(?:static\s+)?(?:final\s+)?[\w<>\[\],\s]*?\s(\w+)\s*\(([^)]*)\)", text
    ):
        name, params = m.group(1), m.group(2)
        params = re.sub(r"@\w+(?:\([^)]*\))?\s*", "", params)
        params = re.sub(r"\s+", " ", params).strip()
        params = re.sub(r"\s*,\s*", ",", params)
        types = tuple(
            " ".join(p.split()[:-1]) if p.split() else p  # drop parameter names
            for p in params.split(",")
            if p.strip()
        )
        sigs.add((name, types))
    return sigs


def config_fields(path):
    """(field name, declared type) for public static fields."""
    text = path.read_text(encoding="utf-8", errors="ignore")
    fields = {}
    for m in re.finditer(r"public\s+static\s+(?:final\s+)?([\w.]+)\s+(\w+)\s*=", text):
        fields[m.group(2)] = m.group(1)
    return fields


def compare_api(relpath):
    client = ROOT / "src/client/java" / relpath
    server = ROOT / "src/server/java" / relpath
    if not client.exists() or not server.exists():
        errors.append(f"missing flavour file(s) for {relpath}")
        return
    c_api, s_api = public_api(client), public_api(server)
    if c_api != s_api:
        errors.append(
            f"public API mismatch in {relpath}:\n"
            f"  client-only: {sorted(c_api - s_api)}\n"
            f"  server-only: {sorted(s_api - c_api)}"
        )


check_no_forbidden(MAIN, "shared sources must not use EventHelper/Bukkit")
check_no_forbidden(CLIENT, "client sources must not use EventHelper/Bukkit")

server_text = "\n".join(
    p.read_text(encoding="utf-8", errors="ignore") for p in java_files(SERVER)
)
if "com.gamerforea.eventhelper" not in server_text:
    errors.append("server sources no longer reference EventHelper (server flavour broken?)")

for relpath in (
    "com/gamerforea/ic2/ModUtils.java",
    "com/gamerforea/ic2/fake/FakePlayerContainer.java",
    "com/gamerforea/ic2/nexus/ModNexusFactory.java",
):
    compare_api(relpath)

c_fields = config_fields(CLIENT / "com/gamerforea/ic2/EventConfig.java")
s_fields = config_fields(SERVER / "com/gamerforea/ic2/EventConfig.java")
if set(c_fields) != set(s_fields):
    errors.append(
        "EventConfig field mismatch between flavours:\n"
        f"  client-only: {sorted(set(c_fields) - set(s_fields))}\n"
        f"  server-only: {sorted(set(s_fields) - set(c_fields))}"
    )
else:
    for name in sorted(c_fields):
        ct, st = c_fields[name], s_fields[name]
        # ItemBlockList is EventHelper's type on the server and the own
        # client type on the client; every other field type must match.
        if ct != st and not (ct.endswith("ItemBlockList") and st.endswith("ItemBlockList")):
            errors.append(f"EventConfig.{name}: client type {ct} != server type {st}")

if errors:
    print("Variant isolation check FAILED:")
    for e in errors:
        print(" -", e)
    sys.exit(1)

print(
    "Variant isolation OK: "
    f"{len(java_files(MAIN))} shared + {len(java_files(CLIENT))} client sources "
    "are free of EventHelper/Bukkit; both flavours expose the same facade API "
    f"and EventConfig fields ({len(c_fields)})."
)
