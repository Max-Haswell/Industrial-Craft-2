#!/usr/bin/env bash
set -euo pipefail
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
for flavour in client server; do
    jars=(build/release/*-"$flavour".jar)
    if [ ${#jars[@]} -ne 1 ] || [ ! -f "${jars[0]}" ]; then
        echo "Expected exactly one $flavour jar" >&2; exit 1
    fi
    jar=$(realpath "${jars[0]}")
    javac -cp "$jar" -d "$out" scripts/BundledEjmlTest.java
    # Run in an empty directory with a deliberately minimal classpath.
    (cd "$out" && java -cp ".:$jar" BundledEjmlTest)
done
