package com.mozhang.novel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 墨寻 · 内置资源官：不依赖任何密钥的公开检索机器人。
 *
 * 能力：
 * 1) 汇总主流大模型平台的官方免费额度 / API Key 申请入口（只放官方链接，方便用户自己申请）；
 * 2) 用 360 搜索公开网页结果，Bing RSS 兜底；
 * 3) 用 GitHub 公开 Search API 搜索开源项目；
 * 4) 自动清洗疑似 API Key / Token，绝不抓取、保存、内置或转发任何人的密钥。
 *
 * 该类不依赖 Android API，可在 JVM 上直接做冒烟测试。
 */
public final class ResourceBot {
    public static final String VERIFIED = "2026 年 12 月";
    public static final String SAFE_NOTE = "只汇总官方入口与公开检索结果，不抓取、不共享、不内置任何人的 API Key；请到官方控制台自行申请，额度、限流与许可证以原站为准。";

    private static final int CONNECT_TIMEOUT_MS = 9000;
    private static final int READ_TIMEOUT_MS = 13000;
    private static final String UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36 MozhangResourceBot/1.1";
    private static final String GH_UA = "MozhangResourceBot/1.1 (+https://github.com/hqc123570-png/mozhang-novel-studio)";

    private static final Pattern[] SECRET_PATTERNS = new Pattern[]{
            Pattern.compile("(?i)\\bsk-(?:proj-|ant-)?[A-Za-z0-9_\\-]{12,}"),
            Pattern.compile("(?i)\\b(?:gsk_|ghp_|gho_|ghs_|ghu_|github_pat_|xox[baprs]-)[A-Za-z0-9_\\-]{10,}"),
            Pattern.compile("\\bAIza[0-9A-Za-z_\\-]{20,}"),
            Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b"),
            Pattern.compile("(?i)\\b(?:api[_-]?key|apikey|access[_-]?token|secret[_-]?key)\\s*[:=]\\s*[\"']?[A-Za-z0-9_\\-]{12,}")
    };

    private ResourceBot() {
    }

    /** 官方平台入口（人工核对日期见 VERIFIED）。 */
    public static final class Provider {
        public final String key, name, aliases, region, freeHint, applyUrl, consoleUrl, baseUrl, badge, accentHex;

        Provider(String key, String name, String aliases, String region, String freeHint,
                 String applyUrl, String consoleUrl, String baseUrl, String badge, String accentHex) {
            this.key = key;
            this.name = name;
            this.aliases = aliases;
            this.region = region;
            this.freeHint = freeHint;
            this.applyUrl = applyUrl;
            this.consoleUrl = consoleUrl;
            this.baseUrl = baseUrl;
            this.badge = badge;
            this.accentHex = accentHex;
        }
    }

    /** 一条网页或 GitHub 结果。 */
    public static final class Item {
        public String title = "";
        public String url = "";
        public String snippet = "";
        public String meta = "";
        public String host = "";
        public boolean github = false;
    }

    /** 一次检索的完整回复。 */
    public static final class Reply {
        public String query = "";
        public String summary = "";
        public String safetyNote = "";
        public String webError = "";
        public String githubError = "";
        public boolean quotaIntent = false;
        public boolean githubIntent = false;
        public boolean secretDetected = false;
        public long fetchedAt = 0L;
        public final List<Provider> providers = new ArrayList<>();
        public final List<Item> web = new ArrayList<>();
        public final List<Item> repos = new ArrayList<>();

        public int totalCount() {
            return providers.size() + web.size() + repos.size();
        }
    }

    private static final Provider[] PROVIDERS = new Provider[]{
            new Provider(
                    "siliconflow", "硅基流动 SiliconFlow", "硅基流动,siliconflow,硅基",
                    "国内",
                    "注册新用户通常可领代金券或赠送额度，模型广场有部分免费模型；实名认证、赠送金额与免费模型范围以控制台实时显示为准。",
                    "https://cloud.siliconflow.cn/account/ak",
                    "https://cloud.siliconflow.cn/",
                    "https://api.siliconflow.cn/v1",
                    "硅", "#2F6B62"),
            new Provider(
                    "bigmodel", "智谱 BigModel", "智谱,bigmodel,glm,chatglm",
                    "国内",
                    "新用户完成实名认证通常可领体验额度，部分 Flash 模型有免费档；活动金额、有效期与免费模型范围以官网为准。",
                    "https://open.bigmodel.cn/usercenter/apikeys",
                    "https://open.bigmodel.cn/",
                    "https://open.bigmodel.cn/api/paas/v4",
                    "智", "#C0583E"),
            new Provider(
                    "dashscope", "阿里云百炼", "百炼,阿里云,通义,dashscope,qwen",
                    "国内",
                    "新用户通常可领各模型的免费体验额度，需开通百炼并完成实名认证；额度、有效期与可调用模型以百炼控制台为准。",
                    "https://bailian.console.aliyun.com/",
                    "https://bailian.console.aliyun.com/",
                    "https://dashscope.aliyuncs.com/compatible-mode/v1",
                    "炼", "#C49754"),
            new Provider(
                    "ark", "火山方舟", "火山,方舟,豆包,volc,volces,ark",
                    "国内",
                    "新用户通常有各模型的免费体验 Token，需在方舟控制台开通服务并创建 API Key；赠送模型、Token 数与有效期以控制台为准。",
                    "https://console.volcengine.com/ark",
                    "https://console.volcengine.com/ark",
                    "https://ark.cn-beijing.volces.com/api/v3",
                    "火", "#3C6E9F"),
            new Provider(
                    "groq", "Groq Cloud", "groq,groqcloud",
                    "海外",
                    "Free Plan 无需绑卡，按模型限流（每分钟请求数与每日请求数）；具体限额以控制台 Settings → Limits 实时显示为准。",
                    "https://console.groq.com/keys",
                    "https://console.groq.com/",
                    "https://api.groq.com/openai/v1",
                    "G", "#D9622B"),
            new Provider(
                    "google", "Google AI Studio", "google,gemini,谷歌,gemma,aistudio",
                    "海外",
                    "Gemini API 提供免费档，受地区、项目和模型限流影响；免费额度与可用模型以 AI Studio 页面当前显示为准。",
                    "https://aistudio.google.com/app/apikey",
                    "https://aistudio.google.com/",
                    "https://generativelanguage.googleapis.com/v1beta/openai/",
                    "A", "#3B78D8"),
            new Provider(
                    "openrouter", "OpenRouter", "openrouter,开放路由",
                    "海外",
                    "提供带 :free 后缀的免费模型，免费账号有每分钟 / 每日请求上限；免费模型清单与限制以官网实时页面为准。",
                    "https://openrouter.ai/settings/keys",
                    "https://openrouter.ai/",
                    "https://openrouter.ai/api/v1",
                    "O", "#5B5BD6"),
            new Provider(
                    "github", "GitHub Models", "github models,github模型,github",
                    "海外",
                    "用 GitHub 账号生成 Personal Access Token 即可限流试用部分模型；可用模型、权限范围与限额以 GitHub Models 页面为准。",
                    "https://github.com/settings/tokens",
                    "https://github.com/marketplace/models",
                    "https://models.github.ai/inference",
                    "GH", "#24292F")
    };

    public static List<Provider> providers() {
        return new ArrayList<>(Arrays.asList(PROVIDERS));
    }

    /** 检测文本中是否包含疑似密钥（用于阻止把 Key 发给检索接口或存进历史）。 */
    public static boolean containsSecret(String text) {
        if (text == null || text.isEmpty()) return false;
        for (Pattern p : SECRET_PATTERNS) {
            if (p.matcher(text).find()) return true;
        }
        return false;
    }

    /** 清洗疑似 API Key / Token，避免被渲染、保存或带到第三方搜索。 */
    public static String sanitize(String text) {
        if (text == null) return "";
        String s = text;
        for (Pattern p : SECRET_PATTERNS) {
            s = p.matcher(s).replaceAll("[疑似密钥已过滤]");
        }
        return s;
    }

    public static boolean isQuotaQuery(String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT);
        String[] keys = {"额度", "免费", "api key", "apikey", "api_key", "密钥", "key", "token",
                "白嫖", "试用", "free tier", "free api", "免费模型", "免费额度", "限流"};
        for (String k : keys) {
            if (q.contains(k)) return true;
        }
        return false;
    }

    public static boolean isGithubQuery(String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT);
        String[] keys = {"github", "开源", "仓库", "项目", "插件", "工具", "源码", "框架", "library", "repo", "sdk"};
        for (String k : keys) {
            if (q.contains(k)) return true;
        }
        return isQuotaQuery(query);
    }

    /** 把中文需求映射成更容易被 GitHub 搜到的英文关键词。 */
    static String buildGithubQuery(String query) {
        String q = query == null ? "" : query.trim();
        String low = q.toLowerCase(Locale.ROOT);
        if (isQuotaQuery(q)) return "free llm api resources";
        boolean zh = q.matches(".*[\\u4e00-\\u9fa5].*");
        if (zh) {
            // 小说 / 网文类需求优先用高星中文写作项目集中的检索词，避免被无关的 android/tool 词带偏。
            if (q.contains("小说") || q.contains("网文") || q.contains("故事") || q.contains("写作")) {
                if (q.contains("大纲")) return "novel writing outline";
                if (q.contains("编辑器") || q.contains("markdown")) return "novel writing editor";
                return "novel writing";
            }
            StringBuilder en = new StringBuilder();
            if (q.contains("大纲")) en.append("outline generator ");
            if (q.contains("漫画") || q.contains("漫剧")) en.append("comic ");
            if (q.contains("配音") || q.contains("语音") || q.contains("tts")) en.append("tts ");
            if (q.contains("编辑器") || q.contains("markdown")) en.append("markdown editor ");
            if (q.contains("word") || q.contains("docx") || q.contains("文档")) en.append("docx ");
            if (q.contains("大模型") || q.contains("llm") || q.contains("ai") || q.contains("人工智能")) en.append("llm ");
            if (q.contains("安卓") || q.contains("android") || q.contains("手机")) en.append("android ");
            if (q.contains("免费")) en.append("free ");
            if (q.contains("工具") || q.contains("插件") || q.contains("开源")) en.append("open source ");
            if (q.contains("爬虫") || q.contains("搜索")) en.append("search ");
            String mapped = en.toString().trim();
            if (mapped.length() > 0 && !mapped.equals("open source")) return mapped;
        }
        String cleaned = q.replaceAll("(?i)github", " ").replaceAll("帮我找|帮我搜|有没有|推荐|开源项目|项目|工具", " ").replaceAll("\\s+", " ").trim();
        if (cleaned.isEmpty()) cleaned = q;
        return cleaned.length() > 80 ? cleaned.substring(0, 80) : cleaned;
    }

    /** 同步执行一次检索（必须在工作线程调用）。 */
    public static Reply ask(String rawQuery) {
        Reply r = new Reply();
        String raw = rawQuery == null ? "" : rawQuery.trim();
        if (raw.length() > 160) raw = raw.substring(0, 160);
        r.secretDetected = containsSecret(raw);
        String q = sanitize(raw);
        r.query = q;
        r.quotaIntent = isQuotaQuery(raw) || isQuotaQuery(q);
        r.githubIntent = isGithubQuery(raw) || isGithubQuery(q);
        r.fetchedAt = System.currentTimeMillis();

        if (r.secretDetected) {
            r.safetyNote = "检测到疑似 API Key / Token，已从检索词中移除。请不要把密钥粘贴到聊天、截图或公开仓库；如已泄露，请立刻到对应平台控制台作废并重建。";
        }

        if (r.quotaIntent) {
            List<Provider> all = providers();
            List<Provider> matched = new ArrayList<>();
            String low = q.toLowerCase(Locale.ROOT);
            for (Provider p : all) {
                String[] aliases = p.aliases.split(",");
                for (String a : aliases) {
                    if (!a.trim().isEmpty() && low.contains(a.trim().toLowerCase(Locale.ROOT))) {
                        matched.add(p);
                        break;
                    }
                }
            }
            r.providers.addAll(matched.isEmpty() ? all : matched);
            r.summary = "已整理 " + r.providers.size() + " 个官方免费额度 / API Key 申请入口，并同步检索公开网页与 GitHub 上的免费额度清单。请用本人账号在官方控制台申请 Key，不要使用来源不明的共享 Key。";
        } else {
            r.summary = "已根据你的问题检索公开网页与 GitHub 仓库；结果来自实时搜索，请自行核对来源、许可证与项目安全性。";
        }

        String webQuery = sanitize(buildWebQuery(q));
        try {
            r.web.addAll(webSearch(webQuery, 5));
        } catch (Exception e) {
            r.webError = shortError(e);
        }

        String ghQuery = sanitize(buildGithubQuery(q));
        try {
            r.repos.addAll(searchGithub(ghQuery, r.quotaIntent ? 5 : 6));
        } catch (Exception e) {
            r.githubError = shortError(e);
        }
        if (r.repos.isEmpty()) {
            List<Item> curated = curatedGithub(raw + " " + q);
            if (!curated.isEmpty()) {
                r.repos.addAll(curated);
                r.githubError = (r.githubError.isEmpty() ? "GitHub 实时搜索暂不可用" : "实时 GitHub 搜索受限：" + r.githubError)
                        + "；已展示内置精选开源项目，点击可前往仓库查看最新信息。";
            }
        }
        return r;
    }

    /** 实时 GitHub 搜索受限或离线时的内置精选仓库（只存路径与固定简介，不缓存在线数据）。 */
    static List<Item> curatedGithub(String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT);
        List<Item> out = new ArrayList<>();
        boolean quota = q.contains("免费") || q.contains("额度") || q.contains("key") || q.contains("token") || q.contains("llm") || q.contains("api");
        boolean novel = q.contains("小说") || q.contains("网文") || q.contains("写作") || q.contains("novel") || q.contains("story");
        boolean editor = q.contains("markdown") || q.contains("编辑器") || q.contains("editor");
        if (quota) {
            out.add(curated("CelaDaniel/free-ai-resources-x", "免费 AI 工具、API、数据集与学习资源合集。"));
            out.add(curated("jtig37/free-llm-api-resources", "可通过 API 访问的免费 LLM 推理资源清单。"));
            out.add(curated("abbosaliboev/free-ai-bible", "面向开发者的免费 AI API 与工具目录。"));
            out.add(curated("CYBIRD-D/FREE-LLM-API-Provider", "免费 LLM API 平台汇总，包含国内平台。"));
        }
        if (novel) {
            out.add(curated("zenstory-ai/oh-story-claudecode", "网文写作 Agent 技能包：扫榜、拆文、大纲细纲、伏笔追踪与封面生成。"));
            out.add(curated("PenglongHuang/chinese-novelist-skill", "AI 写小说技能：从零生成 10–50 章完整中文小说。"));
            out.add(curated("ExplosiveCoderflome/AI-Novel-Writing-Assistant", "面向长篇小说创作的 AI Native 开源系统，含世界观与整本生产工作流。"));
            out.add(curated("EthanYoQ/Pagekin", "免费开源 AI 小说写作软件，适合长篇小说与网文写作。"));
        }
        if (editor) {
            out.add(curated("gsantner/markor", "Android 上的文本 / Markdown 编辑器。"));
            out.add(curated("zhitongblog/solomd", "本地优先的 Markdown 编辑器，可连接大模型。"));
            out.add(curated("qinci/MarkdownEditors", "Android Markdown 编辑器。"));
        }
        // 去重并限量
        List<Item> dedup = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Item it : out) {
            if (seen.add(it.url)) dedup.add(it);
            if (dedup.size() >= 6) break;
        }
        return dedup;
    }

    private static Item curated(String fullName, String desc) {
        Item it = new Item();
        it.github = true;
        it.title = fullName;
        it.url = "https://github.com/" + fullName;
        it.snippet = desc;
        it.meta = "内置精选 · 点击打开仓库";
        it.host = "github.com";
        return it;
    }

    static String buildWebQuery(String q) {
        if (isQuotaQuery(q) && !q.contains("官方") && !q.toLowerCase(Locale.ROOT).contains("official")) {
            return q + " 官方 免费额度";
        }
        return q;
    }

    private static String shortError(Exception e) {
        String m = e.getMessage();
        if (m == null || m.trim().isEmpty()) m = e.getClass().getSimpleName();
        m = sanitize(m);
        return m.length() > 80 ? m.substring(0, 80) + "…" : m;
    }

    /** 网页搜索：夸克搜索 → 神马搜索 → Bing RSS 逐级兜底，全部无需 API Key。 */
    public static List<Item> webSearch(String query, int limit) {
        List<Item> out = new ArrayList<>();
        String enc;
        try {
            enc = URLEncoder.encode(query, "UTF-8");
        } catch (Exception e) {
            enc = query;
        }
        String[] engines = new String[]{
                "https://quark.sm.cn/s?q=" + enc,
                "https://m.sm.cn/s?q=" + enc
        };
        for (String url : engines) {
            try {
                String html = httpGet(url, UA, "zh-CN,zh;q=0.9", "https://quark.sm.cn/", 900000);
                List<Item> parsed = parseQuarkResults(html, limit + 4);
                for (Item it : parsed) {
                    if (isRiskyKeyResult(it)) continue;
                    out.add(it);
                    if (out.size() >= limit) return out;
                }
                if (!out.isEmpty()) return out;
            } catch (Exception ignored) {
            }
        }
        try {
            String url = "https://www.bing.com/search?format=rss&q=" + enc;
            String xml = httpGet(url, UA, "zh-CN,zh;q=0.9", null, 160000);
            for (Item it : parseBingRss(xml, Math.min(limit, 4))) {
                if (!isRiskyKeyResult(it)) out.add(it);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** 过滤“共享/白嫖/破解/中转站/代领”等来源不明的 Key 获取页面，只保留正规检索结果。 */
    static boolean isRiskyKeyResult(Item it) {
        String s = (it.title + " " + it.snippet).toLowerCase(Locale.ROOT);
        String[] bad = {"白嫖", "公益站", "破解", "中转站", "代领", "免申请", "共享 key", "共享key",
                "免费领取key", "免费领取 key", "免费gpt key", "免费 gpt key", "key池", "key 池"};
        for (String b : bad) {
            if (s.contains(b)) return true;
        }
        return false;
    }

    /** 解析夸克 / 神马移动搜索页面（两者共用 qk-* 前端结构）。 */
    static List<Item> parseQuarkResults(String html, int limit) {
        List<Item> out = new ArrayList<>();
        if (html == null || html.isEmpty()) return out;
        Pattern titlePat = Pattern.compile("<div class=\"qk-title-content\">\\s*<a href=\"(https?://[^\"]+)\"[^>]*>.*?<div class=\"qk-title-text[^\"]*\">(.*?)</div>", Pattern.DOTALL);
        Pattern paraPat = Pattern.compile("<div class=\"qk-paragraph-text\">(.*?)</div>", Pattern.DOTALL);
        Set<String> seen = new LinkedHashSet<>();
        Matcher m = titlePat.matcher(html);
        while (m.find() && out.size() < limit) {
            String url = decodeHtml(m.group(1)).replace(":443/", "/").trim();
            if (!url.startsWith("http://") && !url.startsWith("https://")) continue;
            String title = cleanText(m.group(2));
            if (title.length() < 4) continue;
            if (!seen.add(url)) continue;
            String after = html.substring(m.end(), Math.min(html.length(), m.end() + 7000));
            Matcher pm = paraPat.matcher(after);
            String snippet = pm.find() ? cleanText(pm.group(1)) : "";
            if (snippet.length() > 170) snippet = snippet.substring(0, 170) + "…";
            Item it = new Item();
            it.title = sanitize(title);
            it.url = url;
            it.snippet = sanitize(snippet);
            it.host = hostOf(url);
            out.add(it);
        }
        return out;
    }

    static List<Item> parseBingRss(String xml, int limit) {
        List<Item> out = new ArrayList<>();
        if (xml == null || xml.isEmpty()) return out;
        Pattern itemPat = Pattern.compile("<item>(.*?)</item>", Pattern.DOTALL);
        Pattern titlePat = Pattern.compile("<title>(.*?)</title>", Pattern.DOTALL);
        Pattern linkPat = Pattern.compile("<link>(.*?)</link>", Pattern.DOTALL);
        Pattern descPat = Pattern.compile("<description>(.*?)</description>", Pattern.DOTALL);
        Matcher m = itemPat.matcher(xml);
        Set<String> seen = new LinkedHashSet<>();
        while (m.find() && out.size() < limit) {
            String c = m.group(1);
            Matcher tm = titlePat.matcher(c);
            Matcher lm = linkPat.matcher(c);
            Matcher dm = descPat.matcher(c);
            if (!tm.find() || !lm.find()) continue;
            String url = decodeHtml(lm.group(1)).trim();
            if (!url.startsWith("http://") && !url.startsWith("https://")) continue;
            if (!seen.add(url)) continue;
            String title = cleanText(tm.group(1));
            String desc = dm.find() ? cleanText(dm.group(1)) : "";
            if (desc.length() > 170) desc = desc.substring(0, 170) + "…";
            Item it = new Item();
            it.title = sanitize(title);
            it.url = url;
            it.snippet = sanitize(desc);
            it.host = hostOf(url);
            out.add(it);
        }
        return out;
    }

    /** GitHub 公开 Search API（无需登录；未认证有每小时 10 次搜索限额）。 */
    public static List<Item> searchGithub(String query, int limit) {
        List<Item> out = new ArrayList<>();
        try {
            int perPage = Math.max(1, Math.min(limit, 10));
            String url = "https://api.github.com/search/repositories?q=" + URLEncoder.encode(query, "UTF-8")
                    + "&sort=stars&order=desc&per_page=" + perPage;
            String json = httpGet(url, GH_UA, "application/json",
                    null, 400000, new String[]{"Accept", "application/vnd.github+json", "X-GitHub-Api-Version", "2022-11-28"});
            JSONObject root = new JSONObject(json);
            JSONArray items = root.optJSONArray("items");
            if (items == null) return out;
            for (int i = 0; i < items.length() && out.size() < limit; i++) {
                JSONObject o = items.optJSONObject(i);
                if (o == null) continue;
                String full = o.optString("full_name", "").trim();
                String htmlUrl = o.optString("html_url", "").trim();
                if (full.isEmpty() || !htmlUrl.startsWith("https://")) continue;
                Item it = new Item();
                it.github = true;
                it.title = sanitize(full);
                it.url = htmlUrl;
                it.snippet = sanitize(truncate(cleanText(o.optString("description", "")), 150));
                if (it.snippet.isEmpty()) it.snippet = "（仓库暂无简介，点击打开查看 README）";
                int stars = o.optInt("stargazers_count", 0);
                String lang = o.optString("language", "");
                if ("null".equalsIgnoreCase(lang)) lang = "";
                String updated = o.optString("updated_at", "");
                if (updated.length() > 10) updated = updated.substring(0, 10);
                StringBuilder meta = new StringBuilder();
                meta.append("★ ").append(formatStars(stars));
                if (!lang.isEmpty()) meta.append("  ·  ").append(lang);
                if (!updated.isEmpty()) meta.append("  ·  更新 ").append(updated);
                it.meta = meta.toString();
                it.host = "github.com";
                out.add(it);
            }
        } catch (Exception e) {
            throw new IllegalStateException(shortError(e), e);
        }
        return out;
    }

    private static String formatStars(int n) {
        if (n >= 1000) {
            double d = n / 1000.0;
            return (d >= 10 ? String.format(Locale.ROOT, "%.0fk", d) : String.format(Locale.ROOT, "%.1fk", d));
        }
        return String.valueOf(n);
    }

    private static String httpGet(String urlStr, String ua, String lang, String referer, int maxBytes) throws IOException {
        return httpGet(urlStr, ua, lang, referer, maxBytes, null);
    }

    private static String httpGet(String urlStr, String ua, String lang, String referer, int maxBytes, String[] extraHeaders) throws IOException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", ua);
            conn.setRequestProperty("Accept-Language", lang);
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            if (referer != null) conn.setRequestProperty("Referer", referer);
            if (extraHeaders != null) {
                for (int i = 0; i + 1 < extraHeaders.length; i += 2) {
                    conn.setRequestProperty(extraHeaders[i], extraHeaders[i + 1]);
                }
            }
            int code = conn.getResponseCode();
            InputStream in = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) throw new IOException("HTTP " + code);
            String body;
            try (InputStream stream = in) {
                body = readLimited(stream, maxBytes);
            }
            if (code < 200 || code >= 300) {
                String hint = code == 403 ? "（可能触发访问频率限制）" : code == 429 ? "（请求过于频繁）" : "";
                throw new IOException("HTTP " + code + hint);
            }
            return body;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readLimited(InputStream in, int maxBytes) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = in.read(buf)) != -1) {
            int allow = maxBytes - total;
            if (allow <= 0) break;
            bos.write(buf, 0, Math.min(n, allow));
            total += n;
        }
        return bos.toString(StandardCharsets.UTF_8.name());
    }

    static String hostOf(String url) {
        try {
            String host = URI.create(url).getHost();
            if (host == null) return "";
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return "";
        }
    }

    static String cleanText(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?is)<script[^>]*>.*?</script>", " ")
                .replaceAll("(?is)<style[^>]*>.*?</style>", " ")
                .replaceAll("(?i)</?(?:em|b|strong|i|font|mark|span)(?:\\s[^>]*)?>", "")
                .replaceAll("(?s)<[^>]+>", " ");
        s = decodeHtml(s);
        return s.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
    }

    static String decodeHtml(String s) {
        if (s == null) return "";
        String r = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'");
        Matcher m = Pattern.compile("&#(x?)([0-9a-fA-F]+);").matcher(r);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            try {
                int cp = Integer.parseInt(m.group(2), m.group(1).equals("x") ? 16 : 10);
                if (cp > 0 && cp < 0x110000) m.appendReplacement(sb, Matcher.quoteReplacement(new String(Character.toChars(cp))));
            } catch (Exception ignored) {
            }
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}