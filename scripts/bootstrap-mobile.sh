#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT/mobile"
command -v flutter >/dev/null || { echo 'Install Flutter and Android SDK first.' >&2; exit 1; }
if [[ -e android ]]; then echo 'mobile/android already exists; move it aside before regenerating.' >&2; exit 1; fi
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
flutter create --no-pub --platforms=android --org com.taxelea --project-name android "$TMP/host"
cp -a "$TMP/host/android" "$ROOT/mobile/android"
python3 "$ROOT/scripts/patch-mobile-host.py" "$ROOT"
flutter pub get
