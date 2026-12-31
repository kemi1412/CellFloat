# BMS Float

[English](README.md) | **简体中文**

> 安卓电池保护板与骑行仪表：通过低功耗蓝牙读取电池数据，结合 GPS 显示速度、里程和续航，并提供悬浮窗、全屏仪表、地图上层仪表与本地音乐歌词。

[![Latest release](https://img.shields.io/github/v/release/kemi1412/CellFloat?include_prereleases)](https://github.com/kemi1412/CellFloat/releases)
[![Platform](https://img.shields.io/badge/platform-Android-3ddc84)](https://github.com/kemi1412/CellFloat/releases)

## 当前源码

`main` 分支为 **S118** 源码快照：

- 版本名 `0.8.3`，版本代码 `63`
- 应用显示名称 **BMS Float**
- 支持 Android 8.0 及以上
- 主应用包名 `cn.cellfloat.monitor`
- 并列安装版使用独立预览包名，可与主应用共存

GitHub Releases 中的安装包和源码包是历史版本，可能早于 `main`；安装前请查看对应版本的发布说明。

## 功能概览

- 支持极空 JK、蚂蚁 ANT、嘉佰达 JBD 和 DALY A5 等保护板协议，实际字段取决于型号与固件
- GPS 速度、骑行里程、骑行时间、续航估算和能耗统计
- 可配置悬浮卡片、全屏仪表、地图上层仪表和锁屏显示
- 本地音乐、同步歌词、天气、主题和四边面板
- 虚拟伙伴与可选大肥鱼动作包
- 嘉佰达 JBD 只读密码流程，可选择按设备加密记住只读密码

## 下载与构建

已发布的 APK 请到 [GitHub Releases](https://github.com/kemi1412/CellFloat/releases) 下载。除非发布说明另有注明，构建使用本地或测试签名；仓库不包含作者原签名密钥。保留原应用数据升级时，需要继续使用相同的包名和签名密钥。

项目使用轻量 Android 构建脚本。需要 JDK 17、Python 3、Android SDK 34、Android Build Tools（`aapt`、`aapt2`、`zipalign`、`apksigner`），以及包含 `android34.jar` 和 `r8.jar` 的工具目录。

```bash
# 离线测试
bash tests/run.sh

# 主应用构建
bash build.sh

# 并列安装版构建（独立预览包名）
SIDE_BY_SIDE=1 PREVIEW_SLOT=4 bash build.sh
```

构建脚本会输出产物目录。默认从 `../.speedtools` 读取构建工具，把签名材料保存到 `../.cellfloat-signing`；可通过 `TOOLS`、`ANDROID_JAR` 和 `KEYDIR` 调整。请妥善保管签名密钥，不要提交到 Git。

## 文档

| 内容 | 文档 |
| --- | --- |
| 当前中文使用指南（S118） | [BMS Float 0.8.3 · S118](docs/user-guide/BMS-Float-v0.8.3-S118.zh-CN.md) |
| 早期 v0.8.3 说明（S61） | [BMS Float 0.8.3 · S61](docs/user-guide/BMS-Float-v0.8.3-S61.md) |
| v0.8.2 使用指南 | [BMS Float 0.8.2](docs/user-guide/BMS-Float-v0.8.2.md) |
| 主题与 DIY | [主题说明](docs/user-guide/THEMES.zh-CN.md) |
| 嘉佰达认证 | [JBD 认证说明](docs/technical/JBD-AUTH.md) |
| 完整更新日志 | [CHANGELOG.md](CHANGELOG.md) |
| 发布文档 | [发布记录索引](docs/releases/README.md) |
| 开发记录 | [PROGRESS.md](docs/development/PROGRESS.md) |
| 测试输出 | [TESTS.txt](docs/testing/TESTS.txt) |
| 全部文档 | [文档索引](docs/README.md) |

## 兼容性

支持 Android 8.0 及以上。保护板支持极空 JK、蚂蚁 ANT、嘉佰达 JBD 和 DALY A5 等协议；可用字段受板型、固件、定位条件和手机系统影响。JBD 密码流程目前只有合成离线测试，仍需目标板和固件核验。读数仅供参考，请以保护板实际状态为准。

## 许可证

[MIT](LICENSE)
