#!/usr/bin/env python3
"""Create Russian release notes from the actual built filenames and commit.

Follows the formatting used by the Immersive Engineering releases:
title "IndustrialCraft 2 — v<version>", a short intro, a
"## Внесённые изменения" section with the latest commit subject and a
numbered "## Установка" section. Writes build/release/RELEASE_NOTES.md
and prints the release title to stdout.

Usage (CI):  COMMIT=<sha> python3 .github/scripts/release_notes.py
"""
import os
import pathlib
import re
import subprocess

commit = os.environ.get("COMMIT", "")
release_dir = pathlib.Path("build/release")
files = sorted(release_dir.glob("*.jar"))
if not files:
    raise SystemExit("No release JARs found in build/release")

clients = [p.name for p in files if p.name.endswith("-client.jar")]
servers = [p.name for p in files if p.name.endswith("-server.jar")]
if len(clients) != 1 or len(servers) != 1:
    raise SystemExit("Expected exactly one client JAR and one server JAR")

match = re.fullmatch(r"Industrial\.Craft\.2-v(.+)-client\.jar", clients[0])
if not match or servers[0] != "Industrial.Craft.2-v" + match.group(1) + "-server.jar":
    raise SystemExit("Client and server release versions do not match")
version = match.group(1)

subject = ""
if commit:
    subject = subprocess.check_output(
        ["git", "log", "-1", "--format=%s", commit], text=True
    ).strip()
    subject = " ".join(subject.split()).rstrip(".")

title = "IndustrialCraft 2 — v{}".format(version)
body = """**IndustrialCraft 2 {version} для Minecraft 1.7.10.**

Релиз содержит клиентскую и серверную сборки из общей базы исходников. Устанавливайте только один JAR на каждой стороне.

## Внесённые изменения

{subject}.

## Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиенте поместите `{client}` в папку `mods`.
3. На сервере поместите `{server}` в папку `mods` вместо клиентского JAR.
4. Установите на сервер [EventHelper v1.13.8](https://github.com/Max-Haswell/EventHelper/releases/tag/1.7.10-1.13.8) (совместим с ядром HaswellCore). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии IndustrialCraft 2 из соответствующих папок `mods` и перезапустите клиент и сервер.

""".format(version=version, subject=subject, client=clients[0], server=servers[0])

(release_dir / "RELEASE_NOTES.md").write_text(body, encoding="utf-8")
print(title)
