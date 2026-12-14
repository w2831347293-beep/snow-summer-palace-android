# 雪中颐和园 Android 云端 APK 编译

## 本版本内容
- 基于现有 Android WebView 壳工程。
- 全景资源和网页资源打包在 APK assets 内，可离线启动。
- 加入 GitHub Actions 工作流：`.github/workflows/android-apk.yml`。
- CI 使用 Java 17、Gradle 8.9、Android SDK Platform 35 / Build Tools 35.0.0。

## 云端编译方式
1. 将本目录中的全部文件上传到一个 GitHub 仓库的根目录。
2. 在 GitHub 仓库打开 Actions，启用 Actions（若 GitHub 提示）。
3. 选择 `Build Android APK` 工作流，点击 `Run workflow`。
4. 等待 `Build debug APK` 成功。
5. 在该次运行页面底部的 Artifacts 下载 `snow-summer-palace-debug-apk`，解压得到 `app-debug.apk`。
6. 将 APK 传到安卓手机安装。首次安装可能需要允许该来源安装应用。

## 自动触发
向 `main` 或 `master` 分支推送 `app/`、Gradle 配置或工作流变更时会自动编译。

## 重要说明
- 当前构建产物是用于测试安装的 debug APK，不是 Google Play 发布签名包。
- 这个工程当前是 360°全景观察原型，并非完整实地扫描的颐和园三维重建；真正的可行走三维场景仍需单独制作模型和交互系统。
- GitHub 云端编译必须在用户自己的 GitHub 仓库中触发。本地准备好工作流不等于已经执行了远端编译，也不代表 APK 已生成。
