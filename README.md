![BMS Float](docs/images/bms-float.svg)

# BMS Float · 电池浮窗与骑行仪表

在安卓手机上通过蓝牙读取电池保护板数据。骑行时打开地图，仍能在浮窗里看到电量、电压、电流和单体压差；也可以把手机横过来当全屏仪表。

**[下载 APK](https://github.com/kemi1412/CellFloat/releases/download/v0.8.3/BMS-Float-v0.8.3-test3.apk)**　·　[中文上手指南](README.zh-CN.md)　·　[更新日志](CHANGELOG.md)　·　[English](docs/English.md)

> **下载前请看版本**：上面的 APK 是 **0.8.3 Test 3**，安装后名称带 Test 3。去掉后缀的 **BMS Float** 是较新的 S118 源码，尚未发布对应 APK。

## 选哪个版本？

| 想做什么 | 对应版本 | 入口 |
| --- | --- | --- |
| 直接安装体验 | 0.8.3 · S61，版本代码 11 | [发布说明与校验文件](https://github.com/kemi1412/CellFloat/releases/tag/v0.8.3) · [使用说明](docs/user-guide/BMS-Float-v0.8.3-S61.md#三步上手) |
| 使用新版仪表、地图浮窗或记住 JBD 密码 | 0.8.3 · S118，版本代码 63 | [下载源码](https://github.com/kemi1412/CellFloat/archive/refs/heads/main.zip) · [自行构建](docs/development/BUILD.md) |

## 骑行时怎么用

- **看电池**：在「设备」选择保护板协议，扫描连接。支持极空 JK、蚂蚁 ANT、嘉佰达 JBD 和 DALY A5 的部分型号，具体字段取决于固件。
- **看速度和里程**：没有连接保护板也能用 GPS 记录骑行。续航估算还需要电池容量和能耗数据。
- **看导航**：使用悬浮卡片，或在 S118 中[把仪表放到地图上](docs/user-guide/BMS-Float-v0.8.3-S118.zh-CN.md#导航时在地图上显示仪表)。
- **调整仪表**：在 S118 中[编辑布局](docs/user-guide/BMS-Float-v0.8.3-S118.zh-CN.md#编辑布局与预览)，也可以导入[主题示例](themes/)。

支持 **Android 8.0 及以上**。首次连接请与厂商应用核对读数。JBD 只读密码流程已做离线测试，仍需在目标保护板上验证。

[全部文档](docs/README.md) · [历史版本](https://github.com/kemi1412/CellFloat/releases) · [反馈问题](https://github.com/kemi1412/CellFloat/issues) · [MIT 许可](LICENSE)
