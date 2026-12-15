#!/usr/bin/env bash
# UniDict P3 contract test: getRecipes() must stay mutable through put()
# (see scripts/RecipeMutabilityTest.java). Runs against the built -dev jar
# (MCP names) plus the deobfuscated Minecraft/Forge jars from the
# ForgeGradle workspace, so it needs `setupCIWorkspace` and `release` to
# have run first (the CI workflow guarantees that order).
set -euo pipefail

DEV_JAR="$(ls build/release/*-dev.jar 2>/dev/null | head -1)"
if [ -z "$DEV_JAR" ]; then
    echo "FAIL: no -dev jar in build/release (run ./gradlew release first)" >&2
    exit 1
fi

# ForgeGradle 1.2 caches the deobfuscated (MCP-named) forge binary here.
FORGE_JAR="$(find "$HOME/.gradle/caches/minecraft" -name 'forgeBin*.jar' 2>/dev/null | head -1)"
if [ -z "$FORGE_JAR" ]; then
    echo "FAIL: forgeBin jar not found under $HOME/.gradle/caches/minecraft" >&2
    echo "(run ./gradlew setupCIWorkspace first)" >&2
    exit 1
fi

# Minecraft's runtime libraries (guava & friends) as resolved by Gradle.
LIBS="$(find "$HOME/.gradle/caches/modules-2/files-2.1" -name '*.jar' \
    ! -name '*-sources.jar' ! -name '*-javadoc.jar' 2>/dev/null | sort | tr '\n' ':')"

CP="$DEV_JAR:$FORGE_JAR:$LIBS"
OUT="$(mktemp -d)"
echo "== compiling RecipeMutabilityTest against $(basename "$DEV_JAR") =="
javac -cp "$CP" -d "$OUT" scripts/RecipeMutabilityTest.java scripts/TradeInventoryPaymentTest.java scripts/AdjacentInventoryTest.java
echo "== running =="
java -cp "$OUT:$CP" RecipeMutabilityTest
java -cp "$OUT:$CP" TradeInventoryPaymentTest
java -cp "$OUT:$CP" ic2.core.util.AdjacentInventoryTest

# The fluid registry requires Minecraft/Forge startup. Compile a test-only
# mod for the later real-server smoke test instead of launching it here.
FLUID_OUT="$OUT/fluid-test"
mkdir -p "$FLUID_OUT" build/fluid-test
javac -cp "$CP" -d "$FLUID_OUT" scripts/FluidTankUtilTest.java scripts/FluidTestMod.java
jar cf build/fluid-test/fluid-test.jar -C "$FLUID_OUT" .
