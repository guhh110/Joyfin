#!/usr/bin/env bash
set -euo pipefail
root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
variant=debug
offline=false
dry_run=false
for arg in "$@"; do
  case "$arg" in
    --release) variant=release ;;
    --offline) offline=true ;;
    --dry-run) dry_run=true ;;
    -h|--help) echo 'Usage: ./build.sh [--release] [--offline] [--dry-run]'; exit 0 ;;
    *) echo 'Unknown build option' >&2; exit 1 ;;
  esac
done
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
command -v java >/dev/null || { echo 'Set JAVA_HOME to a compatible JDK (CI uses JDK 21).' >&2; exit 1; }
command -v python3 >/dev/null || { echo 'Python 3 is required.' >&2; exit 1; }
task=assembleDebug
if [[ "$variant" == release ]]; then task=assembleRelease; fi
command_args=(bash "$root/gradlew" ":app:$task" --console=plain)
if "$offline"; then command_args+=(--offline); fi
echo "Building $variant universal APK (Android 8+, ARM32/ARM64/x86/x86_64)."
if "$dry_run"; then exit 0; fi
if [[ "$variant" == release ]]; then
  for name in JOYFIN_KEYSTORE_PATH JOYFIN_STORE_PASSWORD JOYFIN_KEY_ALIAS JOYFIN_KEY_PASSWORD; do
    [[ -n "${!name:-}" ]] || { echo "Missing signing environment variable: $name" >&2; exit 1; }
  done
  [[ -s "$JOYFIN_KEYSTORE_PATH" ]] || { echo 'Release keystore is missing or empty.' >&2; exit 1; }
fi
cd -- "$root"
mkdir -p dist
"${command_args[@]}" 2>&1 | tee dist/build.log
python3 .github/scripts/package-release.py "$variant"
