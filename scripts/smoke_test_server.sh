#!/usr/bin/env bash
# Runtime smoke test: boots a real Forge 1.7.10 dedicated server with the
# built IC2 jar, waits until the world is up, soaks for a minute (world
# generation + tile ticks around spawn) and shuts it down cleanly.
#
# This exists because several startup crashes (invalid shapeless recipe,
# duplicate item registration) only surface when the game actually runs;
# compiling and static jar checks cannot see them.
#
# Usage: scripts/smoke_test_server.sh <ic2-jar>
# The client flavour jar is used: it is the full mod minus the EventHelper
# hooks (the server flavour additionally needs a Bukkit environment, which
# a plain Forge server does not provide). All mod-init code paths that
# crashed in the past (registrations, recipes, crops, achievements) are
# shared between the flavours.
#
# Optional environment:
#   SMOKE_EXTRA_MODS  colon-separated extra jar paths to drop into mods/
#   SMOKE_REQUIRE     semicolon-separated substrings that MUST appear in
#                     the server log
#   SMOKE_FORBID      semicolon-separated extra substrings that must NOT
#                     appear in the server log
#   SMOKE_FAIL_LOG    file name for the copied server log on failure
#                     (default: smoke-server.log)
set -uo pipefail

IC2_JAR="$(realpath "${1:?usage: smoke_test_server.sh <ic2-jar>}")"
FORGE_VERSION="1.7.10-10.13.4.1614-1.7.10"
INSTALLER_URL="https://maven.minecraftforge.net/net/minecraftforge/forge/${FORGE_VERSION}/forge-${FORGE_VERSION}-installer.jar"

WORK="$(mktemp -d)"
echo "smoke test workdir: $WORK"
cd "$WORK"

echo "== downloading Forge installer =="
curl -fL --retry 3 -o installer.jar "$INSTALLER_URL"
java -jar installer.jar --installServer > install.log 2>&1 || {
    echo "Forge server installation failed:"; tail -50 install.log; exit 1;
}

mkdir -p mods
cp "$IC2_JAR" mods/
if [ -n "${SMOKE_EXTRA_MODS:-}" ]; then
    IFS=':' read -ra extra_mods <<< "$SMOKE_EXTRA_MODS"
    for mod in "${extra_mods[@]}"; do
        echo "== extra mod: $mod =="
        cp "$mod" mods/
    done
fi
echo "eula=true" > eula.txt
printf 'online-mode=false\nlevel-name=world\n' > server.properties

FORGE_JAR="$(ls forge-1.7.10-*-universal.jar | head -1)"
echo "== booting $FORGE_JAR with $(basename "$IC2_JAR") =="
mkfifo console.in
java -Xmx2G -jar "$FORGE_JAR" nogui < console.in > server.log 2>&1 &
SERVER_PID=$!
exec 3>console.in

booted=0
for i in $(seq 1 90); do
    if grep -q "Done (" server.log 2>/dev/null; then booted=1; break; fi
    if ! kill -0 "$SERVER_PID" 2>/dev/null; then break; fi
    sleep 10
done

if [ "$booted" = 1 ]; then
    echo "== server booted, placing added-content blocks =="
    # One of each added machine block in a row above spawn: instantiates
    # their tile entities so their tick/energy-net code runs during the
    # soak. A wrong name only logs a command error, it cannot crash.
    x=2
    for block in creative_generator tank wooden_storage_box chunk_loader \
                 item_buffer_2 weighted_item_distributor weighted_fluid_distributor \
                 coke_kiln steam_repressurizer industrial_workbench batch_crafter \
                 trading_terminal uu_assembly_bench rci_rsh rci_lzh \
                 blockElectrolyzer fluid_pipe; do
        echo "setblock $x 90 2 IC2:$block" >&3
        x=$((x + 2))
    done
    echo "== soaking 60s =="
    sleep 60
    echo stop >&3
fi

# Give the server a minute to shut down, then force it.
for i in $(seq 1 12); do
    kill -0 "$SERVER_PID" 2>/dev/null || break
    sleep 5
done
kill -0 "$SERVER_PID" 2>/dev/null && kill -9 "$SERVER_PID" 2>/dev/null
wait "$SERVER_PID" 2>/dev/null
exec 3>&-

echo "== evaluating =="
fail=0
if [ -e mods/ic2/EJML-core-0.26.jar ]; then
    echo "FAIL: IC2 extracted a separate EJML jar"
    fail=1
fi
if [ "$booted" != 1 ]; then
    echo "FAIL: server never reached 'Done'"
    fail=1
fi
if ls crash-reports/*.txt >/dev/null 2>&1; then
    echo "FAIL: crash reports were generated:"
    cat crash-reports/*.txt | head -60
    fail=1
fi
for pattern in "has been registered twice" "Invalid shapeless recipy" \
               "Encountered an unexpected exception" "Failed to register" \
               "Unknown recipe class!" \
               "NoClassDefFoundError" "NoSuchMethodError" "NoSuchFieldError"; do
    if grep -q "$pattern" server.log; then
        echo "FAIL: log contains '$pattern':"
        grep -m3 -n "$pattern" server.log
        fail=1
    fi
done
if [ -n "${SMOKE_FORBID:-}" ]; then
    IFS=';' read -ra forbid_patterns <<< "$SMOKE_FORBID"
    for pattern in "${forbid_patterns[@]}"; do
        if grep -qF "$pattern" server.log; then
            echo "FAIL: log must not contain '$pattern':"
            grep -m3 -nF "$pattern" server.log
            fail=1
        fi
    done
fi
if [ -n "${SMOKE_REQUIRE:-}" ]; then
    IFS=';' read -ra require_patterns <<< "$SMOKE_REQUIRE"
    for pattern in "${require_patterns[@]}"; do
        if grep -qF "$pattern" server.log; then
            echo "OK: log contains '$pattern'"
        else
            echo "FAIL: log does not contain required '$pattern'"
            fail=1
        fi
    done
fi

if [ "$fail" = 1 ]; then
    echo "===== server.log (tail) ====="
    tail -120 server.log
    cp server.log "$OLDPWD/${SMOKE_FAIL_LOG:-smoke-server.log}" 2>/dev/null || true
    exit 1
fi
echo "SMOKE TEST OK: server booted, soaked and stopped cleanly"
