# Wayfork Android

Wayfork 是一个离线二选一工具。编辑两个选项后，点「帮我选」随机获得一个结果。点「再选一次」可重新随机，输入会保存在设备上。

## 运行

在 Android Studio 中打开本仓库，使用 JDK 17 和 Android SDK 35 同步 Gradle，然后在 Android 8.0（API 26）或更新的设备或模拟器上运行 `app`。

也可以在终端执行 `./gradlew :app:assembleDebug`。APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`。

Gradle 将 `images/` 打包为应用资源，首页从中加载 `googleplay.png`。替换原始 PNG 后重新构建即可更新应用内图片。
