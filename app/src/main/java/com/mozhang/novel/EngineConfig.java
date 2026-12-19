package com.mozhang.novel;

/** 模型引擎配置：离线引擎无需配置；云端引擎使用任意 OpenAI 兼容的 /chat/completions 接口。 */
public class EngineConfig {
    public boolean useCloud = false;
    public String providerName = "DeepSeek";
    public String baseUrl = "https://api.deepseek.com";
    public String model = "deepseek-chat";
    public String apiKey = "";
    public double temperature = 0.8;

    public boolean isValidCloud() {
        return useCloud && nonEmpty(baseUrl) && nonEmpty(model) && nonEmpty(apiKey);
    }

    public String endpoint() {
        String b = baseUrl == null ? "" : baseUrl.trim();
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        if (b.endsWith("/chat/completions")) return b;
        return b + "/chat/completions";
    }

    public static boolean nonEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }

    public static EngineConfig offline() {
        EngineConfig c = new EngineConfig();
        c.useCloud = false;
        return c;
    }
}