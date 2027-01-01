# BMS Float for Android · S168

[Download the main APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-0.8.3-S168.apk) · [Release notes and checksums](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3-s168) · [Build instructions](development/BUILD.md) · [中文](../README.zh-CN.md)

Android 8.0+ · 0.8.3 (113). Use GPS without a BMS, or connect a supported Bluetooth LE board for voltage, current, battery level and cell imbalance.

## Which APK?

- **New users and S118 main-app users:** choose the main APK. It keeps the previous package and signing certificate. Do not uninstall first. Lite has a classic interface and replaces the main APK rather than installing alongside it.
- **NavLab:** only choose a NavLab APK to keep using that independent installation. Its settings are separate. Test 3 and Test 4 also have their own application IDs.
- **DIY 0.26:** optional editor. Its signing key differs from the previous public DIY 0.19. It cannot update that installation directly. Keep your old installation until you have exported and checked your work.

## Start a ride

1. Park first. Disconnect the vendor app or other versions of BMS Float. Choose the correct board protocol, grant Bluetooth access and scan in Devices. Verify readings against the vendor app. JK, ANT, JBD and DALY A5 support varies by model and firmware.
2. Grant precise location for GPS and display-over-other-apps permission for floating readings. Ordinary overlays do not require Shizuku. Interactive map windows are experimental and depend on additional permission, Android version and the map app.
3. In Dashboard, browse Dials or Scenery. Selecting a card applies it to both orientations and leaves any cockpit override. Preview orientation changes the editor, not live rotation. The large preview uses sample data.
4. In Overlay, choose separate tiles for the Orbit editor. Customize up to four decorative orbs. Numbered photo slots are shared between groups on the device. To revert to circles, use **All circles** under tile shape.

[UI screenshots](../README.md) · [Verification and limits](testing/S168.md) · [Report an issue](https://github.com/kemi1412/CellFloat/issues)
