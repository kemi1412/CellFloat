# Android 页面检查

此处是独立的 Android Instrumentation 测试，不进入 BMS Float 应用。仅用于新的安卓模拟器和独立测试包 cn.cellfloat.monitor.preview2。测试程序会临时设置中文及抑制首次使用提示，结束后恢复这两项设置。不要在个人手机或有实际连接记录的安装中运行。

1. 使用 JDK、Android SDK、构建工具和已有 TOOLS 目录。KEYDIR 指向仅用于此轮模拟器测试的本地签名目录，不能使用正式发布密钥。应用和测试程序使用同一套测试签名。
2. 在源码根目录运行下列两条构建命令。第二条命令的参数取自第一条命令的 Output 路径。两个输出目录各自独立。
3. 选择全新的 Android 模拟器，等待开机完成。如出现 Android 自带的全屏使用提示，请先点「知道了」关闭该提示再运行，避免遮挡全屏页面。只安装此测试包和独立检查程序，使用 adb -s 指定模拟器编号。无需蓝牙、位置、媒体或悬浮窗权限。

```bash
SIDE_BY_SIDE=1 PREVIEW_SLOT=2 bash build.sh
bash tests/android/build.sh "$APP_BUILD_DIR"
adb -s "$AVD" install "$APP_BUILD_DIR/BMS-Float-0.8.2-test.apk"
adb -s "$AVD" install "$CHECK_BUILD_DIR/check.apk"
adb -s "$AVD" shell am instrument -w cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.PreviewCheck
```

检查主页、离线设备页、确认窗口、仪表编辑器、无数据的全屏仪表和返回。确认窗口只使用测试名称和地址并返回，没有连接测试地址。完整成功必须有 Android UI checks passed ，如果输出 INSTRUMENTATION_CODE，该值应为 -1。设备列表中的真实蓝牙广播、厂商密码、系统授权弹窗、定位准确度和锁屏层级仍需单独验证。

如需手动截屏，将运行命令中的 -w 换为 -w -e hold yes。收到 SCREEN_ 阶段标记后有 14 秒时间在另一个终端运行 `adb -s "$AVD" exec-out screencap -p > page.png`。每个页面请使用不同的文件名。

## 连接选项与离线浮窗

Android 10 及以上会额外检查同一个确认页切换嘉佰达、蚂蚁和极空之后显示的选项，并取消连接。为同时验证真实系统浮窗，可在这台一次性的测试模拟器上先通过「设置 → 特殊应用权限 → 显示在其他应用上层」允许 BMS Float Test 2，然后执行以下命令。

```bash
adb -s "$AVD" shell am instrument -w -e overlay yes cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.PreviewCheck
```

浮窗检查会点击主页开关，等待悬浮锁附加到系统窗口，切换锁定、解锁，验证无保护板和定位时不会伪造读数，切换全屏仪表，再通过仪表的返回逻辑切回浮窗并关闭。结束后关闭该测试安装的悬浮窗授权，或删除这台一次性测试模拟器。这些步骤不用于个人手机，不需要输入任何真实密码。

## 独立锁屏检查

只在 Android 10 或更高版本的全新一次性模拟器上运行。使用滑动锁屏，先保证屏幕已打开、未锁定，不设置或输入任何解锁凭据。测试前确保没有授权公开显示、没有连接过保护板。此项不要求授予悬浮窗权限。

```bash
adb -s "$AVD" shell am instrument -w cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.LockCheck
```

1. 等待 SLEEP_NOW 提示，用模拟器电源键熄屏。
2. 等到 WAKE_NOW，继续等待约 7 秒，再按电源键亮屏。不要解锁。
3. LOCK_VISIBLE 表示系统仍处于锁定状态，仪表在前台。测试程序自动点按退出，再检查系统仍然锁定。最后必须显示 Android lock display checks passed。

期间只用干净的测试应用临时确认公开读数，退出后清除测试用的授权标志。不要在真机或含真实个人信息的环境运行。测试覆盖独立的锁屏仪表，不代表不同厂商的普通系统浮窗均可盖住锁屏，也不代表关屏后仍有显示。

## 无保护板时的定位恢复

使用单独的 Android 13 测试模拟器。仅对这一份 BMS Float Test 2 开启精准定位权限、悬浮窗权限，保持系统总定位开关关闭。不要配对设备或授权附近设备。用新的测试配置，确保未保存设备和语言。运行期间保持用户界面在前台，测试不会自动设置系统权限。

```bash
adb -s "$AVD" shell am instrument -w cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.GpsCheck
```

1. 看到 GPS_ON 后，开启该模拟器的系统定位总开关，保持应用处于前台。只对自己的一次性模拟器操作。可在第二个终端执行 `adb -s "$AVD" shell cmd location set-location-enabled true`。
2. 等待 GPS_ON_SUBSCRIBED。通过模拟器位置工具发出模拟 GPS 数据。例如 `adb -s "$AVD" emu geo fix 120.0005 31.00001 20 9 10`，经度在前，纬度在后，速度为节。可每隔约两秒发一个新点，等到 GPS_OFF 即停止。
3. 看到 GPS_OFF 时关闭该模拟器的系统定位开关。看到 GPS_AGAIN 时重新打开，等待 GPS_AGAIN_SUBSCRIBED 并重复步骤 2。
4. 必须看到 Android GPS overlay checks passed。结束后恢复这台临时模拟器的设置或删除该模拟器。无真实 GPS 精度、实车或实际蓝牙连接覆盖。

此项也会核对首页的缺失读数弹窗，请使用默认勾选全部 11 项的配置。在 GUIDE_EMPTY 阶段检查手机定位设置入口和保护板连接按钮，在 GUIDE_PARTIAL 阶段核对已显示 3/11 项，确认不再出现多余的定位设置入口。前一个按钮进入设备页，后一个「选择信息」进入浮窗页。测试不点击扫描或修改所选指标。运行命令加上 -e hold yes 后，这两个阶段各停留 14 秒便于人工截图。

S30 起，说明框的两个按钮使用屏幕坐标模拟触摸。保持应用在前台并使用默认字体和 720 × 1520 纵向模拟器，避免其他窗口遮挡。用例会检查弹窗显示期间浮窗已经移除，读数仍然更新，点击按钮后恢复原布局。系统定位恢复后，还会打开一个使用模拟名称和地址的蚂蚁确认框，随即按返回取消，不发起连接。RESTORED 阶段可检查悬浮锁和三个数据窗是否恢复。使用 -e hold yes 时，此阶段也会停留 14 秒。

## S35 仪表天气与透明 GIF 检查

使用上面的两个 APK，选择全新、已解锁的 Android 13 模拟器。仪表偏好和自定义形象文件必须为空。仅使用模拟器里的独立测试安装。命令如下。

```bash
adb -s "$AVD" shell am instrument -w cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.MediaCheck
```

- 用 S33 获取的柏林天气响应中 current 的原始字段检查解析，显示测试用当前时间重放读数。检查三项同显、仅剩零度、超时和未设置城市时的显示。测试不请求个人位置，也不依赖模拟器访问天气服务。
- 通过文件选择回调导入自制两帧透明 GIF，检查颜色、透明像素、循环、无效文件解码拒绝，以及关闭编辑器后从文件重开全屏仪表。没有操作系统文件选择器，不测第三方相册或大文件播放帧率。
- 等待 Android dashboard checks passed。测试结束时清理本次创建的仪表偏好和 GIF。锁屏用例须单独执行，结束后模拟器会保持锁定。

编辑页面关闭后需完成销毁，再启动单独的仪表页面。在仪表的最后一次退出时检查 finish 请求、前台状态、焦点和刷新任务（Android 10 及以上）。不要求系统在固定秒数内销毁已离开前台的最后一个页面。2026-12-18 的首轮测试中，系统已回到桌面，最后一个仪表页面仍停留在 STOPPING，等待 onDestroy 超时。上述调整只涉及独立测试程序。

## 0.8.0 仪表与悬浮窗场景

在没有真实使用记录的 Android 13 模拟器上运行。先解锁到桌面，确认系统全屏提示已关闭。为 BMS Float Test 2 打开「显示在其他应用上层」，保持定位、附近设备和媒体权限关闭，不连接保护板。运行命令如下。

```bash
adb -s "$AVD" shell am instrument -w cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.ScenesCheck
```

独立检查程序通过页面本身的点击、长按和切换方法操作，统计实际挂载到系统中的浮窗数量。等待输出 Android 0.8 scene checks passed。覆盖哆啦主题横竖屏、缺项自动收起与保留、合并 11 项、轮播、快速收放、进入全屏仪表、直接返回浮窗及停止服务。该检查不验证手指命中率、各厂商后台限制和连接实物的耗时。

检查程序会将图像写入独立测试包的外部文件目录。仪表图由编辑器的示例读数渲染，悬浮窗设置图来自应用页面。这里没有实际骑行数据。

```bash
for name in themes dora-wide dora-tall rail tiles; do
  adb -s "$AVD" pull "/sdcard/Android/data/cn.cellfloat.monitor.preview2/files/$name.png" "./$name.png"
done
```

继续检查后台控制时，使用同一台未连接保护板的模拟器，在第一轮结束后运行以下命令。

```bash
adb -s "$AVD" shell am instrument -w -e background 1 cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.ScenesCheck
adb -s "$AVD" pull /sdcard/Android/data/cn.cellfloat.monitor.preview2/files/styles.png ./styles.png
```

第二轮用实际的 OverlayPreview 控件绘制四种主题对比图，开启 11 个独立窗口，将应用任务移到后台。程序向边缘按钮分发按下和抬起事件，检查收放及布局切换。再从浮窗菜单进入仪表，调用长按事件并选择菜单中的合并栏。该轮与第一轮覆盖部分相同路径，断言数量分别记录。

## 0.8.1 仪表全选与缺项补位

按照上面的独立模拟器准备步骤安装，使用未保存真实设备的测试版，保持已解锁和悬浮窗权限，位置关闭。执行以下命令。

```bash
adb -s "$AVD" shell am instrument -w -e reflow 1 cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.ScenesCheck
for name in all-wide orbit-wide sky-wide sky-tall; do
  adb -s "$AVD" pull "/sdcard/Android/data/cn.cellfloat.monitor.preview2/files/$name.png" "./$name.png"
done
```

- 检查旧通勤组合的单项选择与颜色、单独保存的横竖屏预设、新用户默认 11 项、首页仪表页计数和对话框全选。
- 在极光环轨横屏和哆啦横竖屏中依次切换全部、仅保护板、仅 GPS，再回到全部读数。检查每个读数是否可见、位置是否越界、区域是否重叠、主读数是否扩大、临时尺寸是否影响完整布局。对比图由 Android 编辑器绘制，示例数据不进入实际监测。
- 最后在无数据的实时预览中开关留位，检查显示 11 个占位与仅显示时钟。此项不连接蓝牙硬件。

## 0.8.2 仪表自动旋转和独立卡片

按上文编译并安装同签名的 preview2 和检查程序，使用专用的全新 Android 13 模拟器。保持测试应用的悬浮窗权限已开启、屏幕解锁、系统定位关闭，不添加真实设备。AVD 是 adb devices 列出的模拟器编号。

```bash
bash tests/android/rotation.sh "$AVD"
for name in packed samples spacing; do
  adb -s "$AVD" pull "/sdcard/Android/data/cn.cellfloat.monitor.preview2/files/$name.png" "./$name.png"
done
```

脚本从竖屏开始，读取测试输出的方向标记并调节模拟器的加速度传感器，结束后恢复竖屏。不通过系统强制旋转替代传感器。手动复现时，在第一个终端运行下列命令。

```bash
adb -s "$AVD" emu sensor set acceleration 0:9.77631:0.812349
adb -s "$AVD" shell am instrument -w -e rotation 1 cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.ScenesCheck
```

在另一个终端按下表操作，每个标记只响应一次。收到带有 _DONE 后缀的消息表示已完成该步骤。

| 标记 | 传感器指令 |
| --- | --- |
| TURN_LEFT | `adb -s "$AVD" emu sensor set acceleration 9.77631:0:0.812349` |
| TURN_UP | `adb -s "$AVD" emu sensor set acceleration 0:9.77631:0.812349` |
| TURN_RIGHT | `adb -s "$AVD" emu sensor set acceleration -9.77631:0:0.812349` |
| TURN_BACK | `adb -s "$AVD" emu sensor set acceleration 0:9.77631:0.812349` |

- 先检查新旧分组默认值，在实际系统窗口中验证 11 项、6 项、重新显示 11 项，检查圆心、排序、触摸范围与间距。GAP_PX 为 0 和 24 dp 对应的最近窗口距离，单位为像素。
- 再检查遗留竖屏偏好、屏幕尺寸、当前主题、11 项留位和时钟，验证实况旋转期间同一仪表实例持续运行。最后在竖放的模拟器中固定横屏编辑，切回实况应自动回竖屏。
- 以 Android 0.8 scene checks passed 为成功标志。使用留位功能检查窗口，预览 PNG 使用示例数据，未连接硬件。
