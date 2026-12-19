package com.mozhang.novel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 一部小说的完整工程数据。所有字段都可以本地 JSON 持久化，也可由云端大模型返回后填充。
 */
public class NovelProject {
    public String id = "";
    public String title = "";
    public String idea = "";
    public String audience = "";
    public String genre = "都市奇幻";
    public String engine = "offline";
    public String logline = "";
    public String synopsis = "";
    public int chapterCount = 6;
    public int wordsPerChapter = 1200;
    public long createdAt = 0L;
    public long updatedAt = 0L;
    public List<String> tags = new ArrayList<>();
    public List<ChapterOutline> outline = new ArrayList<>();
    public List<Chapter> chapters = new ArrayList<>();
    public List<PlanSection> writingPlan = new ArrayList<>();

    public static class ChapterOutline {
        public String title = "";
        public String summary = "";
        public String purpose = "";
        public String hook = "";

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("title", title);
                o.put("summary", summary);
                o.put("purpose", purpose);
                o.put("hook", hook);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static ChapterOutline fromJson(JSONObject o) {
            ChapterOutline c = new ChapterOutline();
            c.title = o.optString("title");
            c.summary = o.optString("summary");
            c.purpose = o.optString("purpose");
            c.hook = o.optString("hook");
            return c;
        }
    }

    public static class Chapter {
        public int index = 1;
        public String title = "";
        public String content = "";

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("index", index);
                o.put("title", title);
                o.put("content", content);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static Chapter fromJson(JSONObject o) {
            Chapter c = new Chapter();
            c.index = o.optInt("index", 1);
            c.title = o.optString("title");
            c.content = o.optString("content");
            return c;
        }
    }

    public static class PlanSection {
        public String heading = "";
        public String content = "";

        public PlanSection() {
        }

        public PlanSection(String heading, String content) {
            this.heading = heading;
            this.content = content;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("heading", heading);
                o.put("content", content);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static PlanSection fromJson(JSONObject o) {
            return new PlanSection(o.optString("heading"), o.optString("content"));
        }
    }

    public int getWordCount() {
        int n = 0;
        for (Chapter c : chapters) {
            n += countChineseWords(c.content);
        }
        return n;
    }

    public static int countChineseWords(String s) {
        if (s == null) return 0;
        int count = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (!Character.isWhitespace(ch) && ch != '\n' && ch != '\r' && ch != '\t') {
                count++;
            }
        }
        return count;
    }

    public String getFullText() {
        StringBuilder sb = new StringBuilder();
        for (Chapter c : chapters) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append(c.title).append("\n\n").append(c.content == null ? "" : c.content.trim());
        }
        return sb.toString();
    }

    public String getTagsText() {
        StringBuilder sb = new StringBuilder();
        for (String t : tags) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(t);
        }
        return sb.toString();
    }

    public String getEngineLabel() {
        return "cloud".equals(engine) ? "云端大模型" : "离线灵感引擎";
    }

    public static String nowIso() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date());
    }

    public static String newId() {
        return "n" + System.currentTimeMillis();
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("title", title);
            o.put("idea", idea);
            o.put("audience", audience);
            o.put("genre", genre);
            o.put("engine", engine);
            o.put("logline", logline);
            o.put("synopsis", synopsis);
            o.put("chapterCount", chapterCount);
            o.put("wordsPerChapter", wordsPerChapter);
            o.put("createdAt", createdAt);
            o.put("updatedAt", updatedAt);
            o.put("createdAtText", createdAt > 0 ? new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(createdAt)) : nowIso());
            o.put("updatedAtText", updatedAt > 0 ? new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(updatedAt)) : nowIso());
            JSONArray tagArr = new JSONArray();
            for (String t : tags) tagArr.put(t);
            o.put("tags", tagArr);
            JSONArray outlineArr = new JSONArray();
            for (ChapterOutline c : outline) outlineArr.put(c.toJson());
            o.put("outline", outlineArr);
            JSONArray chapterArr = new JSONArray();
            for (Chapter c : chapters) chapterArr.put(c.toJson());
            o.put("chapters", chapterArr);
            JSONArray planArr = new JSONArray();
            for (PlanSection s : writingPlan) planArr.put(s.toJson());
            o.put("writingPlan", planArr);
        } catch (Exception ignored) {
        }
        return o;
    }

    public static NovelProject fromJson(JSONObject o) {
        NovelProject p = new NovelProject();
        p.id = o.optString("id", newId());
        p.title = o.optString("title");
        p.idea = o.optString("idea");
        p.audience = o.optString("audience");
        p.genre = o.optString("genre", "都市奇幻");
        p.engine = o.optString("engine", "offline");
        p.logline = o.optString("logline");
        p.synopsis = o.optString("synopsis");
        p.chapterCount = o.optInt("chapterCount", 6);
        p.wordsPerChapter = o.optInt("wordsPerChapter", 1200);
        p.createdAt = o.optLong("createdAt", System.currentTimeMillis());
        p.updatedAt = o.optLong("updatedAt", p.createdAt);
        JSONArray tagArr = o.optJSONArray("tags");
        if (tagArr != null) {
            for (int i = 0; i < tagArr.length(); i++) p.tags.add(tagArr.optString(i));
        }
        JSONArray outlineArr = o.optJSONArray("outline");
        if (outlineArr != null) {
            for (int i = 0; i < outlineArr.length(); i++) {
                JSONObject co = outlineArr.optJSONObject(i);
                if (co != null) p.outline.add(ChapterOutline.fromJson(co));
            }
        }
        JSONArray chapterArr = o.optJSONArray("chapters");
        if (chapterArr != null) {
            for (int i = 0; i < chapterArr.length(); i++) {
                JSONObject co = chapterArr.optJSONObject(i);
                if (co != null) p.chapters.add(Chapter.fromJson(co));
            }
        }
        JSONArray planArr = o.optJSONArray("writingPlan");
        if (planArr != null) {
            for (int i = 0; i < planArr.length(); i++) {
                JSONObject so = planArr.optJSONObject(i);
                if (so != null) p.writingPlan.add(PlanSection.fromJson(so));
            }
        }
        return p;
    }
}