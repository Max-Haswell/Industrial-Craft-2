#!/usr/bin/env python3
"""Create Russian release notes from the actual built filenames and commit.

Follows the formatting used by the Immersive Engineering releases:
title "IndustrialCraft 2 — v<version>", a "### Внесённые изменения"
section and a numbered "### Установка" section.
Writes build/release/RELEASE_NOTES.md and prints the release title to
stdout.

The changes section is a table with one row per change since the
previous version tag (oldest first):

| # | Описание изменения | Коммит |
|---|--------------------|--------|
| 1 | Что сделано и зачем | [a1b2c3d](https://github.com/owner/repo/commit/<full-sha>) |

Changes are taken from the commit message body: every line starting with
"- " must describe exactly one change in Russian and becomes one row.
A missing or non-Russian change fails validation rather than publishing
English or incomplete notes. If the previous tag cannot be determined,
only the tagged commit itself is listed.

Usage (CI):  COMMIT=<sha> python3 .github/scripts/release_notes.py
"""
import os
import pathlib
import re
import subprocess

RELEASE_DIR = pathlib.Path("build/release")


def commit_info(commit):
    """Return (full_sha, full_message) for the given commitish."""
    if not commit:
        return "", ""
    full_sha = subprocess.check_output(
        ["git", "rev-parse", commit], text=True
    ).strip()
    message = subprocess.check_output(
        ["git", "log", "-1", "--format=%B", commit], text=True
    )
    return full_sha, message


def extract_bullets(message):
    """Require explicit, separate Russian change bullets in the commit body."""
    lines = message.strip().splitlines()
    bullets = []
    for line in lines[1:]:
        line = line.strip()
        if not line.startswith("- "):
            continue
        text = line[2:].strip().rstrip(".")
        if re.match(r"Версия\s*\+1(?:\s|$)", text):
            continue
        if not re.search(r"[А-Яа-яЁё]", text):
            raise ValueError("Каждый пункт изменений должен быть на русском: " + text)
        bullets.append(text)
    if not bullets:
        raise ValueError("Добавьте в описание коммита пункты изменений на русском, каждый с новой строки и префиксом '- '")
    return bullets


def repo_slug():
    """GitHub repo slug (owner/name) for commit links."""
    slug = os.environ.get("GITHUB_REPOSITORY", "").strip()
    if slug:
        return slug
    try:
        url = subprocess.check_output(
            ["git", "remote", "get-url", "origin"], text=True,
            stderr=subprocess.DEVNULL,
        ).strip()
    except (subprocess.CalledProcessError, FileNotFoundError):
        url = ""
    match = re.search(r"github\.com[:/]([^/]+/[^/]+?)(?:\.git)?$", url)
    if match:
        return match.group(1)
    return "Max-Haswell/Industrial-Craft-2"


def commit_range(commit):
    """(full_sha, message) pairs from the previous v* tag to commit,
    oldest first. Falls back to just the tagged commit when no previous
    tag is reachable (first release, shallow history, ...)."""
    try:
        prev_tag = subprocess.check_output(
            ["git", "describe", "--tags", "--abbrev=0", "--match", "v*",
             commit + "^"],
            text=True, stderr=subprocess.DEVNULL,
        ).strip()
        shas = subprocess.check_output(
            ["git", "log", "--reverse", "--format=%H",
             prev_tag + ".." + commit],
            text=True, stderr=subprocess.DEVNULL,
        ).split()
    except (subprocess.CalledProcessError, FileNotFoundError):
        shas = []
    if not shas:
        shas = [commit]
    return [commit_info(sha) for sha in shas]


def changes_section(commits):
    slug = repo_slug()
    rows = [
        "| # | Описание изменения | Коммит |",
        "|---|--------------------|--------|",
    ]
    number = 0
    for full_sha, message in commits:
        link = "[{}](https://github.com/{}/commit/{})".format(
            full_sha[:7], slug, full_sha
        )
        try:
            bullets = extract_bullets(message)
        except ValueError as error:
            raise ValueError("Коммит {}: {}".format(full_sha[:7], error)) from error
        for bullet in bullets:
            number += 1
            description = bullet.replace("|", chr(92) + "|")
            rows.append("| {} | {} | {} |".format(
                number, description, link
            ))
    return "\n".join(rows)


def main():
    files = sorted(RELEASE_DIR.glob("*.jar"))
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

    commit = os.environ.get("COMMIT", "")
    changes = changes_section(commit_range(commit)) if commit else ""

    title = "IndustrialCraft 2 — v{}".format(version)
    body = """### Внесённые изменения

{changes}

---

### Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиенте поместите `{client}` в папку `mods`.
3. На сервере поместите `{server}` в папку `mods` вместо клиентского JAR.
4. Установите на сервер [<ins>EventHelper</ins>](https://github.com/Max-Haswell/EventHelper/releases). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии Industrial Craft 2 на клиенте и сервере, если таковые имеются.

Для разработчиков аддонов в релизе также лежат `Industrial.Craft.2-v{version}-dev.jar` и `Industrial.Craft.2-v{version}-api.jar`, а также `Industrial.Craft.2-v{version}-sources.jar` с исходниками наших патчей и портированного контента — это артефакты только для компиляции и чтения кода, в папку `mods` их помещать нельзя.

""".format(version=version, changes=changes, client=clients[0], server=servers[0])

    (RELEASE_DIR / "RELEASE_NOTES.md").write_text(body, encoding="utf-8")
    print(title)


if __name__ == "__main__":
    main()
