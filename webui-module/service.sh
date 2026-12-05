#!/system/bin/sh
# POX Manager WebUI — late_start service.
#
# The kernel rewrites every perfmgr node to its built-in default on warm boot,
# so the user's persisted profile has to be replayed once the framework is up.
# Waiting for boot_completed matters: writing battery_bypass or charge_limit
# earlier is silently discarded when the fuel gauge driver re-initialises.

MODDIR=${0%/*}
POXD="$MODDIR/bin/poxd"

# Do not race the boot: the perfmgr driver publishes its nodes during init.
for _ in $(seq 1 60); do
  if [ "$(getprop sys.boot_completed 2>/dev/null)" = "1" ]; then break; fi
  sleep 2
done

[ -x "$POXD" ] || exit 0

# Give the battery service a moment past boot_completed; writing the charge cap
# in the same tick as the framework start is the one case seen to be dropped.
sleep 8

"$POXD" boot >/dev/null 2>&1

exit 0
