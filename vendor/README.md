# 导航窗口依赖

- opal/ 两个未修改的 Java 文件来自 https://github.com/lengsukq/OpalDesk/tree/560bbc99ec09d26c52cf56ca1870b5de770075b3/bridge/src/io/github/lengsukq/opaldesk/daemon 。只调用虚拟显示器工厂和显示标记，未包含完整桌面、远程投屏和守护程序。
- shizuku/ 是 Maven Central 的 dev.rikka.shizuku 13.1.5 四个 AAR（api、aidl、shared、provider）各自的 classes.jar。使用 build.sh 离线编译，无需下载额外 Gradle 依赖。编译时 RestrictTo 属于仅注解依赖，不参与运行。
- MIT 许可位于 assets/notices/，随 APK 分发。
