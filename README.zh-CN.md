**中文** | [English](README.md)

# BMS Float

**English** | [简体中文](#简体中文)

> Real-time battery protection board (BMS) monitor for Android: voltage, current, state of charge and max cell delta as a floating overlay above other apps, refreshing in the background. Formerly **CellFloat / 电池浮窗**.

[![Latest release](https://img.shields.io/github/v/release/kemi1412/CellFloat?include_prereleases)](../../releases)
[![Platform](https://img.shields.io/badge/platform-Android-3ddc84)](../../releases)

## English

### Why this app
Reading voltage, current, SOC or cell delta usually means keeping a WeChat mini-program in the foreground. BMS Float talks to the board over Bluetooth and keeps the numbers on screen in a floating window, so you can use other apps while the data keeps refreshing.

### Features (v0.4.0)
- Floating overlay with per-parameter visibility; stays on top of other apps and refreshes in the background.
- Dashboard UI: Dashboard / Devices / Overlay / Me, dark and light theme, Chinese / English / follow-system language.
- Unified permission center: GPS permission and location switch, Bluetooth / nearby devices, media access, overlay, notification and battery-optimization status; tap an item to grant or open system settings.
- Overlay group scaling 50%–160% with live preview; custom names, units and emoji; hide name or unit independently; mis-touch lock; separate portrait and landscape layouts; layout import and export.
- Lock-screen dashboard and lock-screen notification.
- Boards: JK / 极空 (full), ANT / 蚂蚁 old and new (full), JBD / 嘉佰达 (experimental), DALY A5 (experimental); Bluetooth system-password pairing; reconnect improvements.
- Ride data: energy consumption, average consumption, voltage / current / temperature history curves, smarter remaining-range estimate, stale-data guard.
- Alerts: low-battery voice reminder, cell-delta warning, high-temperature warning, custom thresholds.
- Demo mode, GitHub update check, onboarding tutorial, disclaimer, third-party notices, feedback entry.
- Fixes for parameters not refreshing.

### Download
Every release ships **source code** and **APK** together.

| Version | Date | Source | APK | Notes |
| --- | --- | --- | --- | --- |
| v0.4.0 Beta | 2026-12-17 | [source](../../releases/tag/v0.4.0) | [APK](../../releases/tag/v0.4.0) | Dashboard UI, permission center, overlay scaling, JBD / DALY A5 experimental |
| v0.3.0 | - | [source](../../releases/tag/v0.3.0) | [APK](../../releases/tag/v0.3.0) | Floating overlay, JK / ANT support |
| v0.2.0 | - | [source](../../releases/tag/v0.2.0) | [APK](../../releases/tag/v0.2.0) | First public build |

### Permissions
Bluetooth / nearby devices, location (Android requires it for BLE scanning), overlay, notification, battery-optimization exemption, media access.

### Build
```
git clone https://github.com/kemi1412/CellFloat.git
cd CellFloat
./gradlew assembleRelease
```

### Disclaimer
Beta build. New board protocols, lock-screen display and some features still need on-device verification. Compatibility differs across phone models, board models and firmware. Data and alerts are for reference only; always trust the board itself.

---

## 简体中文

### 这是什么
查电压、电流、电量百分比或最大压差，过去往往要一直挂着微信小程序。BMS Float 通过蓝牙读取保护板数据，把数值放在悬浮窗里显示在其他应用上方，后台持续刷新，不影响你正常用手机。

### 功能（v0.4.0）
- 悬浮窗按项显示，只保留你关心的参数；悬浮于其他应用之上并后台刷新。
- 仪表盘式界面：仪表、设备、浮窗、我的四大页面，深色 / 浅色模式，中文 / 英文 / 跟随系统语言。
- 统一权限中心：检测 GPS 定位权限与定位开关、蓝牙与附近设备、媒体访问、悬浮窗、通知及电池优化状态，点击即可授权或跳转系统设置。
- 整组悬浮窗缩放 50%～160%，调节时实时预览；自定义参数名称、单位、Emoji；名称与单位可独立隐藏；防误触锁定；横竖屏独立布局；布局导入导出。
- 锁屏仪表与锁屏通知。
- 保护板支持：极空 JK、蚂蚁新旧版本，嘉佰达 JBD（实验性）、DALY A5（实验性）；蓝牙系统密码配对入口；断线重连优化。
- 骑行数据：耗电量、平均能耗、电压 / 电流 / 温度历史曲线、智能续航估算、数据失效提醒。
- 智能提醒：低电量语音提醒、电芯压差过大、高温预警，阈值可自定义。
- 演示模式、GitHub 最新版本检查、新手教程、使用须知与免责声明、第三方品牌声明、意见反馈入口。
- 修复部分参数未正常刷新显示的问题。

### 下载
每个版本都同时提供**源码**与 **APK**。

| 版本 | 日期 | 源码 | APK | 说明 |
| --- | --- | --- | --- | --- |
| v0.4.0 Beta | 2026-12-17 | [源码](../../releases/tag/v0.4.0) | [APK](../../releases/tag/v0.4.0) | 仪表盘界面、权限中心、浮窗缩放、JBD / DALY A5 实验性支持 |
| v0.3.0 | - | [源码](../../releases/tag/v0.3.0) | [APK](../../releases/tag/v0.3.0) | 悬浮窗、极空 / 蚂蚁支持 |
| v0.2.0 | - | [源码](../../releases/tag/v0.2.0) | [APK](../../releases/tag/v0.2.0) | 首个公开版本 |

### 权限说明
蓝牙 / 附近设备、定位（安卓扫描蓝牙所必需）、悬浮窗、通知、电池优化白名单、媒体访问。

### 编译
```
git clone https://github.com/kemi1412/CellFloat.git
cd CellFloat
./gradlew assembleRelease
```

### 免责声明
当前为测试版本。新增保护板协议、锁屏显示及部分功能仍需实机验证，不同手机系统、保护板型号与固件版本可能存在兼容性差异。软件提供的数据与提醒仅供参考，请以保护板实际状态为准。

作者：kemi1412
