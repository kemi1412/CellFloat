# 从源码构建 BMS Float

[返回首页](../../README.md) · [开发记录](PROGRESS.md) · [构建脚本](../../build.sh)

## 准备环境

使用 Bash、JDK 17、Python 3 和 Android SDK 34。把 Android Build Tools 的 `aapt`、`aapt2`、`zipalign` 和 `apksigner` 加入 `PATH`。本项目直接运行脚本，不需要 Gradle。

在仓库根目录运行。默认把 Android 34 平台的 `android.jar` 放在 `../.speedtools/android34.jar`，同目录放 `r8.jar`。使用现有 SDK 时也可以指定路径：

```bash
export TOOLS="$HOME/.speedtools"  # 该目录需包含 r8.jar
export ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
bash tests/run.sh
bash build.sh
```

构建开始时打印 `Output:` 目录，结束时输出 APK 签名、包名和 SHA-256。离线测试不等同于真机蓝牙验证。

## 选择安装方式

| 用途 | 在仓库根目录运行 | 包名 |
| --- | --- | --- |
| 主应用 | `bash build.sh` | `cn.cellfloat.monitor` |
| 与主应用并装 | `SIDE_BY_SIDE=1 PREVIEW_SLOT=4 bash build.sh` | `cn.cellfloat.monitor.preview4` |
| DIY 主题工具 | `STUDIO=1 bash build.sh` | `cn.cellfloat.studio` |

主应用与并装版都显示 **BMS Float**，数据独立。首次构建默认在仓库外的 `../.cellfloat-signing` 创建本地签名。请单独保管密钥和密码，不要提交到仓库。

覆盖安装需要包名、签名一致，版本代码不能降低。用 `KEYDIR` 指向原签名目录，设置 `REQUIRE_EXISTING_KEY=1` 可以避免密钥丢失时误生成新签名：

```bash
KEYDIR=/path/to/original-signing REQUIRE_EXISTING_KEY=1 bash build.sh
```
