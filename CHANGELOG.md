# 更新日志

## [0.8.3 · S168](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3-s168) · Android (113) + DIY 0.26

Compared with [S118](https://github.com/kemi1412/CellFloat/compare/v0.8.3-s118...v0.8.3-s168): new dashboard gallery, customizable round overlays, Compose home and dock, trip recovery, and optional Shizuku navigation experiments. [Upgrade guide](docs/English.md).

- **仪表**：合并表盘与风景主题的浏览方式，顶部提供当前主题预览和全屏入口。读数按方向配置，缺数设置可折叠。选择内置主题时退出座舱覆盖。
- **浮窗**：增加星轨模式、八种排布、可选装饰球与照片；新增十款主题和十种轮廓，默认圆形，可仅重设形状。
- **体验**：Compose 主界面、月夜背景和可滑动底栏，另提供经典轻量版。改进行程异常恢复与地图手势处理。
- **权限**：实验导航窗口增加可选 Shizuku 支持，普通地图浮窗沿用原有路径。地图应用与设备差异可能影响路线接续。
- **升级**：正式包沿用 S118 签名，版本代码 63 → 113。NavLab 独立安装。DIY 0.26 和此前发布的 DIY 0.19 签名不同，先导出作品。详见[发布说明](docs/releases/S168.md)。

## [0.8.3 · S118](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3-s118) · Android APK + DIY 0.19

The main APK adds a map overlay, trip comparisons, theme tools and optional per-device JBD password storage. It installs separately from Test 3 and Test 4.

与发布页上的 Test 3 相比，版本代码从 11 升至 63。以下是 [S118 使用指南](docs/user-guide/BMS-Float-v0.8.3-S118.zh-CN.md) 中的主要变化：

- **电池连接**：嘉佰达 JBD 可按设备加密记住只读密码。默认关闭；勾选后仍需通过认证并读到有效数据才会保存。可在设备记录中单独清除。
- **骑行与导航**：可把仪表叠加到地图上，查看导航摘要、历史曲线和行程对比，支持手动分段。
- **仪表定制**：新增沉浸式座舱、骑行灯组、主题导入导出与独立 DIY 工具。支持本地音乐、同步歌词和骑行伙伴。
- **应用名称**：主应用和并装版均显示为 **BMS Float**，包名仍各自独立。已发布的旧 APK 保留原名称。

## [0.8.3 Test 3 · S61](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3)（已发布预览版）

- 新增 JBD FF AA 用户密码探测与只读认证流程；认证成功后只发送原有 0x03/0x04 查询。
- 密码只在本次连接的内存中使用，不保存；系统蓝牙 PIN 配对流程保持独立。
- 新增 JBD 认证帧/超时/拒绝状态的离线测试与协议说明。目标型号和固件的实体验证待补。
- Test 3 使用新独立包名 `cn.cellfloat.monitor.preview3`。

## V0.8.2 Test 2

- 新增八种独立悬浮窗布局、实时间距预览、单窗形状及背景定制。
- 支持悬浮卡片独立透明度、毛玻璃和仪表信息栏背景、透明度及 10 档模糊。
- 仪表横竖屏跟随手机方向并同步主题；虚拟形象可拖动、缩放至 40%–220%。
- GPS 速度表新增经典指针、分段竞速和横向游标样式，量程支持 60 / 120 / 180 km/h。
- 修复仪表启动方向、主题同步、布局入口和浮窗恢复排列问题。
- 本版本为 Test 2 测试构建；详见 [双语更新说明](docs/releases/RELEASE_NOTES_v0.8.2.md) 与 [S60 进度记录](docs/development/PROGRESS.md)。

## 0.4.0 至 0.8.1 · 历史记录

[0.8.1](docs/releases/CHANGELOG-0.8.1.md) · [0.8.0](docs/releases/CHANGELOG-0.8.md) · [0.6.0](docs/archive/README-0.6.0.md) · [0.5.0](docs/archive/README-0.5.0.md) · [0.4.0](docs/releases/RELEASE_NOTES_v0.4.0.md)

## V0.3.0

- 增加 GPS 速度、单次骑行里程和活动时间。
- 增加实时暂估与个人历史能耗学习，输出 km/Ah 与预估剩余续航。学习样本门槛为已完成行程至少 3 km 且 10 分钟。
- 增加多组悬浮信息，支持环形、横向、竖向与自由布局、位置记忆、整组/单球移动和锁定。
- 增加单球轮播、拖拽排序和每项独立显示时长。
- 每项可绑定本地歌曲，支持长按播放/停止、单曲循环、随机或顺序播放；轮播双击切歌。
- 增加本机、蓝牙、有线/USB 输出选择及多输出路由尝试（受 Android 音频策略限制）。
- 增加设备备注、删除历史、自动连接、自定义应用内名称和桌面快捷入口图标。

## V0.2.0

- 从单信息条升级为六项独立悬浮球。
- 新增剩余 Ah 与运行功率。
- 新增环形布局、移动锁、整体/单球移动、大小颜色和自定义图片背景。
- 新增连接成功设备历史、备注、删除和启动自动连接。
- 增加应用内名称及桌面快捷入口图标自定义。

## V0.1.0

- 首个 Android BLE 电池悬浮测试版。
- 支持指定极空 JK02 与蚂蚁 BLE 协议基础读取。
- 支持电压、电流、剩余电量和单体最大压差悬浮显示、后台监测和断线重连。
