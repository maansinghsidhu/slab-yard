# 隐私政策 — SlabYard

**生效日期：** 2026年4月1日  
**开发者：** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**注册地址：** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`) 旨在作为一款离线优先的混凝土体积、钢筋排布与浇筑报价估算工具。我们致力于将数据收集降至最低，且不包含任何第三方广告 SDK 或分析追踪器。

## 1. 本地设备存储
- 工地记录、slab/条基计算结果、本地商混站预设及公司报价单抬头设置均通过 Android Room 和 Jetpack DataStore 本地存储在您的设备上。
- 基础计算器、钢筋网格、CSV/JSON/PDF 导出、Glance 主屏幕组件及浇筑计时通知在零网络连接且无需强制注册账号的情况下即可完全运行。

## 2. 可选云同步与身份验证
- 如果您在“同步 & Pro”中明确选择**使用 Google 登录**，SlabYard 仅出于验证您的总承包商账户身份的目的，使用 Android Credential Manager 和 Firebase Authentication（`fleet-02-maani`，租户 `slab-yard-te4h5`）。
- 当您点击**推送备份**或**拉取备份**时，您的项目台账和搅拌站预设将同步至限定于您已认证用户 ID 的独立命名 Cloud Firestore 数据库（`slab-yard`，路径 `users/{uid}/projects`）。

## 3. 可选 AI 照片算量
- 当 Pro 用户通过系统照片选择器调用**扫描草图照片**时，所选图片将仅通过 Firebase AI Logic (`gemini-2.5-flash`) 发送，用于提取混凝土尺寸、钢筋间距及 $/yd³ 单价至您的可编辑现场剪贴板中。
- SlabYard 不会请求后台照片权限（不请求 `READ_MEDIA_IMAGES`；仅针对您选择的单张照片使用系统照片选择器 URI 访问权限）。

## 4. Google Play 计费
- 可选的 Pro 升级项（`slabyard_pro_monthly`、`slabyard_pro_yearly`、`slabyard_pro_lifetime`）由 Google Play 计费库独家处理。Northfield Software LTD 绝不会接收或存储您的支付卡详细信息。

## 5. 通知
- 仅当您启动可选的浇筑调度计时器以在混凝土运送及初凝可塑期窗口期间提醒您时，才会请求通知权限（`POST_NOTIFICATIONS`）。

## 6. 数据删除与联系方式
- 您可以随时在应用内登出或删除浇筑条目。如需请求删除可选云同步的项目记录，请发送电子邮件至 `maanindersinghsidhu@gmail.com` 并附上您的账户邮箱。
