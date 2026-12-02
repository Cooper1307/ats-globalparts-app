# ATS Global Parts App

汽配独立站 atsglobalparts.com 的安卓 App。

当前状态：第一版是 WebView 套壳（打开官网），后续逐步换原生页面。

## 开发环境
- Android Studio 2026.2.2（装在 `D:\MyData\installations\Android\AndroidStudio`）
- JDK 用 Studio 自带的 jbr，不用单独装
- Android SDK：`D:\MyData\installations\Android\Sdk`（compileSdk 36 / minSdk 24）
- Gradle 8.14.3，依赖走阿里云/腾讯镜像（国内直连加速）

## 打包 / 运行
命令行：
```
gradlew.bat assembleDebug   # 产物在 app/build/outputs/apk/debug/
```
或者直接在 Android Studio 里点绿色三角 Run。

## 真机测试（用数据线把 App 装到自己手机）
1. 手机开开发者模式：设置 → 关于手机 → 连点「版本号」7 次
2. 设置 → 开发者选项 → 打开「USB 调试」
3. 数据线连电脑，手机上弹出「允许 USB 调试」窗口时点允许（勾选「一律允许」省事）
4. 回到 Android Studio，顶部设备栏会出现你的手机型号 → 点绿色三角 Run ▶，App 直接装到手机

注意：小米/华为/OPPO 等国产机还要额外开「USB 安装」权限（同样在开发者选项里），否则安装会被拦。

## 注意
- `local.properties` 记的是本机 SDK 路径，不入库（.gitignore 已管）
- 签名密钥（*.jks / *.keystore）永远不进仓库
- 本仓库只管 App 代码；独立站网站文件在另一个仓库 ats-globalparts-pm，互不相关
