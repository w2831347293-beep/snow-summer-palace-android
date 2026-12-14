# 雪中颐和园 Android

Android 手机离线全景体验原型。工程内置本地全景资源与 WebView 壳。

## 云端生成 APK
请先查看 [CLOUD_BUILD_GUIDE.md](CLOUD_BUILD_GUIDE.md)。GitHub Actions 工作流位于 `.github/workflows/android-apk.yml`。

成功运行后，从 Actions 运行详情页下载 `snow-summer-palace-debug-apk` artifact，解压即可得到 `app-debug.apk`。

注意：这是 debug 测试包。当前版本为 360°全景原型，尚不是完整的可行走三维颐和园重建。
