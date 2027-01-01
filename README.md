# BMS Float · 电池浮窗与骑行仪表

**[下载 Android 主应用 · Download APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-0.8.3-S168.apk)**　·　[全部版本与校验值 / Releases](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3-s168)　·　[中文上手](README.zh-CN.md)　·　[English](docs/English.md)

Android 8.0+ · 0.8.3 **S168** (113) · [MIT](LICENSE)

导航时用浮窗查看电量、电压、电流和单体压差，或把手机变成全屏骑行仪表。只看速度和里程时，可以直接用 GPS，无需连接保护板。

Keep battery readings over your map or use your phone as a full-screen ride dashboard. GPS speed and trip distance work without a battery connection. BLE compatibility varies by board and firmware (JK, ANT, JBD, DALY A5).

| 首页 · Home | 星轨浮窗 · Overlay | 仪表 · Dashboard |
| :---: | :---: | :---: |
| ![Home with demo readings](docs/images/s168/home.png) | ![Orbit overlay preview](docs/images/s168/overlay.png) | ![Dashboard gallery](docs/images/s168/dashboard.png) |

*Android 模拟渲染，使用示例数据。 / Rendered in Android UI tests with sample data, not a live ride.*

## S168 更新 / What's new

- **仪表**：8 款表盘、7 款风景统一预览。切换分类只浏览，点选卡片才应用。 / Browse 8 dials and 7 scenes without changing the current theme until you select a card.
- **浮窗**：8 种布局，14 款主题，16 个形状选项。默认圆形，最多 4 颗半透明装饰球。 / Round tiles by default, 8 layouts, 14 themes, 16 shape options and up to 4 decorative orbs.
- **骑行**：调整行程恢复和地图窗口手势。可选的导航实验功能需 Shizuku；普通浮窗无需它。 / Updated trip recovery and map gestures. Only experimental interactive navigation needs Shizuku.

<details><summary>查看更多预览 · More previews</summary>

| 表盘 · Dials | 风景 · Scenery |
| :---: | :---: |
| ![Dials](docs/images/s168/dials.png) | ![Scenes](docs/images/s168/scenes.png) |
| **浮窗主题 · Tile themes** | **形状 · Shapes** |
| ![Themes](docs/images/s168/themes.png) | ![Shapes](docs/images/s168/shapes.png) |

</details>

## 安装与升级 / Installation

**日常使用只需主应用。** S118 正式版用户选择第一项，保留现有安装。主应用和 Lite 使用同一包名与签名，二选一。 / **Install just the main APK.** S118 users: choose the first link. Lite shares the same package and signing certificate.

| 下载 / Download | 用途 / Use |
| --- | --- |
| **[BMS Float · S168](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-0.8.3-S168.apk)** | 推荐，Compose 界面。 / Recommended, Compose UI. |
| [Lite](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-0.8.3-S168-Lite.apk) | 正式包的经典界面替代版。 / Alternative classic interface. |
| [NavLab](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-S168-NavLab.apk) · [NavLab Lite](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-S168-NavLab-Lite.apk) | 仅原并装版用户，数据与正式包分开。 / Separate app data; for existing NavLab users. |
| [CellFloat DIY 0.26](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/CellFloat-DIY-0.26-S168.apk) | 可选编辑器，签名不同，无法覆盖旧 DIY 0.19。先导出作品。 / Optional editor, different key from DIY 0.19. Export projects first. |
| [轻量源码 / Source](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/BMS-Float-S168-Source-Lite.zip) · [SHA-256](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3-s168/SHA256SUMS.txt) | 可构建源码，不含可选完整动画库。 / Buildable without the optional full animation archive. |

## 首次使用 / First ride

1. 停车后打开「设备」，选择协议，允许蓝牙扫描。先断开厂商应用或其他版本。 / Park first. Disconnect other apps, choose the board protocol and allow Bluetooth scanning.
2. 浮窗需允许显示在其他应用上层。GPS 需精准定位。 / Grant overlay permission for floating tiles and precise location for GPS.
3. 对照厂商应用核实读数。具体型号、固件及系统后台策略会影响兼容性。 / Verify readings against the vendor app. Device and firmware support varies.

[更新日志 / Changelog](CHANGELOG.md) · [构建 / Build](docs/development/BUILD.md) · [主题 / Themes](themes/) · [全部文档 / Docs](docs/README.md) · [反馈 / Issues](https://github.com/kemi1412/CellFloat/issues)
