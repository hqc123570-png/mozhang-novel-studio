package com.mozhang.novel;

import android.content.Context;
import android.content.SharedPreferences;

/** 轻量偏好存储：引擎配置、创作台草稿、当前投稿作品、大纲图风格。 */
public class Prefs {
    private static final String NAME = "mozhang_prefs";
    private final SharedPreferences sp;

    public Prefs(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public EngineConfig loadEngine() {
        EngineConfig c = new EngineConfig();
        c.useCloud = sp.getBoolean("engine_cloud", false);
        c.providerName = sp.getString("engine_provider", "DeepSeek");
        c.baseUrl = sp.getString("engine_base_url", "https://api.deepseek.com");
        c.model = sp.getString("engine_model", "deepseek-chat");
        c.apiKey = sp.getString("engine_api_key", "");
        c.temperature = Double.parseDouble(sp.getString("engine_temp", "0.8"));
        return c;
    }

    public void saveEngine(EngineConfig c) {
        sp.edit()
                .putBoolean("engine_cloud", c.useCloud)
                .putString("engine_provider", c.providerName)
                .putString("engine_base_url", c.baseUrl)
                .putString("engine_model", c.model)
                .putString("engine_api_key", c.apiKey)
                .putString("engine_temp", String.valueOf(c.temperature))
                .apply();
    }

    public void saveDraft(String title, String idea, String audience, String genre, int chapters, int words) {
        sp.edit()
                .putString("draft_title", title)
                .putString("draft_idea", idea)
                .putString("draft_audience", audience)
                .putString("draft_genre", genre)
                .putInt("draft_chapters", chapters)
                .putInt("draft_words", words)
                .apply();
    }

    public String draftTitle() { return sp.getString("draft_title", ""); }
    public String draftIdea() { return sp.getString("draft_idea", ""); }
    public String draftAudience() { return sp.getString("draft_audience", ""); }
    public String draftGenre() { return sp.getString("draft_genre", "都市奇幻"); }
    public int draftChapters() { return sp.getInt("draft_chapters", 6); }
    public int draftWords() { return sp.getInt("draft_words", 1200); }

    public void clearDraft() {
        sp.edit().remove("draft_title").remove("draft_idea").remove("draft_audience")
                .remove("draft_genre").remove("draft_chapters").remove("draft_words").apply();
    }

    public String selectedProjectId() { return sp.getString("selected_project", ""); }
    public void setSelectedProjectId(String id) { sp.edit().putString("selected_project", id).apply(); }

    public String outlineStyle() { return sp.getString("outline_style", "paper"); }
    public void setOutlineStyle(String style) { sp.edit().putString("outline_style", style).apply(); }
}