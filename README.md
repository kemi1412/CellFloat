# BMS Float · 电池浮窗与骑行仪表 / Battery overlay & ride dashboard

**[下载主应用 · Download APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s118/BMS-Float-0.8.3-S118.apk)**　·　[版本说明 / Release notes](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3-s118)　·　Android 8.0+ · 0.8.3 · S118 (63)

导航时用浮窗查看电量、电压、电流和单体压差。切换到全屏仪表，可查看 GPS 速度、里程和行程曲线。只用 GPS 时，无需连接保护板。

See battery level, voltage, current and cell imbalance over your map. Switch to a full-screen dashboard for GPS speed, distance and trip history. GPS works without a battery connection.

## 功能预览 / Feature previews

以下为项目原画配合示例数据制作的示意图，并非实机截图。 / Illustrations using project artwork and sample data, not device screenshots.

| 全屏仪表 · Dashboard | 导航浮窗 · Overlay |
| :---: | :---: |
| ![Dashboard](docs/images/preview-1.jpg) | ![Overlay](docs/images/preview-2.jpg) |
| **行程曲线 · Trip history** | **骑行伙伴 · Companions** |
| ![Trip history](docs/images/preview-3.jpg) | ![Companions](docs/images/preview-4.jpg) |
| **分段记录 · Laps** | **主题搭配 · Themes** |
| ![Laps](docs/images/preview-5.jpg) | ![Themes](docs/images/preview-6.jpg) |

<details><summary>内置背景原图 / Original backgrounds</summary>

| 极光 · Aurora | 樱花 · Sakura | 城市 · Metro |
| --- | --- | --- |
| ![Aurora](res/drawable-nodpi/aurora.png) | ![Sakura](res/drawable-nodpi/sakura.png) | ![Metro](res/drawable-nodpi/metro.png) |
| ![Coast](res/drawable-nodpi/coast.png) | ![Dunes](res/drawable-nodpi/dunes.png) | ![Mist](res/drawable-nodpi/mist.png) |
| 海岸 · Coast | 沙丘 · Dunes | 薄雾 · Mist |

</details>

## 下载与安装 / Downloads

| S118 | 用途 / Use |
| --- | --- |
| [BMS Float APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s118/BMS-Float-0.8.3-S118.apk) | 日常使用，只需安装这个。 / The only app needed for riding. |
| [CellFloat DIY 0.19](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s118/CellFloat-DIY-0.19-S118.apk) | 可选的独立主题编辑器。 / Optional theme editor. |
| [轻量源码 / Source ZIP](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s118/BMS-Float-S118-Source-Lite.zip) | 可构建源码，不含完整鲸鱼资源库。 / Buildable source without the full whale library. |
| [原始项目 / Original archive](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s118/CellFloat-S118.tar.xz) | 含主题、视频及原始 Test 4 包。安装新版请点第一项。 / Includes themes, video and the original Test 4 build. Use the first link to install. |

主应用与旧 Test 3 / Test 4 独立安装，设置不共享。连接前请断开旧版与厂商应用。 / The main app installs alongside Test 3 and Test 4 with separate settings. Disconnect older builds and the vendor app before connecting.

## 首次使用 / First ride

1. 选择保护板协议，允许蓝牙扫描并连接。 / Select the board protocol, allow Bluetooth scanning and connect.
2. 开启浮窗权限；使用 GPS 时允许精准定位。 / Allow display over other apps and enable precise location for GPS.
3. 对照厂商应用核实读数。支持 JK、ANT、JBD 和 DALY A5 的部分型号。 / Verify readings with the vendor app. Compatibility varies by model and firmware across JK, ANT, JBD and DALY A5.

[中文上手](README.zh-CN.md) · [English guide](docs/English.md) · [主题 / Themes](themes/) · [构建 / Build](docs/development/BUILD.md) · [更新日志 / Changelog](CHANGELOG.md) · [文档 / Docs](docs/README.md) · [MIT](LICENSE)
