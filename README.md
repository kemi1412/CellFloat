# BMS Float

**English** | [简体中文](#简体中文)

> Android BMS monitor for live battery and ride data, with configurable floating overlays and a full-screen dashboard. Formerly **CellFloat / 电池浮窗**.

[![Latest release](https://img.shields.io/github/v/release/kemi1412/CellFloat?include_prereleases)](https://github.com/kemi1412/CellFloat/releases)
[![Platform](https://img.shields.io/badge/platform-Android-3ddc84)](https://github.com/kemi1412/CellFloat/releases)

## English

### v0.8.2 Test 2

This release adds eight floating-card arrangements, per-card shape and background options, independent opacity and frosted-glass effects. The dashboard follows device rotation and shares its theme between portrait and landscape. You can move and resize the avatar, customize dashboard information panels, and choose among three GPS speedometer styles.

See the [v0.8.2 release notes](RELEASE_NOTES_v0.8.2.md) and [full S60 development record](PROGRESS.md).

### Downloads

| Version | Source | Android package | Notes |
| --- | --- | --- | --- |
| [v0.8.2 Test 2](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.2) | [Source ZIP](https://github.com/kemi1412/CellFloat/releases/download/v0.8.2/BMS-Float-v0.8.2-source.zip) | [Test APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.2/BMS-Float-v0.8.2-test2.apk) | Test build; package `cn.cellfloat.monitor.preview2` |
| [v0.4.0 Beta](https://github.com/kemi1412/CellFloat/releases/tag/v0.4.0) | Release assets | Release assets | Dashboard and permission-center upgrade |
| [v0.3.0](https://github.com/kemi1412/CellFloat/releases/tag/v0.3.0) | Release assets | Release assets | Ride metrics and grouped overlays |
| [v0.2.0](https://github.com/kemi1412/CellFloat/releases/tag/v0.2.0) | Release assets | Release assets | Six independent floating bubbles |
| [v0.1.0](https://github.com/kemi1412/CellFloat/releases/tag/v0.1.0) | Release assets | Release assets | First public build |

The APK is a side-by-side test package signed with a test certificate. It installs separately from the formal app. The original signing key is not included; creating an in-place upgrade requires the original key.

### Build and checks

The app uses a lightweight Android build script rather than the Gradle commands in older repository history. Read the [v0.8.2 source guide](docs/user-guide/BMS-Float-v0.8.2.md) for prerequisites and build instructions. The release includes the complete source snapshot and SHA-256 checksums.

### Compatibility

Android 8.0 or later. Bluetooth LE board support includes JK, ANT, JBD and DALY A5 variants; behavior can vary by board model, firmware and phone manufacturer. This S60 build has not been checked in an Android emulator or on a physical phone, and has not been connected to real GPS or BMS hardware. Treat readings as reference information and confirm battery status with the BMS itself.

## 简体中文

### v0.8.2 Test 2

本版提供八种悬浮卡片布局，支持单窗形状、背景颜色或图片、独立透明度和毛玻璃效果。仪表会跟随手机横竖屏旋转，并在两个方向同步主题。虚拟形象可拖动和缩放；仪表信息栏支持底色、透明度与模糊调节，GPS 速度可选经典指针、分段竞速或横向游标样式。

查看[0.8.2 更新说明](RELEASE_NOTES_v0.8.2.md)和完整的 [S60 开发记录](PROGRESS.md)。

### 下载

| 版本 | 源码 | Android 安装包 | 说明 |
| --- | --- | --- | --- |
| [v0.8.2 Test 2](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.2) | [完整源码 ZIP](https://github.com/kemi1412/CellFloat/releases/download/v0.8.2/BMS-Float-v0.8.2-source.zip) | [测试 APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.2/BMS-Float-v0.8.2-test2.apk) | 独立测试包名 `cn.cellfloat.monitor.preview2` |
| [v0.4.0 Beta](https://github.com/kemi1412/CellFloat/releases/tag/v0.4.0) | Release 附件 | Release 附件 | 仪表盘与权限中心升级 |
| [v0.3.0](https://github.com/kemi1412/CellFloat/releases/tag/v0.3.0) | Release 附件 | Release 附件 | 骑行数据与分组悬浮窗 |
| [v0.2.0](https://github.com/kemi1412/CellFloat/releases/tag/v0.2.0) | Release 附件 | Release 附件 | 六项独立悬浮球 |
| [v0.1.0](https://github.com/kemi1412/CellFloat/releases/tag/v0.1.0) | Release 附件 | Release 附件 | 首个公开版本 |

本 APK 是使用测试证书签名的并行安装版，与正式版分开安装。源码不含原签名密钥；保留正式版数据覆盖升级需要原密钥。

### 编译与核验

新版使用轻量 Android 构建脚本，不再适用旧仓库历史中的 Gradle 命令。环境要求与打包说明见 [v0.8.2 源码指南](docs/user-guide/BMS-Float-v0.8.2.md)。Release 同时提供完整源码快照与 SHA-256 校验值。

### 兼容性

Android 8.0 及以上。蓝牙低功耗保护板支持 JK、蚂蚁、嘉佰达和 DALY A5 等协议，实际兼容性可能受板型、固件和手机厂商系统影响。S60 测试包尚未在 Android 模拟器或实体手机核验，也未连接真实 GPS 或保护板。读数仅供参考，请以保护板实际状态为准。

作者：kemi1412
