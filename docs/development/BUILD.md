# 构建 / Build · S168

[首页](../../README.md) · [发布检查](../testing/S168.md) · [导航依赖与许可](../../vendor/README.md)

仓库和发布页的轻量源码 ZIP 都可使用。全量仓库另有可选动画库，不打入 APK。 / Both the Git tree and the lightweight source ZIP contain the app build inputs. The optional full animation archive is not packaged.

## Compose · 主界面

验证环境：JDK 21、Gradle 8.10.2、Android SDK 34、Build Tools 34、AGP 8.5.2、Kotlin 1.9.24。安装 Gradle 并设置 `ANDROID_HOME`。首次解析构建与测试依赖需要网络。仓库未带 Gradle Wrapper。

Use the versions above, an installed Gradle CLI and an Android SDK. Run from the repository root:

```bash
sha256sum -c vendor/SHA256SUMS
gradle testDebugUnitTest --tests '*ScreenTest*' assembleRelease
# Separate application ID, not a main-app upgrade:
gradle assembleRelease -Pnavlab
```

先复制第一个构建结果，再构建另一种包名，以免同名文件被覆盖。正式构建默认未签名，见 `build/outputs/apk/release/`。图片测试输出在 `build/ui-shots/`。ARM64 主机如需替代 AAPT2，可传 `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2`。`-PuseTestMirror` 仅额外启用 AndroidX Test 镜像。

Release APKs are unsigned. Copy the APK before rebuilding with a different application ID. Align and sign your own build with Android SDK tools. The debug build uses a different key. Neither signing keys nor local SDK paths are distributed.

## Lite / DIY · 经典界面与编辑器

Bash、Python 3、JDK、Android SDK 34、Kotlin CLI 1.9.24 或 `GRADLE_HOME` 指向 Gradle 8.10.2。把 `aapt`、`aapt2`、`zipalign`、`apksigner` 加入 PATH。设置 `TOOLS` 指向含有 D8 的 `r8.jar` 所在目录（发布验证用 D8 8.7.18）。

```bash
export ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
export PATH="$ANDROID_HOME/build-tools/34.0.0:$PATH"
export TOOLS="$HOME/.speedtools"
export KEYDIR="$HOME/.cellfloat-dev-signing"
python3 tests/nav_stop.py
bash tests/run.sh
bash build.sh
SIDE_BY_SIDE=1 PREVIEW_SLOT=nav bash build.sh
STUDIO=1 bash build.sh
```

`build.sh` prints an `Output:` directory. It creates a local development key if no `app.p12` exists in `KEYDIR`. Use `REQUIRE_EXISTING_KEY=1` with an existing signing directory to fail instead. Never commit signing material. In-place updates need the same application ID and signing certificate and a non-decreasing version code.
