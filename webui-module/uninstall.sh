#!/system/bin/sh
# POX Manager WebUI — uninstall.
#
# Kernel nodes are RAM state; nothing outside /data is touched by this module.
# The state directory is kept so a reinstall restores the user's profile, and
# removed only when the user deletes the whole module tree.

MODDIR=${0%/*}

# Nothing was ever written to a system partition, so there is nothing to undo.
# Drop the staged backups, which are the only large artifacts left behind.
rm -rf /data/adb/pox/backup 2>/dev/null

exit 0
