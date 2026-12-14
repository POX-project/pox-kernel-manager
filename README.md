# Pox Kernel Manager 🇵🇸 #FreePalestine

[![License: GPL-3.0](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Device: begonia](https://img.shields.io/badge/Device-Redmi%20Note%208%20Pro-emerald)](https://github.com/POX-project/pox-begonia-kernel)
[![Material You](https://img.shields.io/badge/Design-Material%203%20Expressive-teal)](#)

The official native companion Android application for the **Pox Kernel** (`POX-project/pox-begonia-kernel`) running on the Xiaomi Redmi Note 8 Pro (`begonia`, MediaTek MT6785 / Helio G90T). Built with pure Jetpack Compose, Kotlin Coroutines, and Google Material 3 Expressive guidelines.

---

## Features

- **Resource Monitor** shows CPU utilization and cluster frequencies, GPU load and frequency, RAM use, ZRAM, and memory pressure where the running kernel exposes those readings. Dashboard polling stops when the Dashboard leaves the foreground.
- **Tuning profiles** apply scheduler, touch, display, and wake settings. The Manager reads back the selected performance mode and reports optional controls it could not apply. Boot restore and calibration are opt-in.
- **Overclock** raises the GPU ceiling to up to 850 MHz on kernels built with the `overclock` overlay, with or without root. Open **Tune** and use the overclock button in the header. It is experimental, asks for confirmation, and resets on reboot.
- **Appearance** ships Material 3 Expressive and Liquid Glass in the APK. Select a theme under **Settings → Appearance**, with independent controls for motion, light or dark mode, and the backdrop.
- **Diagnostics and updates** provide kernel logs, device reports, and downloads from the Pox Kernel release repository.

---

## 🚀 Building from Source

### Prerequisites
* JDK 25 (Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0)
* Android SDK (API 37.2 / Build Tools 37.0.0)

```bash
git clone https://github.com/POX-project/pox-kernel-manager.git
cd pox-kernel-manager
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The compiled APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## 🇵🇸 Solidarity
Stand for Justice. Free Palestine. 🕊️

## Credits

* Liquid Glass theme: the [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) library by Kyant0, and the tab bar, toggle and slider from its catalog app (Apache-2.0).
* Kode Mono font (SIL Open Font License).
* Licence texts ship in `app/src/main/assets/licenses/`.

