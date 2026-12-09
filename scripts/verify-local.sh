#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
for t in core academic ssc-preset contributions mocks reminders; do
  bash "scripts/test-$t.sh"
done
python3 scripts/check-mobile-scaffold.py
python3 scripts/check-release.py
