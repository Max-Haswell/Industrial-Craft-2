#!/usr/bin/env python3
"""Create Russian release notes from the actual built filenames and commit.

Follows the formatting used by the Immersive Engineering releases:
title "IndustrialCraft 2 — v<version>", a "### Внесённые изменения"
section and a numbered "### Установка" section.
Writes build/release/RELEASE_NOTES.md and prints the release title to
stdout.

The changes section is a table with one row per change since the
previous version tag (oldest first):

| # | Тип | Описание изменения | Коммит |
|---|-----|--------------------|--------|
| 1 | Исправлено | Что сделано и зачем | [a1b2c3d](https://github.com/owner/repo/commit/<full-sha>) |

Changes are taken from the commit message body: every body line
starting with "- " becomes one row. The type is derived from the
leading verb of the change, falling back to "Изменено". When the
commit body has no such lines, the commit subject is used (with a
leading "Релиз <version>: " prefix stripped when present). If the
previous tag cannot be determined, only the tagged commit itself is
listed.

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
    """Change bullets from a commit message.

    Body lines starting with "- " (one change per line). Falls back to a
    single bullet built from the subject when the body has none.
    """
    lines = message.strip().splitlines()
    if not lines:
        return []
    subject = " ".join(lines[0].split())
    bullets = []
    for line in lines[1:]:
        line = line.strip()
        if line.startswith("- "):
            text = line[2:].strip()
            # Service bullets about the version bump itself are noise in
            # the public notes - the version is already in the title.
            if re.match(r"Версия\s*\+1\b", text):
                continue
            bullets.append(text.rstrip("."))
    # The notes are Russian: prefer the Russian bullets of the commit
    # (our commit template carries an English body plus Russian "- "
    # bullets); English-only commits keep theirs.
    russian = [b for b in bullets if re.search(r"[А-Яа-яЁё]", b)]
    if russian:
        return russian
    if bullets:
        return bullets
    subject = re.sub(r"^Релиз\s+[\d.]+:\s*", "", subject).rstrip(".")
    return [subject] if subject else []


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


TYPE_RULES = [
    (r"удал|убран|убрал", "Удалено"),
    (r"исправ", "Исправлено"),
    (r"добав", "Добавлено"),
    (r"обнов", "Обновлено"),
    (r"провер", "Проверено"),
    (r"измен|переработ|переимен|перенес|перенос", "Изменено"),
    (r"^(fix|fixed|fixes)\b", "Исправлено"),
    (r"^(add|added|adds)\b", "Добавлено"),
    (r"^(remove|removed|delete|deleted)\b", "Удалено"),
]


def change_type(text):
    """Change type for the notes table, from the change wording.

    The leading verb wins ("Исправлена ...", "Добавлен ..."); otherwise
    the first keyword found in the text decides. Defaults to "Изменено".
    """
    lowered = text.strip().lower()
    first_word = lowered.split(None, 1)[0] if lowered else ""
    for pattern, label in TYPE_RULES:
        if re.match(pattern, first_word) or re.match(pattern, lowered):
            return label
    for pattern, label in TYPE_RULES:
        if re.search(pattern, lowered):
            return label
    return "Изменено"


TYPE_RULES = [
    (r"удал|убран|убрал", "Удалено"),
    (r"исправ", "Исправлено"),
    (r"добав", "Добавлено"),
    (r"обнов", "Обновлено"),
    (r"провер", "Проверено"),
    (r"измен|переработ|переимен|перенес|перенос", "Изменено"),
    (r"^(fix|fixed|fixes)\b", "Исправлено"),
    (r"^(add|added|adds)\b", "Добавлено"),
    (r"^(remove|removed|delete|deleted)\b", "Удалено"),
]


def change_type(text):
    """Change type for the notes table, from the change wording.

    The leading verb wins; otherwise the first keyword found in the
    text decides. Defaults to "Изменено".
    """
    lowered = text.strip().lower()
    first_word = lowered.split(None, 1)[0] if lowered else ""
    for pattern, label in TYPE_RULES:
        if re.match(pattern, first_word) or re.match(pattern, lowered):
            return label
    for pattern, label in TYPE_RULES:
        if re.search(pattern, lowered):
            return label
    return "Изменено"


def changes_section(commits):
    slug = repo_slug()
    rows = [
        "| # | Тип | Описание изменения | Коммит |",
        "|---|-----|--------------------|--------|",
    ]
    number = 0
    for full_sha, message in commits:
        link = "[{}](https://github.com/{}/commit/{})".format(
            full_sha[:7], slug, full_sha
        )
        for bullet in extract_bullets(message):
            number += 1
            description = bullet.replace("|", chr(92) + "|")
            rows.append("| {} | {} | {} | {} |".format(
                number, change_type(bullet), description, link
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

    # Resolved by the workflow's dependency-fetch steps before the build
    # (both projects are always built against their latest releases);
    # fallbacks keep local runs of this script working.
    eh_tag = os.environ.get("EVENTHELPER_TAG", "1.7.10-1.13.8")
    eh_ver = os.environ.get("EVENTHELPER_VERSION", "1.13.8")
    nei_ver = os.environ.get("NEI_VERSION", "")
    nei_note = (
        "Обработчики рецептов NEI в этой сборке скомпилированы и проверены "
        "против NotEnoughItems {} (GTNewHorizons).\n\n".format(nei_ver)
        if nei_ver
        else ""
    )

    title = "IndustrialCraft 2 — v{}".format(version)
    body = """### Внесённые изменения

{changes}

---

### Установка

1. Установите Minecraft 1.7.10 и совместимый Forge (сборка использует Forge 10.13.4.1614).
2. На клиенте поместите `{client}` в папку `mods`.
3. На сервере поместите `{server}` в папку `mods` вместо клиентского JAR.
4. Установите на сервер [EventHelper v{eh_ver}](https://github.com/Max-Haswell/EventHelper/releases/tag/{eh_tag}) (совместим с ядром HaswellCore; каждая сборка компилируется против последнего релиза EventHelper). Клиентская сборка EventHelper не требует.
5. Удалите предыдущие версии IndustrialCraft 2 из соответствующих папок `mods` и перезапустите клиент и сервер.

{nei_note}Для разработчиков аддонов в релизе также лежат `Industrial.Craft.2-v{version}-dev.jar` и `Industrial.Craft.2-v{version}-api.jar`, а также `Industrial.Craft.2-v{version}-sources.jar` с исходниками наших патчей и портированного контента — это артефакты только для компиляции и чтения кода, в папку `mods` их помещать нельзя.

""".format(version=version, changes=changes, client=clients[0], server=servers[0], eh_ver=eh_ver, eh_tag=eh_tag, nei_note=nei_note)

    (RELEASE_DIR / "RELEASE_NOTES.md").write_text(body, encoding="utf-8")
    print(title)


if __name__ == "__main__":
    main()
