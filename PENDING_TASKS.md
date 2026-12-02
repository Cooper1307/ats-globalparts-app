# ATS 汽配 App · 站长手动处理事项清单 (PENDING TASKS)

> 本文件记录需要站长（所有者）手动拍板或在个人账号/终端上操作的事项。代码侧已全部接通。

---

### 🔑 1. 生成与保管正式签名密钥 (`.jks`)
- **说明**：发布 Release 正式包（上架 Google Play 或发给客户安装）需要唯一签名密钥。红线规定私钥永不进仓库。
- **操作步骤**：
  1. 在 Android Studio 顶部菜单点 `Build` -> `Generate Signed Bundle / APK...`
  2. 选择 `Android App Bundle` 或 `APK` -> 点 `Next`
  3. 点击 `Key store path` 下方的 `Create new...`，选择保存路径（**不要保存在项目代码目录下**）
  4. 填写密码、别名（Alias）和密钥信息并妥善备份。

---

### 📱 2. 应用市场上架与素材准备
- **说明**：真机效果已验证通过，上架前需要站长准备以下信息。
- **清单**：
  - 应用截图：可以直接使用测试时导出的高清真机截图。
  - 隐私政策网址：`https://atsglobalparts.com/privacy-policy`（独立站已发布）。
  - 应用分类：汽车与交通 / 商务（Auto & Vehicles / Business）。
  - 联系邮箱：官方邮箱（禁用个人邮箱与手机号）。

---

### 🧩 3. Android Studio 插件配置确认
- **说明**：以下 3 个开发增强插件已手动解压安装在插件目录中：
  - Key Promoter X
  - GitToolBox (600.3.6+261)
  - Rainbow Brackets
- **操作**：站长若重启 Android Studio，插件会自动加载生效。如遇兼容性提示可随时在 `Settings -> Plugins` 中调整。

---

*生成时间：2026-12-02 | 项目：ats-parts-app*