#!/system/bin/sh
# POX Manager WebUI — post-fs-data.
#
# /data is mounted by this point and before the framework starts, which is the
# only window where the state directory can be created with the right owner and
# mode without a race against the WebUI host.

MODDIR=${0%/*}

mkdir -p /data/adb/pox /data/adb/pox/profiles /data/adb/pox/backup 2>/dev/null
chmod 0700 /data/adb/pox 2>/dev/null
chmod 0700 /data/adb/pox/profiles 2>/dev/null
chmod 0700 /data/adb/pox/backup 2>/dev/null

[ -f /data/adb/pox/pox.conf ] || : > /data/adb/pox/pox.conf
chmod 0600 /data/adb/pox/pox.conf 2>/dev/null

# The WebUI backend is executed through the root bridge; keep it owner-only.
chmod 0755 "$MODDIR/bin/poxd" 2>/dev/null

exit 0
