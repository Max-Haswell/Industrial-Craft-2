# UniDict / addon API contract

Status of `IC2-FORK-TASK-2` (items P1–P7) and the standing guarantees this
fork gives to addons. Implemented in v2.2.882-experimental.

## The contract (frozen unless announced)

- `ic2.api.recipe.RecipeApiVersion.API_FLAVOUR` and
  `ic2.api.info.Info.API_FLAVOUR` are both `"legacy"`.
- `ic2.api.recipe.Recipes` keeps all 2.2.828 public static manager fields
  (`macerator`, `compressor`, `extractor`, `centrifuge`, `oreWashing`,
  `metalformerRolling`, `metalformerExtruding`, `metalformerCutting`, and
  `blastfurance` — the historical misspelling is API and will not be
  renamed), `Map<IRecipeInput, RecipeOutput> getRecipes()` (no
  `getRecipeMap()`), and `ic2.core.AdvRecipe` / `AdvShapelessRecipe` with
  their public `input` fields.
- `getRecipes()` stays mutable through `Map.put` (backed by
  `BasicMachineRecipeManager`): replacing an existing key's value writes
  through to the live recipe map.
- Release artifacts: `-client.jar`, `-server.jar`, `-dev.jar`
  (MCP-named, compile-time only) and `-api.jar` (only `ic2/api/**` +
  `ic2/core/AdvRecipe*.class`, built from the same overlay sources as the
  release jars; also compile-time only).

## P1 — API presence is verified per jar in CI

`scripts/check_api_contract.py jars build/release` runs on every build:
each jar (client, server, dev, api) must contain the recipe API classes,
all `Recipes` fields, `AdvRecipe`/`AdvShapelessRecipe.input`,
`IMachineRecipeManager.getRecipes()`, and an `API_FLAVOUR` constant equal
to the sources. The API previously reached the jars only through the
upstream `zipTree` overlay; its silent disappearance now fails the build.

## P2 — Marker/layout consistency is verified in CI

`scripts/check_api_contract.py source` runs before compilation. If
`ic2/core/recipe/AdvRecipe.java` (1.12.2 layout) appears while
`API_FLAVOUR` is still `"legacy"` — or the marker says `"modern"`
without the new classes — the build fails with "update API_FLAVOUR and
notify UniDict".

## P3 — `getRecipes()` mutability is regression-tested in CI

`scripts/test_recipe_api.sh` compiles `scripts/RecipeMutabilityTest.java`
against the built `-dev` jar, assigns
`Recipes.macerator = new BasicMachineRecipeManager()` (exactly what the
macerator tile-entity initializer does in game), adds a recipe, replaces
its output via `getRecipes().put(existingKey, newValue)` (the operation
UniDict switched to in 2.9.38) and asserts the replacement is visible both
via a fresh `getRecipes()` and via `getOutputFor`.

## P4 — `blockCutter` alias

`Recipes` (now compiled from `src/main/java/ic2/api/recipe/Recipes.java`,
field-identical to 2.2.828) additionally has
`@Deprecated public static IMachineRecipeManager blockCutter`, assigned
in `IC2.init` to the same object as `metalformerCutting` (the managers
themselves are assigned by tile-entity class initializers during
pre-init). The existing lowercase `blockcutter` field is untouched.

## P5 — API-only artifact

`./gradlew release` also produces `Industrial.Craft.2-<ver>-api.jar`
(see above), attached to every GitHub Release from v2.2.882 on.

## P6 — Joint smoke test (optional in CI)

`scripts/smoke_test_unidict.sh` downloads the latest UniDict release,
boots a Forge 1.7.10 dedicated server with UniDict + this fork, and
asserts: log contains `IC2 recipe API flavour: legacy`, contains neither
`IC2 uses the 1.12.2 package layout` nor
`This IC2 build uses the 1.12.2 recipe API`, and the server reaches
`Done`. It runs as a non-blocking (`continue-on-error`) workflow step.
Note: it uses the fork's **client** flavour jar — the server flavour
requires the EventHelper/Bukkit environment and cannot boot on a plain
Forge server; the `ic2/api/**` classes are identical in both flavours
(same compiled sources + same overlay, and P1 verifies them in every
jar).

## P7 — If/when the 1.12.2 API migration happens

Agreed order, so UniDict and other addons do not break:

1. Add the new classes alongside (`ic2/core/recipe/AdvRecipe` extending
   `ic2/core/AdvRecipe`); keep the old ones with their public `input`.
2. Add `getRecipeMap()` next to `getRecipes()`; keep `getRecipes()` as a
   `@Deprecated` delegate.
3. Only then flip `API_FLAVOUR` to `"modern"` and send UniDict the
   key/value types of `getRecipeMap()` so it can add the second code path
   and switch by marker. UniDict must be notified in the fork task
   *before* the marker flips (P2's CI check enforces the tree/marker
   consistency, but the notification is a human step).
