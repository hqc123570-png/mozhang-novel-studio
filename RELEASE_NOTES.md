# 墨章 · AI 小说工坊 v1.1.0

## 本次更新

- 新增底部「资源」页签与内置机器人 **「墨寻 · 资源官」**：对话式联网检索免费大模型额度、API Key 申请入口与 GitHub 开源工具。
- 官方免费额度入口覆盖 8 家平台：硅基流动、智谱 BigModel、阿里云百炼、火山方舟、Groq、Google AI Studio、OpenRouter、GitHub Models；支持一键打开申请 Key 页面、复制 OpenAI 兼容 Base URL、打开控制台。
- 网页实时检索：夸克搜索 → 神马搜索 → Bing RSS 逐级兜底，无需搜索 API Key。
- GitHub 开源项目搜索：调用公开 Search API，按 Star 排序；遇到未登录限流或断网时自动展示内置精选仓库。
- 密钥安全：输入中检测到疑似 API Key / Token 时本地拦截，不发送、不保存；搜索结果自动脱敏并过滤来源不明的 Key 获取页面。机器人**不抓取、不共享、不内置任何人的 API Key**。
- 首页新增「墨寻 · 资源官（内置机器人）」入口卡片；「我的」页更新版本号与密钥安全说明。
- 保留 v1.0.0 全部功能：小说正文 / 简介 / 类型 / 标签 / 分章大纲图 / 写作思路生成、两份独立 Word 导出、三主题大纲 PNG、书架、六家平台上架流程与投稿资料包、离线 / 云端双引擎。

## 安装包信息

- 文件：`mozhang-novel-studio-v1.1.0.apk`
- 包名：`com.mozhang.novel`
- 版本：`1.1.0`（versionCode 2）
- 系统要求：Android 8.0 及以上（minSdk 26，targetSdk 34）
- 签名：APK Signature Scheme v2 / v3
- 文件 SHA-256：`0e4f59a2f9bd19f3086bf844820198f365001bf22d1b7cb9ebc7b0d04a13b787`
- 签名证书 SHA-256：`abbf7ba2da9ae498aaac7f4efc39e42fb71f8bf422b292102d268e45c0bdc619`

## 说明

- 资源官提供的官方免费额度与活动信息核对时间为 2026 年 12 月，具体金额、限流与可用模型以各平台官网实时页面为准。
- 当前构建未在真机或模拟器上完成点击回归；已通过 Gradle 编译、Android Lint、签名校验与资源官 / 导出逻辑的 JVM 冒烟测试。
