#!/system/bin/sh
# POX Manager WebUI — install-time setup.
#
# Runs inside the installer shell (KernelSU / APatch / FolkPatch / Magisk).
# Nothing here touches the system partition; the module is data-only.

SKIPUNZIP=0

ui_print " "
ui_print "  POX Kernel Manager WebUI"
ui_print "  ------------------------"

MODPATH="${MODPATH:-/data/adb/modules/pox_manager_webui}"

# The WebUI host reads webroot/ from the module directory and pays for every
# extra byte on first paint, so drop the build sources if they were bundled.
rm -rf "$MODPATH/webroot/.git" 2>/dev/null
rm -f "$MODPATH/build.sh" 2>/dev/null

# Backend must be executable: it is invoked as `sh p oxd` by the bridge, but the
# action key calls it directly.
chmod 0755 "$MODPATH/bin/poxd" 2>/dev/null
chmod 0755 "$MODPATH/service.sh" "$MODPATH/post-fs-data.sh" "$MODPATH/action.sh" 2>/dev/null
chmod 0755 "$MODPATH/uninstall.sh" 2>/dev/null
chmod -R 0755 "$MODPATH/webroot" 2>/dev/null

# Persistent state lives outside the module so a reinstall keeps the profile.
mkdir -p /data/adb/pox
chmod 0700 /data/adb/pox

if [ ! -f /data/adb/pox/pox.conf ]; then
  cat > /data/adb/pox/pox.conf <<'EOF'
# POX Manager persisted kernel state. Written by `poxd set`.
EOF
  chmod 0600 /data/adb/pox/pox.conf
  ui_print "-  Created /data/adb/pox/pox.conf"
fi

# Root provider detection only decides what the UI labels itself as.
if [ -e /dev/kp ] || [ -d /data/adb/ap ]; then
  ui_print "-  Root provider: APatch / KernelPatch lineage"
elif [ -d /data/adb/ksu ]; then
  ui_print "-  Root provider: KernelSU"
elif [ -d /data/adb/magisk ]; then
  ui_print "-  Root provider: Magisk (WebUI needs KernelSU/APatch/FolkPatch host)"
fi

# Root managers install a new build into a staging directory and apply it on the
# next boot. This module is data-only — the WebUI host reads webroot/ from the
# live directory and the bridge runs bin/poxd fresh per request — so mirroring
# the staged files onto the live copy takes effect immediately. The staged copy
# stays where the manager put it, so its own bookkeeping still converges on the
# next boot; nothing here depends on that happening.
LIVE="/data/adb/modules/pox_manager_webui"
if [ -d "$LIVE" ] && [ "$(cd "$MODPATH" 2>/dev/null && pwd)" != "$LIVE" ]; then
  if cp -af "$MODPATH"/. "$LIVE"/ 2>/dev/null || cp -rf "$MODPATH"/. "$LIVE"/ 2>/dev/null; then
    chmod 0755 "$LIVE/bin/poxd" 2>/dev/null
    chmod 0755 "$LIVE/service.sh" "$LIVE/post-fs-data.sh" "$LIVE/action.sh" "$LIVE/uninstall.sh" 2>/dev/null
    chmod -R 0755 "$LIVE/webroot" 2>/dev/null
    ui_print "-  Applied to the live module: no reboot needed"
    ui_print "-  New boot hooks run on the next boot"
  else
    ui_print "!  Could not apply in place; the next boot finishes the update"
  fi
fi

ui_print "-  Open the module's WebUI from your root manager"
ui_print " "
