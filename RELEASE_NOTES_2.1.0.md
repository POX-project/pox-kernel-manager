# POX Kernel Manager — 2.1.0 (Debug)

## Build metadata

| Field | Value |
| --- | --- |
| App version | 2.1.0 (versionCode 15) |
| Build type | Debug (`applicationIdSuffix .debug`) |
| Min SDK / Target SDK | 26 / 35 |
| ABIs | `arm64-v8a` (device), `x86_64` (emulator) |
| Device target | Xiaomi Redmi Note 8 Pro (`begonia` / `begonniain`) |
| SoC | MediaTek MT6785 / Helio G90T |
| Kernel | `POX-project/pox-begonia-kernel` |
| Signing | Android debug keystore |

## Overview

This build ports the public POX identity from `poxproject.netlify.app` into the
native Compose app: the same four-colour palette, Kode Mono typeface, flat
surfaces, hairline rules, tracked uppercase labels and pill-shaped chips. All
existing kernel, telemetry, updater, diagnostics and root flows are untouched.

## Changelog

### New features
- Three POX theme palettes: **Indigo** (navy field / mint accent), **Light**
  (paper field / coral accent) and **Mint** (mint field / navy accent).
- POX brand lockup in the top app bar (logo + wordmark + section label).
- Oversized `POX` hero wordmark on the dashboard with a blinking cursor rule.
- All-new typography: Kode Mono bundled at 400/500/600/700 weights.

### Improvements
- Dashboard stat cards restyled to the site's label → oversized value →
  2dp rule hierarchy.
- Status badges are now tracked uppercase pills; active states use the accent.
- Section headers use the site's hairline rule + accent tick pattern.
- Bottom navigation uses a flat field, hairline divider and mint pill
  indicator.
- Kernel flasher console moved onto the POX navy/coral/mint palette.
- Flat surfaces are the default; wallpaper mode remains opt-in.

### Fixes
- Splash window background no longer flashes white before Compose draws.
- System bar icon contrast now follows the active palette.

## Maintainers

- POX-project maintainers — UI port to the poxproject.netlify.app design system.

## Verification

- Artifact: `app-debug.apk` (19 MB)
- SHA-256: `2b6f1454316faa72b6e994b3dd9aaeee67b21d3f43031eab1a37391566a22c65`
- MD5: `53b2d847d630c8e42102fa97b4ee374e`
- Mirror: https://gofile.io/d/E4Tdx4Vj
