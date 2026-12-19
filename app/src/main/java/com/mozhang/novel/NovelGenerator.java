package com.mozhang.novel;

/** 生成引擎路由：离线灵感引擎 / 云端 OpenAI 兼容大模型。 */
public class NovelGenerator {
    private final LocalEngine local = new LocalEngine();
    private final CloudEngine cloud = new CloudEngine();

    public void generate(NovelProject seed, EngineConfig cfg, GeneratorCallback cb) {
        if (cfg != null && cfg.useCloud) {
            if (!cfg.isValidCloud()) {
                cb.onError("云端模型配置不完整：请到「我的 → 创作引擎」填写接口地址、模型名称和 API Key，或改用离线引擎。", true);
                return;
            }
            cloud.generate(seed, cfg, cb);
        } else {
            local.generate(seed, cb);
        }
    }

    public LocalEngine local() {
        return local;
    }

    public CloudEngine cloud() {
        return cloud;
    }
}