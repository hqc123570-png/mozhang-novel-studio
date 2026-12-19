package com.mozhang.novel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 云端大模型引擎：调用任意 OpenAI 兼容的 /chat/completions 接口。
 * 先让模型返回结构化创作方案，再逐章生成正文，避免一次输出过长被截断。
 */
public class CloudEngine {

    public void generate(NovelProject seed, EngineConfig cfg, GeneratorCallback cb) {
        try {
            if (!cfg.isValidCloud()) {
                cb.onError("云端模型配置不完整，请先填写接口地址、模型名称和 API Key。", true);
                return;
            }
            NovelProject p = new NovelProject();
            p.id = seed.id == null || seed.id.isEmpty() ? NovelProject.newId() : seed.id;
            p.title = seed.title == null ? "" : seed.title.trim();
            p.idea = seed.idea == null ? "" : seed.idea.trim();
            p.audience = seed.audience == null ? "" : seed.audience.trim();
            p.genre = seed.genre == null ? "" : seed.genre;
            p.chapterCount = seed.chapterCount <= 0 ? 6 : seed.chapterCount;
            p.wordsPerChapter = seed.wordsPerChapter <= 0 ? 1200 : seed.wordsPerChapter;
            p.createdAt = System.currentTimeMillis();
            p.updatedAt = p.createdAt;
            p.engine = "cloud";

            cb.onProgress(6, "连接云端模型", cfg.providerName + " · " + cfg.model);
            String planRaw = callWithRetry(cfg, buildPlanMessages(p), 4096, 0.7, 1);
            JSONObject plan = parseJsonObject(planRaw);

            p.logline = plan.optString("logline", "").trim();
            p.synopsis = plan.optString("synopsis", "").trim();
            JSONArray tags = plan.optJSONArray("tags");
            if (tags != null) {
                for (int i = 0; i < tags.length() && p.tags.size() < 8; i++) {
                    String t = tags.optString(i, "").trim();
                    if (!t.isEmpty()) p.tags.add(t);
                }
            }
            if (p.logline.isEmpty()) p.logline = p.title + "：" + p.idea;
            if (p.synopsis.isEmpty()) p.synopsis = p.idea;

            JSONArray outline = plan.optJSONArray("outline");
            if (outline == null || outline.length() < p.chapterCount) {
                throw new IllegalStateException("云端返回的大纲章节数不足，请重试");
            }
            for (int i = 0; i < p.chapterCount; i++) {
                JSONObject o = outline.optJSONObject(i);
                if (o == null) continue;
                NovelProject.ChapterOutline co = new NovelProject.ChapterOutline();
                String t = o.optString("title", "").trim();
                if (t.isEmpty()) t = "第" + (i + 1) + "章";
                co.title = t.startsWith("第") ? t : "第" + (i + 1) + "章 " + t;
                co.summary = o.optString("summary", "").trim();
                co.purpose = o.optString("purpose", "").trim();
                co.hook = o.optString("hook", "").trim();
                p.outline.add(co);
            }
            JSONArray wplan = plan.optJSONArray("writingPlan");
            if (wplan != null) {
                for (int i = 0; i < wplan.length(); i++) {
                    JSONObject s = wplan.optJSONObject(i);
                    if (s != null) {
                        String heading = s.optString("heading", "").trim();
                        String content = s.optString("content", "").trim();
                        if (!heading.isEmpty() && !content.isEmpty()) p.writingPlan.add(new NovelProject.PlanSection(heading, content));
                    }
                }
            }
            if (p.writingPlan.isEmpty()) {
                p.writingPlan.add(new NovelProject.PlanSection("一、核心命题", p.logline));
                p.writingPlan.add(new NovelProject.PlanSection("二、叙事策略", "以主角视角推进主线，每章设置明确目标、阻力与章末钩子。"));
                p.writingPlan.add(new NovelProject.PlanSection("三、AI 辅助创作说明", "本作由云端大模型根据用户设定生成，发布前请人工润色、核对原创性并遵守平台规范。"));
            } else {
                p.writingPlan.add(new NovelProject.PlanSection("附：AI 辅助创作说明", "本作由云端大模型（" + cfg.model + "）根据用户设定生成。正文与思路均为创作草稿，发布前请人工校对、润色，并遵守平台关于 AI 辅助创作的标注与内容规范。"));
            }
            cb.onProgress(24, "搭建大纲", "已生成 " + p.outline.size() + " 章分章大纲与写作思路");

            String previousEnding = "";
            for (int i = 0; i < p.outline.size(); i++) {
                int pct = 30 + (i + 1) * 60 / p.outline.size();
                cb.onProgress(pct, "撰写正文", "正在写第 " + (i + 1) + " 章：" + stripNo(p.outline.get(i).title));
                String raw = callWithRetry(cfg, buildChapterMessages(p, i, previousEnding), chapterTokens(p.wordsPerChapter), 0.85, 1);
                String cleaned = cleanChapter(raw);
                String title = p.outline.get(i).title;
                String content = cleaned;

                int nl = cleaned.indexOf('\n');
                if (nl > 0 && nl < 40) {
                    String first = cleaned.substring(0, nl).replace("#", "").trim();
                    if (first.matches("^第[0-9一二三四五六七八九十百零两]+章.*")) {
                        title = first;
                        content = cleaned.substring(nl + 1).trim();
                    }
                }
                p.chapters.add(makeChapter(i + 1, title, content));
                previousEnding = tail(content, 700);
            }

            cb.onProgress(96, "整理投稿资料", "正在整理简介、标签与上架资料");
            p.updatedAt = System.currentTimeMillis();
            cb.onProgress(100, "全部完成", "正文、写作思路、大纲图与平台投稿包均已就绪");
            cb.onSuccess(p);
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "未知错误" : e.getMessage();
            cb.onError("云端生成失败：" + msg, true);
        }
    }

    private static NovelProject.Chapter makeChapter(int index, String title, String content) {
        NovelProject.Chapter ch = new NovelProject.Chapter();
        ch.index = index;
        ch.title = title;
        ch.content = content;
        return ch;
    }

    private static String stripNo(String title) {
        if (title == null) return "";
        int idx = title.indexOf(' ');
        return idx >= 0 && idx < 8 ? title.substring(idx + 1) : title;
    }

    private static int chapterTokens(int words) {
        return Math.min(8192, Math.max(2048, words * 2 + 500));
    }

    private static String tail(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(s.length() - n);
    }

    private static String cleanChapter(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.startsWith("```")) {
            int firstLine = s.indexOf('\n');
            int lastFence = s.lastIndexOf("```");
            if (firstLine > 0 && lastFence > firstLine) s = s.substring(firstLine + 1, lastFence).trim();
        }
        return s.replace("\r\n", "\n").replaceAll("\\n{3,}", "\n\n").trim();
    }

    // ---------------------------------------------------------------------
    // Prompt
    // ---------------------------------------------------------------------

    private List<String[]> buildPlanMessages(NovelProject p) {
        String system = "你是一位资深中文网络小说编辑与主笔，擅长把一句灵感变成结构完整、人物鲜明、节奏抓人的故事。"
                + "请只输出一个合法 JSON 对象，不要使用 Markdown 代码块，不要写任何解释。所有内容必须原创、健康、具体，不影射现实人物与事件。";
        String user = "请根据以下设定，为一部中文小说制定完整创作方案：\n"
                + "【作品标题】" + p.title + "\n"
                + "【主要内容/灵感】" + p.idea + "\n"
                + "【目标读者】" + p.audience + "\n"
                + "【小说类型】" + p.genre + "\n"
                + "【章节数】" + p.chapterCount + " 章\n"
                + "【每章目标字数】约 " + p.wordsPerChapter + " 字\n\n"
                + "只输出如下结构的 JSON：\n"
                + "{\n"
                + "  \"logline\": \"一句话卖点，40-70字，包含主角、目标、阻力与代价\",\n"
                + "  \"synopsis\": \"作品简介，280-420字，写清主角、开端、核心冲突、反转与情感落点，不写省略号式的半截话\",\n"
                + "  \"tags\": [\"类型\", \"题材标签\", \"风格标签\", \"受众标签\" 共6-8个],\n"
                + "  \"outline\": [\n"
                + "    {\"title\": \"第1章 章节名\", \"summary\": \"80-120字，具体事件与转折\", \"purpose\": \"本章在结构/人物上的作用\", \"hook\": \"章末钩子\"}\n"
                + "  ],\n"
                + "  \"writingPlan\": [\n"
                + "    {\"heading\": \"一、核心命题\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"二、核心冲突与张力\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"三、人物弧光与小传\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"四、结构与节奏\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"五、叙事视角与语言风格\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"六、伏笔与回收\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"七、爽点、泪点与钩子设计\", \"content\": \"……\"},\n"
                + "    {\"heading\": \"八、续写与系列化方向\", \"content\": \"……\"}\n"
                + "  ]\n"
                + "}\n\n"
                + "硬性要求：outline 必须正好 " + p.chapterCount + " 项，按第1章到第" + p.chapterCount + "章顺序推进，形成完整起承转合；"
                + "writingPlan 的每个 content 要具体、可执行，总字数不少于 900 字。";
        return messages(system, user);
    }

    private List<String[]> buildChapterMessages(NovelProject p, int index, String previousEnding) {
        String system = "你是一位擅长中文类型小说的作者。请直接写小说正文：只输出章节标题行和正文，不要写大纲、说明、总结或 Markdown 标记。"
                + "文风具体、克制、有画面感，以场景、动作和对话推进，避免空泛抒情与重复套话。内容必须原创、健康。";
        StringBuilder outlineText = new StringBuilder();
        for (int i = 0; i < p.outline.size(); i++) {
            NovelProject.ChapterOutline o = p.outline.get(i);
            outlineText.append(i == index ? "→【当前章】" : "  ");
            outlineText.append(o.title).append("：").append(o.summary).append("\n");
        }
        NovelProject.ChapterOutline cur = p.outline.get(index);
        StringBuilder user = new StringBuilder();
        user.append("作品：《").append(p.title).append("》\n")
                .append("类型：").append(p.genre).append("｜目标读者：").append(p.audience).append("\n")
                .append("核心设定：").append(p.idea).append("\n")
                .append("一句话卖点：").append(p.logline).append("\n")
                .append("作品简介：").append(p.synopsis).append("\n\n")
                .append("【全书大纲】\n").append(outlineText).append("\n")
                .append("【本次任务】写 ").append(cur.title).append("\n")
                .append("本章梗概：").append(cur.summary).append("\n")
                .append("本章作用：").append(cur.purpose).append("\n")
                .append("章末钩子：").append(cur.hook).append("\n");
        if (!previousEnding.isEmpty()) {
            user.append("\n【上一章结尾（只用于衔接，不要重复）】\n……").append(previousEnding).append("\n");
        }
        user.append("\n要求：\n")
                .append("1. 第一行只写章节标题，格式为“").append(cur.title).append("”；从第二行开始写正文。\n")
                .append("2. 正文约 ").append(p.wordsPerChapter).append(" 字，允许上下浮动 15%，段落之间空行，不要写“字数统计”等元信息。\n")
                .append("3. 开篇 200 字内进入具体场景或冲突；中段至少一次信息推进或关系变化；结尾落在钩子上。\n")
                .append("4. 人物名称、设定与前文保持一致，不要临时改变规则，不要跳出故事议论。\n")
                .append("5. 这是第 ").append(index + 1).append(" / ").append(p.chapterCount).append(" 章。");
        return messages(system, user.toString());
    }

    private List<String[]> messages(String system, String user) {
        List<String[]> list = new ArrayList<>();
        list.add(new String[]{"system", system});
        list.add(new String[]{"user", user});
        return list;
    }

    // ---------------------------------------------------------------------
    // HTTP / JSON
    // ---------------------------------------------------------------------

    public String testConnection(EngineConfig cfg) throws Exception {
        if (!cfg.isValidCloud()) throw new IllegalArgumentException("请先填写完整的接口地址、模型和 API Key");
        List<String[]> msgs = messages("你是一个连接测试助手。", "请只回复四个字：连接成功");
        return callChat(cfg, msgs, 16, 0.0);
    }

    private String callWithRetry(EngineConfig cfg, List<String[]> msgs, int maxTokens, double temp, int retries) throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt <= retries; attempt++) {
            try {
                return callChat(cfg, msgs, maxTokens, temp);
            } catch (Exception e) {
                last = e;
                if (attempt < retries) {
                    try {
                        Thread.sleep(900);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
        throw last == null ? new IllegalStateException("请求失败") : last;
    }

    private String callChat(EngineConfig cfg, List<String[]> msgs, int maxTokens, double temperature) throws Exception {
        URL url = new URL(cfg.endpoint());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(240000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + cfg.apiKey.trim());

        JSONObject body = new JSONObject();
        JSONArray arr = new JSONArray();
        for (String[] m : msgs) {
            JSONObject mo = new JSONObject();
            mo.put("role", m[0]);
            mo.put("content", m[1]);
            arr.put(mo);
        }
        body.put("model", cfg.model.trim());
        body.put("messages", arr);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("stream", false);

        byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload);
        }

        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
        }
        conn.disconnect();
        String text = sb.toString();
        if (code < 200 || code >= 300) {
            String detail = "";
            try {
                JSONObject err = new JSONObject(text);
                JSONObject e = err.optJSONObject("error");
                detail = e != null ? e.optString("message") : err.optString("message");
            } catch (Exception ignored) {
            }
            if (detail == null || detail.isEmpty()) detail = text.length() > 160 ? text.substring(0, 160) : text;
            if (code == 401) throw new IllegalStateException("API Key 无效或已过期（401）");
            if (code == 404) throw new IllegalStateException("接口地址或模型名称不正确（404），请检查 Base URL 是否需要包含 /v1");
            if (code == 429) throw new IllegalStateException("请求过于频繁或额度不足（429）");
            throw new IllegalStateException("接口返回 " + code + "：" + detail);
        }
        JSONObject resp = new JSONObject(text);
        JSONArray choices = resp.optJSONArray("choices");
        if (choices == null || choices.length() == 0) throw new IllegalStateException("接口未返回 choices");
        JSONObject choice = choices.optJSONObject(0);
        JSONObject message = choice == null ? null : choice.optJSONObject("message");
        String content = message == null ? "" : message.optString("content", "");
        if (content == null || content.trim().isEmpty()) throw new IllegalStateException("模型返回了空内容");
        return content.trim();
    }

    private JSONObject parseJsonObject(String raw) throws Exception {
        String s = raw == null ? "" : raw.trim();
        if (s.startsWith("```")) {
            int firstNl = s.indexOf('\n');
            int lastFence = s.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) s = s.substring(firstNl + 1, lastFence).trim();
        }
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start >= 0 && end > start) s = s.substring(start, end + 1);
        return new JSONObject(s);
    }
}