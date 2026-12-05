# IC2-FakePlayers

IndustrialCraft 2 (2.2.827-experimental, Minecraft 1.7.10) patched with
Bukkit protection-event support: machines, tools, explosions and terraformers
fire Bukkit events through the EventHelper mod, so WorldGuard /
GriefPrevention-style protection plugins can allow or deny their actions.

## Flavours

Every release build produces **two jars** from the same patched sources:

| Jar | Where to install | EventHelper required? |
| --- | --- | --- |
| `industrialcraft-2-2.2.827-experimental-client.jar` | Players' clients, singleplayer | **No** — neither EventHelper nor Bukkit is needed |
| `industrialcraft-2-2.2.827-experimental-server.jar` | Bukkit/Forge hybrid server (Cauldron/Mohist etc.) | **Yes** — install [EventHelper](https://github.com/gamerforEA/EventHelper) next to it |

The client jar behaves like vanilla IC2 wherever the server jar would ask
EventHelper/Bukkit for permission (no protection system exists without them).
The server jar keeps the original behaviour exactly: every check is forwarded
to EventHelper, and the jar refuses to work without the EventHelper mod.

## Building

Requires JDK 8 (ForgeGradle 1.2 / Minecraft 1.7.10):

```sh
./gradlew setupDecompWorkspace   # once, downloads/decompiles Minecraft 1.7.10
./gradlew release                # builds + verifies both flavour jars
```

Output: `build/release/` with the client and server jars above
(`build/libs/` has the same jars; the plain `jar` task still builds the
server flavour under its historical unclassified name for the dev workspace).

`./gradlew build` also builds both flavours. The client build is compiled
**without** the Bukkit/EventHelper jars on the classpath, and the
`verifyClientJar` task fails the build if the client jar contains any
EventHelper/Bukkit class reference; `verifyServerJar` fails if the server
jar stops referencing EventHelper.

## Releases on GitHub

`.github/workflows/build-and-release.yml` builds both jars on every push and
pull request (artifacts attached to the workflow run). Pushing a version tag
publishes a GitHub Release with both jars attached:

```sh
git tag v2.2.827-experimental.1
git push origin v2.2.827-experimental.1
```

## Source layout

Analysis of the original sources: 43 of 67 files touched EventHelper/Bukkit,
directly or via `EventConfig`/`ModUtils`. All of those calls now go through a
small own facade in `com.gamerforea.ic2`, which exists in two flavours with
identical APIs:

- `src/main/java` — shared patched IC2 classes. Must never reference
  EventHelper or Bukkit directly (enforced by the client compile classpath
  and by `scripts/check_variant_isolation.py`).
- `src/server/java` — facade backed by EventHelper (`ModUtils`,
  `EventConfig` with EventHelper config annotations, fake-player container /
  nexus factory delegating to EventHelper).
- `src/client/java` — same facade backed by vanilla `FakePlayerFactory` and
  plain Forge config. No EventHelper/Bukkit references at all.

Both flavours use the same config file `config/Events/IC2.cfg` with the same
categories, names and defaults, and the same `[IC2]` fake-player profile and
NBT keys, so worlds and configs are interchangeable between the jars. The
only intentional default differences on the client are `explosionEnabled`,
`plasmaEnabled` and `radiationEnabled` defaulting to `true` (vanilla IC2
behaviour in singleplayer; the server flavour keeps them opt-in).
