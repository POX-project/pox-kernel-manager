#!/system/bin/sh
# POX Manager WebUI — KernelSU / APatch / FolkPatch action key.
#
# The modules page has one hardware button; the most useful thing to put behind
# it is the thing users reach for every day: switch the gaming profile on and
# off without opening the panel.

MODDIR=${0%/*}
POXD="$MODDIR/bin/poxd"

state=$("$POXD" get 2>/dev/null | sed -n 's/^gaming_mode=//p')

if [ "$state" = "1" ] || [ "$state" = "2" ]; then
  "$POXD" set gaming_mode 0 >/dev/null 2>&1
  echo "POX: Gaming mode off — balanced profile restored."
else
  "$POXD" set gaming_mode 1 >/dev/null 2>&1
  echo "POX: Gaming mode on — EAS boost 50, touch boost engaged."
fi

exit 0
