#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
javac -d "$work" backend/src/main/java/com/taxelea/focus/academic/AcademicRules.java backend/src/test/java/com/taxelea/focus/academic/AcademicRulesChecks.java
java -cp "$work" com.taxelea.focus.academic.AcademicRulesChecks
