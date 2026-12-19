# 墨章 · AI 小说工坊

原生 Android 小说创作工具：输入**标题、主要内容、目标读者**，生成小说正文、作品简介、作品类型、作品标签、分章大纲图和独立成册的写作思路，并按番茄小说、起点中文网、七猫中文网、晋江文学城、知乎盐言故事、豆瓣阅读 6 家平台的规则整理简化上架流程与投稿资料包。

v1.1.0 新增内置机器人 **「墨寻 · 资源官」**：联网检索官方免费大模型额度入口、API Key 申请入口与 GitHub 开源工具。

- 安装包：见 [Releases](https://github.com/hqc123570-png/mozhang-novel-studio/releases)，或直接下载仓库内 [`release/mozhang-novel-studio-v1.1.0.apk`](release/mozhang-novel-studio-v1.1.0.apk)
- 示例大纲图：![雾港来信分章大纲](docs/outline-paper.png)
- 包名：`com.mozhang.novel`；版本：`1.1.0`（versionCode 2）；系统要求：Android 8.0+（minSdk 26，targetSdk 34）

## 核心功能

| 模块 | 说明 |
| --- | --- |
| 创作 | 标题、主要内容、目标读者 + 6 种作品类型（都市奇幻 / 悬疑推理 / 古代言情 / 科幻末日 / 现实成长 / 玄幻修仙）+ 6 / 10 / 12 章 + 每章 800 / 1200 / 1600 字 |
| 作品工作台 | 正文、简介与标签、大纲图、写作思路四个页签；支持复制、选择目标平台、导出 Word 与 PNG |
| 大纲图 | 原生绘图生成 1080×1440 竖版长图，内置「宣纸墨韵 / 暮色胶片 / 青岚书页」三套主题 |
| 写作思路 | 与正文分开的独立 Word：创作定位、读者策略、结构节奏、人物小传、伏笔表、章节规划、文风规范等 |
| 书架 | 本机保存已生成作品，支持打开、导出、去投稿、删除 |
| 上架 | 6 家平台简化上架 / 签约流程、材料清单、避坑提示、官方入口与来源；按当前作品导出平台版简介、标签与投稿资料包 Word |
| 资源（v1.1.0 新增） | 内置机器人「墨寻 · 资源官」：官方免费额度导航、公开网页检索、GitHub 开源项目搜索、Base URL 复制 |
| 我的 | 离线 / 云端引擎切换、OpenAI 兼容接口测试、清除 Key、快捷导出、教程与隐私说明 |

## 内置机器人「墨寻 · 资源官」

入口：底部 **资源** 页签，或首页「墨寻 · 资源官（内置机器人）」卡片。

### 它能做什么

1. **官方免费额度 / API Key 申请入口**：内置 8 家平台的官方链接、免费额度说明、申请 Key 入口与 OpenAI 兼容 Base URL，一键打开浏览器或复制 Base URL：
   - 国内：硅基流动 SiliconFlow、智谱 BigModel、阿里云百炼、火山方舟
   - 海外：Groq Cloud、Google AI Studio、OpenRouter、GitHub Models
2. **公开网页实时检索**：根据提问检索额度盘点、申请教程与避坑说明（夸克搜索 → 神马搜索 → Bing RSS 逐级兜底，无需搜索 API Key）。
3. **GitHub 开源项目搜索**：调用 GitHub 公开 Search API，按 Star 排序返回相关仓库；触发未登录限流或断网时自动展示内置精选仓库（免费 LLM 资源清单、中文小说写作 Agent、Markdown 编辑器等）。
4. **安全与隐私**：
   - **不抓取、不保存、不共享、不内置任何人的 API Key**；只引导用户到官方控制台用本人账号申请；
   - 输入中检测到 `sk-`、`gsk_`、`ghp_`、`AIza` 等疑似密钥时，本地直接拦截，不发送给任何搜索服务，也不进入对话记录；
   - 对搜索结果做密钥脱敏，并过滤“白嫖 / 公益站 / 破解 / 中转站 / 代领 / 共享 Key”等来源不明的 Key 获取页面；
   - 对话与最近一次结果仅保存在进程内，不落盘；
   - 额度、活动、限流与项目许可证均以原站实时页面为准（官方入口核对时间：2026 年 12 月）。

> 说明：机器人提供的是**官方免费额度导航与申请入口**，不是“免费 Key 抓取器”。使用来源不明的共享或泄露 Key 可能导致账号封禁、数据泄露或额外扣费，请勿尝试。

## 示例作品《雾港来信》

由 App 同款离线引擎与导出模块生成：都市奇幻，6 章、约 7200 字，9 节写作思路，6 条分章大纲，8 个标签。

- [`examples/雾港来信-小说正文.docx`](examples/雾港来信-小说正文.docx) — 封面、动态目录、分章正文
- [`examples/雾港来信-写作思路.docx`](examples/雾港来信-写作思路.docx) — 与正文分开的写作思路
- [`examples/雾港来信-作品资料与六平台上架流程.docx`](examples/雾港来信-作品资料与六平台上架流程.docx) — 作品信息卡、简介、类型、标签、大纲速览与六平台流程
- [`docs/outline-paper.png`](docs/outline-paper.png) — 宣纸墨韵主题大纲图（三套主题均在 App 内可导出）

## 安装与使用

1. 下载 `release/mozhang-novel-studio-v1.1.0.apk` 并发送到安卓手机安装（允许“未知来源应用”）；APK 使用发布密钥签名，已通过 v2 / v3 签名校验。
2. 打开 App，在「创作」页填写标题、主要内容、目标读者，选择类型、章节数与每章字数，点击“开始创作”。
3. 进入作品工作台：查看正文 / 简介与标签 / 大纲图 / 写作思路，按需导出两份 Word 与大纲 PNG。
4. 到「资源」页向墨寻提问，找免费额度、Key 申请入口或 GitHub 开源工具；到「上架」页选平台，导出对应投稿资料包。

### 两种生成引擎

- **离线引擎（默认，免联网）**：按题材模板、关键词与随机种子生成结构完整的小说草稿、简介、标签、大纲图与写作思路；同一输入可复现，文字偏模板化，适合离线演示与搭框架。
- **云端引擎（可选）**：在「我的」中配置任意 OpenAI 兼容接口的 Base URL、API Key 与模型名，点击“测试连接”后使用。Key 只保存在本机应用私有存储中。你可以把「资源官」中复制的 Base URL 直接用于此处。

### 导出位置

- Android 10+：`下载/墨章小说` 文件夹，同时弹出系统分享面板。
- Android 8–9：应用专属目录 `Android/data/com.mozhang.novel/files/exports`，通过导出完成弹窗分享或发送。
- 文件名：`书名-小说正文.docx`、`书名-写作思路.docx`、`书名-分章大纲.png`、`书名-平台名-投稿资料包.docx`。

## 构建

环境：JDK 17、Android SDK Platform 34、Build-Tools 34.0.0。

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew --no-daemon :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release-unsigned.apk
```

签名示例（仓库不包含发布签名密钥）：

```bash
zipalign -f -p 4 app-release-unsigned.apk app-aligned.apk
apksigner sign --ks your-release.jks --ks-key-alias yourAlias \
  --ks-pass pass:YOUR_PASSWORD --key-pass pass:YOUR_PASSWORD \
  --out mozhang-novel-studio-v1.1.0.apk app-aligned.apk
```

GitHub Actions 工作流 `.github/workflows/android-release.yml` 会在推送到 `main` 时校验构建，并在 `v1.1.0` Release 不存在时创建 Release、上传已签名 APK（`release/mozhang-novel-studio-v1.1.0.apk`）。

## 项目结构

```text
app/src/main/java/com/mozhang/novel/
├── MainActivity.java              # 单 Activity + 5 个底部页签
├── HomeFragment.java              # 创作台
├── GenerationFragment.java        # 生成进度与取消 / 重试
├── WorkDetailFragment.java        # 作品工作台（四页签）
├── LibraryFragment.java           # 书架
├── ResourcesFragment.java         # 资源页：墨寻 · 资源官对话界面
├── ResourceBot.java               # 资源官核心：官方入口 / 网页搜索 / GitHub 搜索 / 密钥拦截
├── PlatformsFragment.java         # 六平台入口
├── PlatformDetailFragment.java    # 单平台流程与投稿资料包
├── PlatformGuides.java            # 六平台流程与资料包生成
├── SettingsFragment.java          # 引擎设置、教程、关于
├── LocalEngine.java               # 离线生成引擎
├── CloudEngine.java               # OpenAI 兼容云端引擎
├── SampleNovel.java               # 示例《雾港来信》
├── DocxExporter.java              # 原生 DOCX 导出
├── OutlineImageRenderer.java      # 大纲 PNG 渲染
└── ...
```

## 数据来源与免责声明

- 平台上架 / 签约流程来自各平台官方作家专区、帮助中心等公开页面，核对时间 **2026 年 12 月**；政策会调整，所有门槛、审核时效与字段要求以官方作者后台最新页面为准。
- 资源官网页结果来自夸克搜索 / 神马搜索 / Bing RSS，仓库结果来自 GitHub Search API；额度、限流、活动与项目许可证以原站为准。
- AI 生成内容为创作草稿，发布前请人工润色、核对原创性，并遵守目标平台关于 AI 辅助创作的声明与审核要求。
- 本环境构建时未连接安卓真机或模拟器：APK 已通过编译、Android Lint、v2/v3 签名校验，资源官与导出逻辑通过 JVM 冒烟测试；真机兼容问题请提交 Issue。

## 许可

代码以 [MIT License](LICENSE) 开源。示例小说、平台流程整理文本与图片仅作学习与投稿准备参考，不代表任何平台官方。
