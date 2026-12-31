# BMS Float

**English** | [简体中文](README.zh-CN.md)

> Android BMS monitor for live battery and ride data, with floating overlays, a full-screen dashboard and a map overlay. Formerly **CellFloat / 电池浮窗**.

[![Latest release](https://img.shields.io/github/v/release/kemi1412/CellFloat?include_prereleases)](https://github.com/kemi1412/CellFloat/releases)
[![Platform](https://img.shields.io/badge/platform-Android-3ddc84)](https://github.com/kemi1412/CellFloat/releases)

## Current source

The `main` branch contains the **S118** source snapshot:

- Version name `0.8.3`, version code `63`
- Application name **BMS Float**
- Android 8.0 or later
- Main package `cn.cellfloat.monitor`
- Side-by-side builds use an independent preview package, so they can coexist with the main app

GitHub Releases keep historical APKs and source archives. A release may contain an earlier build than `main`; check the release notes before installing.

## Features

- BLE battery monitoring for JK, ANT, JBD and DALY A5 boards, depending on board model and firmware
- GPS speed, trip distance, riding time, range estimates and energy statistics
- Configurable floating cards, full-screen dashboard, map overlay and lock-screen display
- Local music, synchronized lyrics, weather, themes and edge panels
- Virtual companion and optional whale animation packs
- JBD read-only password flow with optional encrypted per-device password memory

## Download and build

Published APKs are listed on [GitHub Releases](https://github.com/kemi1412/CellFloat/releases). Unless a release says otherwise, builds use a local/test signing key. The original signing key is not included in this repository. Keep the same signing key and package name if you want to upgrade an existing installation without clearing its data.

The project uses a lightweight Android build script. Requirements: JDK 17, Python 3, Android SDK 34, Android Build Tools (`aapt`, `aapt2`, `zipalign`, `apksigner`), and a tools directory containing `android34.jar` and `r8.jar`.

```bash
# Offline tests
bash tests/run.sh

# Main build
bash build.sh

# Side-by-side build (independent preview package)
SIDE_BY_SIDE=1 PREVIEW_SLOT=4 bash build.sh
```

The build script prints the output directory. By default it looks for build tools in `../.speedtools` and stores signing material in `../.cellfloat-signing`; override them with `TOOLS`, `ANDROID_JAR` and `KEYDIR`. Keep signing keys private and out of Git.

## Documentation

| Topic | Document |
| --- | --- |
| Current Chinese guide (S118) | [BMS Float 0.8.3 · S118](docs/user-guide/BMS-Float-v0.8.3-S118.zh-CN.md) |
| Earlier v0.8.3 guide (S61) | [BMS Float 0.8.3 · S61](docs/user-guide/BMS-Float-v0.8.3-S61.md) |
| v0.8.2 guide | [BMS Float 0.8.2](docs/user-guide/BMS-Float-v0.8.2.md) |
| Themes and DIY | [Themes](docs/user-guide/THEMES.zh-CN.md) |
| JBD authentication | [JBD authentication notes](docs/technical/JBD-AUTH.md) |
| Full changelog | [CHANGELOG.md](CHANGELOG.md) |
| Release documents | [Release archive](docs/releases/README.md) |
| Development record | [PROGRESS.md](docs/development/PROGRESS.md) |
| Test output | [TESTS.txt](docs/testing/TESTS.txt) |
| All documentation | [Documentation index](docs/README.md) |

## Compatibility

Android 8.0 or later. Board support includes JK, ANT, JBD and DALY A5 variants; available fields vary by model, firmware, GPS conditions and phone system. The JBD password flow has synthetic offline coverage and still needs verification with the target board and firmware. Readings are reference information; confirm battery status with the BMS itself.

## License

[MIT](LICENSE)
