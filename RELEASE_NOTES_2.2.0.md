# POX Kernel Manager 2.2.0

## Material Dark

The app now ships a fifth theme alongside System, Indigo, Light and Mint.

Material Dark is deliberately *not* the site's indigo field with the lights turned
down. It is a neutral M3 dark palette — `#121316` background, `#1B1C21` surfaces,
`#E6E3EA` ink — for people who want the manager to sit quietly next to stock
Material apps. The POX accents survive at accessible contrast: mint `#4CE0A5` as
primary, muted sage as secondary, coral-tinted `#FFB4AB` for errors.

Selected from Settings → Theme → **Material Dark**, persisted in the same
`pox_theme_prefs` store as the other modes, so it survives process death and
reboot without a migration.

The WebUI module already shipped this theme; the panel and the app now expose the
same five options.

## Install

Debug APK: `app-debug.apk` (signed with the debug key — side-load, or rebuild a
release variant with your own keystore).

## Notes

- Version 2.2.0, versionCode 16.
- No behavioural change to tuning, charging, diagnostics or the updater.
- System mode still maps to Indigo in dark and Light in light, unchanged.
