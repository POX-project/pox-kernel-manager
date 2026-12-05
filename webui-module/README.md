# POX Kernel Manager — WebUI module

The full POX control panel as a data-only flashable module. Works on
**KernelSU**, **APatch** and **FolkPatch**: the root manager serves `webroot/`
and the module's shell backend through its own root bridge, so nothing touches
the system partition and there is no second app to install.

## Install

1. Download `pox-manager-webui-<version>.zip` from the latest release.
2. Root manager → Modules → Install from storage.
3. Reboot, then open the module's **WebUI** action.

On a device already running the manager app, the module and the app can coexist:
both read the same kernel nodes, and the module keeps its own persisted state in
`/data/adb/pox/pox.conf`.

## Updating

Updates do not need a reboot. The WebUI host reads `webroot/` from the module
directory on every page load, and the bridge runs `bin/poxd` fresh per request,
so new files take effect as soon as they are on disk.

- **From the panel** — Updater tab → *Check for updates* → *Download & install*.
  `poxd update-check` reads the release list, `poxd fetch` downloads the zip with
  curl/wget/busybox (or streams it down as base64 when the ROM has neither), and
  `poxd module-install` recognises its own package and applies it in place with
  `self-update` instead of staging it for the next boot. The panel reloads into
  the new build.
- **From the modules page** — `module.prop` carries an `updateJson` URL pointing
  at `releases/latest/download/module.json`, so the root manager shows an update
  badge and installs through its normal flow. Its installer stages the build,
  and `customize.sh` mirrors the staged files over the live copy during the
  install, so the panel is already new when the installer finishes. The staged
  copy remains with the manager and converges on the next boot.

`self-update` validates the package id, refuses a downgrade, snapshots the
previous build into `/data/adb/pox/backup/module-<timestamp>` (last three kept),
and rolls back wholesale if the copy fails. Boot hooks (`post-fs-data.sh`,
`service.sh`) are replaced too and run their new version on the next boot —
nothing has to reboot to get them.

## Layout

```
module.prop                         module identity + update channel
customize.sh                        install-time setup
post-fs-data.sh                     creates /data/adb/pox before the framework
service.sh                          replays the saved profile after boot
action.sh                           hardware action key → toggle gaming mode
uninstall.sh                        removes staged backups, keeps the profile
bin/poxd                            backend — every command, one shell script
webroot/index.html                  the panel
webroot/css/style.css               site tokens, four themes
webroot/js/bridge.js                root-exec adapter for ksu/apatch/poxd
webroot/js/api.js                   command wrappers
webroot/js/app.js                   router and views
webroot/js/demo.js                  fixture backend for browser preview
META-INF/com/google/android/       module installer shim
```

## Backend protocol

`poxd` prints one `key=value` record per line and nothing else. Repeated keys
(`node=`, `profile=`, `line=`, `report=`) are ordered records. The page parses
that directly — no JSON, no escaping step, and a malformed value can only lose
one line instead of breaking the frame.

```sh
sh bin/poxd status
sh bin/poxd get
sh bin/poxd set gaming_mode 1
sh bin/poxd preset battery
sh bin/poxd live
sh bin/poxd nodes
sh bin/poxd module-info
```

Every write goes to the first writable path in the key's candidate list, then to
`/data/adb/pox/pox.conf`, which `service.sh` replays once the framework is up.
That ordering matters: the kernel rewrites perfmgr nodes to their defaults on
warm boot, and writing battery nodes before `sys.boot_completed` is discarded.

## Themes

Indigo (site default), Light, Mint, Material Dark and Liquid Glass. All five are token sets in
`css/style.css`; the choice is stored in `localStorage`.

## Building

```sh
./build.sh          # dist/pox-manager-webui-<version>.zip
./build.sh --json   # adds dist/module.json for the update channel
```

The GitHub workflow `.github/workflows/webui-module.yml` builds the zip on every
push that touches this directory and publishes it to a `webui-v<version>`
release, which is what the modules page points at.

## Preview without a device

Open `webroot/index.html` in any browser. With no root bridge present the panel
renders `js/demo.js` fixtures (begonia: MT6785, POX 4.14.357) and shows a preview
banner. Every screen and control is exercisable that way.
