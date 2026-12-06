#!/usr/bin/env bash
# UniDict compatibility smoke test (IC2-FORK-TASK-2 item P6): boots the
# same dedicated server as smoke_test_server.sh, but with the latest
# UniDict release jar in mods/ next to this fork, and asserts UniDict
# recognizes the legacy recipe API:
#
#   * log contains     "IC2 recipe API flavour: legacy"
#   * log must NOT contain "IC2 uses the 1.12.2 package layout"
#   * log must NOT contain "This IC2 build uses the 1.12.2 recipe API"
#   * server reached "Done" (checked by smoke_test_server.sh itself)
#
# The fork's CLIENT flavour jar is used (not the server flavour): the
# server flavour additionally requires the EventHelper/Bukkit environment
# and cannot boot on a plain Forge server. The ic2/api/** classes UniDict
# probes are byte-identical between the flavours (same overlay + same
# compiled sources, verified by check_api_contract.py on every jar).
#
# Usage: scripts/smoke_test_unidict.sh <ic2-client-jar>
# Optional: a local UniDict jar may be passed as $2 to skip the download.
set -euo pipefail

IC2_JAR="${1:?usage: smoke_test_unidict.sh <ic2-client-jar> [unidict-jar]}"
WORK="$(mktemp -d)"
UNIDICT_JAR="${2:-}"

if [ -z "$UNIDICT_JAR" ]; then
    echo "== downloading latest UniDict release =="
    # Pick the (single) mod jar of the latest release; ignore any
    # sources/dev attachments if they ever appear.
    asset="$(gh release view --repo Max-Haswell/UniDict \
        --json assets --jq '[.assets[].name
            | select(test("(?i)unidict") and test("\\.jar$"))
            | select(test("(?i)sources|javadoc|dev") | not)][0]')"
    if [ -z "$asset" ] || [ "$asset" = "null" ]; then
        echo "FAIL: no UniDict jar asset found in the latest release" >&2
        exit 1
    fi
    echo "UniDict asset: $asset"
    gh release download --repo Max-Haswell/UniDict --pattern "$asset" --dir "$WORK"
    UNIDICT_JAR="$WORK/$asset"
fi

export SMOKE_EXTRA_MODS="$(realpath "$UNIDICT_JAR")"
export SMOKE_REQUIRE="IC2 recipe API flavour: legacy"
export SMOKE_FORBID="IC2 uses the 1.12.2 package layout;This IC2 build uses the 1.12.2 recipe API"
export SMOKE_FAIL_LOG="unidict-server.log"

bash scripts/smoke_test_server.sh "$IC2_JAR"
echo "UNIDICT SMOKE TEST OK: UniDict accepted the legacy recipe API"
