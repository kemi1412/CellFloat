![BMS Float](images/bms-float.svg)

# BMS Float for Android

[简体中文](../README.md) · [Releases](https://github.com/kemi1412/CellFloat/releases) · [MIT](../LICENSE)

Keep battery readings visible over a navigation app or switch to a full-screen dashboard. BMS Float uses Bluetooth LE for battery data and GPS for speed and trip distance. It runs on Android 8.0 or later.

## Choose a build

- **[Download the 0.8.3 Test 3 APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3/BMS-Float-v0.8.3-test3.apk)** (S61, version code 11). This preview installs separately as `cn.cellfloat.monitor.preview3`. See the [release notes and checksums](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3).
- **[Build from main](development/BUILD.md)** (S118, version code 63). This newer source also reports 0.8.3 but drops the Test suffix. It adds a map dashboard, theme tools and optional encrypted storage of JBD read-only passwords. There is no S118 APK on the releases page.

## First ride

Disconnect the vendor app, select the correct board protocol and scan for your device. Grant overlay permission for floating cards and precise location for GPS. You can use GPS without a battery connection.

Support varies by model and firmware for JK, ANT, JBD and DALY A5 boards. Check readings against the vendor app. JBD authentication has offline test coverage but still needs verification on target hardware.

## Build locally

Use Bash, JDK 17, Python 3 and Android SDK 34. Put `aapt`, `aapt2`, `zipalign` and `apksigner` on your PATH. Place the platform JAR and R8 in `../.speedtools` as `android34.jar` and `r8.jar`.

```bash
bash tests/run.sh
bash build.sh
```

The script prints the output directory. Keep the signing material in `../.cellfloat-signing` private. In-place upgrades require the same package name and signing key.
