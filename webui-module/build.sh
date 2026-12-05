#!/usr/bin/env bash
# POX Manager WebUI — package the flashable module.
#
#   ./build.sh            → dist/pox-manager-webui-<version>.zip
#   ./build.sh --json     → also emit dist/module.json for the update channel
#
# The zip root must contain module.prop; anything the installer does not need
# (this script, dist/, VCS metadata) is excluded.

set -euo pipefail

cd "$(dirname "$0")"

VERSION=$(sed -n 's/^version=//p' module.prop | head -n1)
CODE=$(sed -n 's/^versionCode=//p' module.prop | head -n1)
ZIP="dist/pox-manager-webui-${VERSION}.zip"

command -v zip >/dev/null 2>&1 || { echo "zip is required" >&2; exit 1; }

mkdir -p dist
rm -f "$ZIP"

zip -r -9 "$ZIP" . \
  -x 'dist/*' \
  -x 'build.sh' \
  -x '*.DS_Store' \
  -x '.git*' \
  -x '*.md' >/dev/null

# Every archive is checked for the files an installer opens first; a zip that
# fails here would fail on the device too. The listing is captured once because
# `grep -q` closing the pipe early trips pipefail.
LISTING=$(unzip -Z1 "$ZIP")
for required in module.prop META-INF/com/google/android/update-binary webroot/index.html bin/poxd; do
  printf '%s\n' "$LISTING" | grep -qx "$required" || { echo "$required missing from zip" >&2; exit 1; }
done

echo "built $ZIP ($(wc -c < "$ZIP" | tr -d ' ') bytes)"

if [ "${1:-}" = "--json" ]; then
  BASE="${RELEASE_BASE:-https://github.com/POX-project/pox-kernel-manager/releases/latest/download}"
  cat > dist/module.json <<EOF
{
  "version": "$VERSION",
  "versionCode": $CODE,
  "zipUrl": "$BASE/$(basename "$ZIP")",
  "changelog": "$BASE/CHANGELOG.md"
}
EOF
  echo "wrote dist/module.json"
fi
