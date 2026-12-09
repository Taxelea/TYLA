#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac -d "$work" backend/src/main/java/com/taxelea/focus/contribution/ContributionEngine.java backend/src/test/java/com/taxelea/focus/contribution/ContributionChecks.java
java -cp "$work" com.taxelea.focus.contribution.ContributionChecks
