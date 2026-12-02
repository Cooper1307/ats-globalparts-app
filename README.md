# ATS Global Parts App

汽配独立站 atsglobalparts.com 的安卓 App。

当前状态：第一版是 WebView 套壳（打开官网），已具备完整的上架轻量完成度与交互体验优化：
- 官方应用图标：直接基于独立站官方 Logo（`公司logo图.png`）生成 Adaptive Icon 与全密度高清图标
- 品牌冷启动屏：匹配 ATS 品牌蓝白色调 Splash 窗口，消除白屏等待感
- 全全面屏沉浸适配：System Bar / Edge-to-Edge Window Insets 自动避让状态栏与手势导航条
- 桌面快捷菜单（App Shortcuts）：长按桌面图标快速触发「搜索配件」或「发图询价」
- 域名深度链接（Deep Linking）：支持自动接管 `https://atsglobalparts.com/*` 链接并在 App 内打开
- 页面加载体验：顶部微型品牌加载进度条 + 下拉刷新（SwipeRefreshLayout）
- 原生文件下载器：点击 PDF 手册/配件规格书时自动调用 `DownloadManager` 在后台下载
- Cookie 状态持久化：开启 `CookieManager.flush()`，保持购物车与登录状态
- 实时网络监测与重连恢复：`ConnectivityManager` 监听网络状态，网络断开提示，重连后自动恢复页面
- 照片询价通道：`WebChromeClient` + `FileProvider` 支持调起相机实时拍摄零件或从图库选图
- WhatsApp & 邮件拉起：点击网页上 WhatsApp/wa.me/mailto 链接时直接拉起对应应用
- 离线网络兜底：网络连接异常时展示友好卡片与重试按钮
- 退出防误触：根页面双击返回键提示并退出，避免误触直接关闭应用

后续根据业务需要可逐步扩展原生功能。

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
