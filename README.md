# WaterWidget 蔚来校园插件

独立 Android 插件，提供账号登录、设备查询、扫码、订单和钱包页面，支持在 WaterWidget 中导入。

当前版本 1.4.6。在线功能需要自己的账号并受服务可用性影响。

## 本地构建

需要 JDK 21、Android SDK Platform 36 和 Build Tools 36.0.0。设置本机的 `ANDROID_HOME`，或通过 Android Studio 配置 SDK 路径。

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

macOS / Linux 可运行 `./gradlew :app:testDebugUnitTest :app:assembleDebug`。

调试 APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。可以单独安装查看插件界面，或在 WaterWidget 插件页导入。覆盖安装需要使用与设备上已安装版本相同的签名证书。

## 许可证

源码采用 MIT 许可证。详见 [LICENSE](LICENSE)。

## Runtime V2 源码

[v2/](v2/) 提供 短信登录、设备控制与充值 的 Runtime V2 插件源码，需要支持相应能力的 WaterWidget v43 或更新测试宿主。仓库中原有 Android APK 工程继续保留。源码需要使用 WaterWidget 的 V2 打包工具和发布者密钥生成签名 .wplug 包；更新现有插件须使用原发布者密钥。源码未包含 ui/sdk.js，打包时由宿主工具提供。设备、账号和支付相关功能需要在真实环境单独验收。
