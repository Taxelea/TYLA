#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
kotlinc focus-core/src/main/kotlin/com/taxelea/core/ReminderTiming.kt focus-core/src/test/kotlin/com/taxelea/core/ReminderTimingTest.kt -include-runtime -d "$work/reminders.jar"
java -jar "$work/reminders.jar"
