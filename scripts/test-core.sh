#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
kotlinc focus-core/src/main/kotlin/com/taxelea/core/*.kt focus-core/src/test/kotlin/com/taxelea/core/FocusEngineTest.kt -include-runtime -d "$work/tests.jar"
java -jar "$work/tests.jar"
