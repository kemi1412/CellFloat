# BMS Float v0.4.0 Beta

Formerly **CellFloat / 电池浮窗** · Released 2026-12-17 · Author: kemi1412

This is a large feature and UI upgrade. The app is now officially renamed **BMS Float**, focused on a faster, clearer and more personal real-time BMS monitoring experience.

## What's new

### UI overhaul
- New dashboard-style interface.
- Four main pages: Dashboard / Devices / Overlay / Me.
- Dark mode and light mode.
- Chinese, English and follow-system language.
- Refined layout, button styles and interaction flow.
- New onboarding tutorial to lower the first-use barrier.

### Permission management
- New unified permission center.
- Detects GPS permission and the location switch state.
- Detects Bluetooth / nearby devices permission.
- Detects music and video access permission.
- Detects overlay, notification and battery-optimization status.
- Tap an item to grant the permission or open the system settings.

### Overlay upgrade
- Group scaling for the whole overlay, 50%–160%.
- Live preview of the real display while adjusting.
- Custom parameter names, units and emoji.
- Hide parameter name and unit independently.
- The settings screen keeps the original parameter names to avoid confusion after renaming.
- Improved mis-touch lock.
- Separate portrait and landscape layouts.
- Overlay layout import and export.
- Lock-screen dashboard and lock-screen notification, with better lock-screen compatibility.

### Board compatibility
- JK / 极空 support kept.
- ANT / 蚂蚁 old and new support kept.
- JBD / 嘉佰达 experimental support added.
- DALY A5 experimental support added.
- Bluetooth system-password pairing entry added.
- Better Bluetooth reconnect after disconnection.
- Ride-learning data and alert thresholds saved independently for each battery.

### Ride data and range
- Energy consumption statistics.
- Average energy consumption display.
- Voltage, current and temperature history curves.
- Improved smart range estimation.
- "Estimated remaining mileage" renamed "estimated remaining range".
- Better stale-Bluetooth-data warnings to reduce false alarms caused by old data.

### Smart alerts
- Low-battery voice alert.
- Cell delta too large alert.
- High-temperature warning.
- User-defined alert thresholds.

### Other
- Demo mode: try the dashboard without connecting a board.
- GitHub latest-version check.
- Terms of use and disclaimer.
- Third-party brand and rights notice.
- Developer info and WeChat appreciation entry.
- Feedback and suggestion entry.
- Fixed some parameters not refreshing correctly.

## Beta notes

This build is a test version. The newly added board protocols, lock-screen display and some features still need on-device verification. Compatibility may differ between phone systems, board models and firmware versions. Vendor standalone password authentication is still being adapted. Data and alerts provided by the app are for reference only; always rely on the actual state of the board.

---

# BMS Float v0.4.0 Beta 更新公告

原名：**CellFloat（电池浮窗）** · 更新日期：2026年12月17日 · 作者：kemi1412

本次版本进行了较大规模的功能升级与界面优化，软件正式更名为 **BMS Float**，致力于提供更加便捷、直观、个性化的电池保护板实时监测体验。

## 🎨 界面全面升级
- 全新仪表盘式界面设计。
- 新增仪表、设备、浮窗、我的四大导航页面。
- 新增深色模式与浅色模式。
- 新增中文、英文及跟随系统语言功能。
- 优化界面布局、按钮样式及操作逻辑。
- 新增新手使用教程，降低首次使用门槛。

## 🔐 权限管理优化
- 新增统一权限管理中心。
- 支持检测 GPS 定位权限及定位开关状态。
- 支持检测蓝牙、附近设备权限。
- 支持检测音乐、视频访问权限。
- 支持检测悬浮窗、通知及电池优化状态。
- 支持点击对应权限进行授权或跳转系统设置。

## 🫧 悬浮窗功能升级
- 新增整组悬浮窗缩放功能，支持 50%～160% 调节。
- 支持调节过程中实时预览实际显示效果。
- 支持自定义参数名称、单位及 Emoji 表情。
- 支持独立隐藏参数名称及单位。
- 设置界面保留原始参数名称，防止自定义后混淆。
- 优化悬浮窗防误触锁定机制。
- 支持横竖屏独立布局。
- 新增浮窗布局导入、导出功能。
- 新增锁屏仪表及锁屏通知显示功能，优化锁屏兼容性。

## 🔋 保护板兼容性升级
- 保留极空 JK 保护板支持。
- 保留蚂蚁新旧版本保护板支持。
- 新增嘉佰达 JBD 保护板实验性支持。
- 新增 DALY A5 保护板实验性支持。
- 新增蓝牙系统密码配对入口。
- 优化蓝牙断线重连机制。
- 支持多块电池独立保存骑行学习数据及提醒阈值。

## 🚲 骑行数据与续航优化
- 新增骑行耗电量统计。
- 新增平均能耗显示。
- 新增电压、电流及温度历史变化曲线。
- 优化智能续航估算。
- 将「预估剩余里程」更名为「预计剩余续航里程」。
- 优化蓝牙数据失效提醒，减少旧数据造成的误判。

## 🔊 智能提醒功能
- 新增低电量语音提醒。
- 新增电芯压差过大提醒。
- 新增高温预警功能。
- 支持用户自定义提醒阈值。

## 🛠️ 其他新增功能
- 新增演示模式，无需连接保护板即可体验仪表数据。
- 新增 GitHub 最新版本检查功能。
- 新增使用须知及免责声明。
- 新增第三方品牌及权利声明。
- 新增开发者信息及微信赞赏入口。
- 新增意见反馈与建议入口。
- 修复部分参数未正常刷新显示的问题。

## ⚠️ 测试版本说明
- 当前版本为测试版本，新增保护板协议、锁屏显示及部分功能仍需实机验证。
- 不同手机系统、保护板型号及固件版本可能存在兼容性差异。
- 厂商独立密码认证功能仍在适配中。
- 软件提供的数据及提醒仅供参考，请以保护板实际状态为准。

---

## Assets / 附件说明

- `BMS-Float-v0.4.0.apk` — Android installer / Android 安装包
- `BMS-Float-v0.4.0-source.zip` — full source of this version / 该版本完整源码（顶层目录 `BMS-Float-v0.4.0/`）

## Checksums / 校验值
```
a8c30c34f4d538e9e5966ed8307bb1ea3df6157131b7f4dc629d2efe70e3520a  BMS-Float-v0.4.0.apk
942a739ca40a8e37fd18e1b7f253b84686e1d0be1fc6a03b4810a5c8577af43a  BMS-Float-v0.4.0-source.zip
```
