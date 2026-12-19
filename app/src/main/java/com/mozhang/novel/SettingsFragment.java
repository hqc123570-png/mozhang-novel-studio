package com.mozhang.novel;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

/** 我的：离线 / 云端引擎配置与连接测试、快速导出、使用教程、隐私与内容说明。 */
public class SettingsFragment extends BaseFragment {
    private EditText etProvider, etBaseUrl, etModel, etKey;
    private LinearLayout cloudFields, optionOffline, optionCloud;
    private TextView statusPill, saveBtn;
    private boolean pendingCloud = false;

    @Override
    public boolean showBottomNav() {
        return true;
    }

    @Override
    public String tabKey() {
        return "settings";
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        EngineConfig cfg = act().prefs.loadEngine();
        pendingCloud = cfg.useCloud;

        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(18), dp(20), dp(28));
        page.addView(Ui.tv(getContext(), "设置与说明", 27, C.INK, 3));
        TextView sub = Ui.tv(getContext(), "选择创作引擎、管理 API Key、快速导出作品，并了解数据与内容规范。", 13, C.MUTED, 0);
        sub.setLineSpacing(dp(5), 1f);
        page.addView(sub, Ui.matchWrap(7));

        // ============ 引擎状态 ============
        LinearLayout statusCard = Ui.card(getContext(), 17);
        LinearLayout srow = Ui.row(getContext());
        LinearLayout scol = Ui.column(getContext());
        scol.addView(Ui.tv(getContext(), "当前创作引擎", 12, C.MUTED, 0));
        statusPill = Ui.tv(getContext(), "", 19, C.INK, 3);
        scol.addView(statusPill, Ui.matchWrap(5));
        srow.addView(scol, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView icon = Ui.tv(getContext(), "引擎", 11, C.TEAL_DARK, 4);
        icon.setPadding(dp(10), dp(6), dp(10), dp(6));
        icon.setBackground(Ui.shape(C.TEAL_SOFT, 10));
        srow.addView(icon);
        statusCard.addView(srow);
        page.addView(statusCard, Ui.matchWrap(18));

        // ============ 引擎选择 ============
        page.addView(sectionTitle("引", "创作引擎", "随时切换"), Ui.matchWrap(24));
        optionOffline = buildOption(false, "离线灵感引擎", "免联网 · 无需 API Key · 适合直接体验与本地创作。内置六类题材模板与精修示例《雾港来信》，几秒完成整部作品。");
        optionCloud = buildOption(true, "云端大模型（OpenAI 兼容）", "使用你自备的 API Key 与接口，先由模型给出故事方案，再逐章生成。质量与篇幅更灵活，费用由所选服务商收取。");
        page.addView(optionOffline, Ui.matchWrap(10));
        page.addView(optionCloud, Ui.matchWrap(10));

        // 云端配置区
        cloudFields = Ui.card(getContext(), 17);
        page.addView(cloudFields, Ui.matchWrap(12));

        LinearLayout cfHead = Ui.row(getContext());
        cfHead.addView(Ui.tv(getContext(), "云端接口配置", 15, C.INK, 4));
        cfHead.addView(new View(getContext()), Ui.mp(0, 1, 1f));
        TextView preset = Ui.tv(getContext(), "填入 DeepSeek 默认", 12, C.TEAL_DARK, 4);
        preset.setPadding(dp(9), dp(6), dp(9), dp(6));
        preset.setBackground(Ui.ripple(C.TEAL_SOFT, 11, 0x1A2F6B62));
        preset.setOnClickListener(v -> {
            etProvider.setText("DeepSeek");
            etBaseUrl.setText("https://api.deepseek.com");
            etModel.setText("deepseek-chat");
            toast("已填入 DeepSeek 默认接口，请再填写你的 API Key");
        });
        cfHead.addView(preset);
        cloudFields.addView(cfHead);

        etProvider = addField(cloudFields, "服务商名称", "例如 DeepSeek / OpenAI / 通义千问", false, cfg.providerName, 0);
        etBaseUrl = addField(cloudFields, "接口地址 Base URL", "例如 https://api.deepseek.com", false, cfg.baseUrl, 12);
        etModel = addField(cloudFields, "模型名称", "例如 deepseek-chat", false, cfg.model, 12);
        etKey = addField(cloudFields, "API Key", "粘贴你的 API Key（仅存本机）", true, cfg.apiKey, 12);

        TextView urlHint = Ui.tv(getContext(), "填写服务商域名即可，App 会自动补全 /chat/completions；兼容 OpenAI Chat Completions 协议的接口均可使用。", 11, C.MUTED_LIGHT, 0);
        urlHint.setLineSpacing(dp(4), 1f);
        cloudFields.addView(urlHint, Ui.matchWrap(8));

        LinearLayout testRow = Ui.row(getContext());
        TextView testBtn = Ui.buttonSecondary(getContext(), "测试连接");
        testRow.addView(testBtn, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        testRow.addView(new View(getContext()), Ui.mp(dp(9), 1));
        TextView clearKey = Ui.buttonSecondary(getContext(), "清除 API Key");
        testRow.addView(clearKey, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cloudFields.addView(testRow, Ui.matchWrap(12));
        clearKey.setOnClickListener(v -> {
            etKey.setText("");
            toast("已清空输入框；点击下方保存后才会写入本机");
        });
        testBtn.setOnClickListener(v -> testConnection());

        TextView security = Ui.tv(getContext(), "安全与费用：API Key 仅保存在本机应用私有存储，不会发送到墨章的任何服务器；生成时请求会直接发往你填写的接口地址。云端调用按所选服务商规则计费（通常为 1 次方案请求 + 每章 1 次请求），App 不会自动调用付费模型或代扣费用。", 11, C.MUTED, 0);
        security.setLineSpacing(dp(4), 1f);
        cloudFields.addView(security, Ui.matchWrap(12));

        saveBtn = Ui.buttonPrimary(getContext(), "保存并启用引擎");
        page.addView(saveBtn, Ui.matchWrap(12));
        saveBtn.setOnClickListener(v -> saveEngine());

        // ============ 快速导出 ============
        page.addView(sectionTitle("导", "当前作品快捷导出", null), Ui.matchWrap(26));
        LinearLayout exportCard = Ui.card(getContext(), 17);
        NovelProject current = resolveProject();
        if (current == null) {
            exportCard.addView(Ui.tv(getContext(), "还没有作品", 15, C.INK, 4));
            TextView s = Ui.tv(getContext(), "在创作台完成一部小说后，可在这里一键导出小说正文、写作思路与分章大纲图。", 13, C.MUTED, 0);
            s.setLineSpacing(dp(5), 1f);
            exportCard.addView(s, Ui.matchWrap(7));
            TextView go = Ui.buttonPrimary(getContext(), "去创作台");
            exportCard.addView(go, Ui.matchWrap(13));
            go.setOnClickListener(v -> act().showTab("home"));
        } else {
            final NovelProject p = current;
            LinearLayout titleRow = Ui.row(getContext());
            LinearLayout tc = Ui.column(getContext());
            tc.addView(Ui.tv(getContext(), "《" + p.title + "》", 17, C.INK, 3));
            tc.addView(Ui.tv(getContext(), p.genre + " · " + p.chapters.size() + " 章 · 约 " + p.getWordCount() + " 字 · " + p.getEngineLabel(), 12, C.MUTED, 0), Ui.matchWrap(5));
            titleRow.addView(tc, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView open = Ui.tv(getContext(), "打开 ›", 12, C.TEAL_DARK, 4);
            open.setOnClickListener(v -> act().openWork(p.id));
            titleRow.addView(open);
            exportCard.addView(titleRow);

            TextView b1 = Ui.buttonSecondary(getContext(), "导出小说正文 Word");
            exportCard.addView(b1, Ui.matchWrap(13));
            b1.setOnClickListener(v -> {
                try {
                    ExportManager.exportDocx(getContext(), p.title + "-小说正文.docx", DocxExporter.novelDocx(p));
                } catch (Exception e) {
                    toast("导出失败：" + e.getMessage());
                }
            });
            TextView b2 = Ui.buttonSecondary(getContext(), "导出写作思路 Word");
            exportCard.addView(b2, Ui.matchWrap(9));
            b2.setOnClickListener(v -> {
                try {
                    ExportManager.exportDocx(getContext(), p.title + "-写作思路.docx", DocxExporter.writingPlanDocx(p));
                } catch (Exception e) {
                    toast("导出失败：" + e.getMessage());
                }
            });
            TextView b3 = Ui.buttonSecondary(getContext(), "导出分章大纲图 PNG");
            exportCard.addView(b3, Ui.matchWrap(9));
            b3.setOnClickListener(v -> {
                try {
                    android.graphics.Bitmap bmp = OutlineImageRenderer.render(p, act().prefs.outlineStyle());
                    ExportManager.exportPng(getContext(), p.title + "-分章大纲.png", bmp);
                } catch (Exception e) {
                    toast("导出失败：" + e.getMessage());
                }
            });
            TextView exp = Ui.tv(getContext(), "Android 10 及以上会同步保存到「下载/墨章小说」，并在弹窗中提供“分享 / 发送”，可直接发到微信、QQ 或邮箱。", 11, C.MUTED_LIGHT, 0);
            exp.setLineSpacing(dp(4), 1f);
            exportCard.addView(exp, Ui.matchWrap(10));
        }
        page.addView(exportCard, Ui.matchWrap(12));

        // ============ 使用教程 ============
        page.addView(sectionTitle("教", "四步用完整套流程", null), Ui.matchWrap(26));
        LinearLayout tutorial = Ui.card(getContext(), 17);
        String[][] steps = {
                {"1", "在创作台填写标题、主要内容、目标读者", "选择作品类型、章节数和每章目标字数；也可以点“一键体验示例”直接跑通示例《雾港来信》。"},
                {"2", "等待生成，进入作品工作台", "生成完成后会自动保存到书架，并打开“正文 / 简介与标签 / 大纲图 / 写作思路”四个页签。"},
                {"3", "导出三样成品", "“正文”页导出小说正文 Word；“写作思路”页导出独立的写作思路 Word；“大纲图”页切换三种主题并导出 1080×1440 PNG。"},
                {"4", "按平台整理投稿资料", "在“上架”页选择番茄、起点、七猫、晋江、知乎盐言或豆瓣阅读，查看简化流程，并导出该平台的投稿资料包 Word。"}
        };
        for (int i = 0; i < steps.length; i++) {
            LinearLayout row = Ui.row(getContext());
            row.setGravity(Gravity.TOP);
            TextView num = Ui.tv(getContext(), steps[i][0], 12, C.WHITE, 4);
            num.setGravity(Gravity.CENTER);
            num.setBackground(Ui.shape(C.TEAL_DARK, 13));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(dp(26), dp(26));
            nlp.rightMargin = dp(11);
            row.addView(num, nlp);
            LinearLayout col = Ui.column(getContext());
            col.addView(Ui.tv(getContext(), steps[i][1], 14, C.INK, 4));
            TextView d = Ui.tv(getContext(), steps[i][2], 12.5f, C.MUTED, 0);
            d.setLineSpacing(dp(5), 1f);
            col.addView(d, Ui.matchWrap(5));
            row.addView(col, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = i > 0 ? dp(15) : 0;
            tutorial.addView(row, rlp);
        }
        page.addView(tutorial, Ui.matchWrap(12));

        // ============ 关于 ============
        page.addView(sectionTitle("关", "关于与说明", null), Ui.matchWrap(26));
        LinearLayout about = Ui.card(getContext(), 17);
        LinearLayout appRow = Ui.row(getContext());
        TextView seal = Ui.tv(getContext(), "墨", 17, C.WHITE, 3);
        seal.setGravity(Gravity.CENTER);
        seal.setBackground(Ui.shape(C.TEAL_DARK, 10));
        appRow.addView(seal, new LinearLayout.LayoutParams(dp(36), dp(36)));
        LinearLayout ac = Ui.column(getContext());
        ac.setPadding(dp(10), 0, 0, 0);
        ac.addView(Ui.tv(getContext(), "墨章 · AI 小说工坊", 15, C.INK, 3));
        ac.addView(Ui.tv(getContext(), "版本 1.1.0 · 安卓 8.0 及以上", 11, C.MUTED, 0), Ui.matchWrap(4));
        appRow.addView(ac, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        about.addView(appRow);

        about.addView(aboutLine("数据与隐私", "作品、草稿、API Key 均保存在本机应用私有存储；应用没有自建后台，不会收集或上传你的作品。卸载应用会清除本机数据，请先导出需要的文件。"));
        about.addView(aboutLine("AI 辅助创作", "生成的正文、简介、标签、大纲图和写作思路均为辅助草稿，可能存在事实、逻辑或表达疏漏。发布或投稿前请人工润色、核对原创性，并遵守目标平台关于 AI 辅助创作的标注与规范。"));
        about.addView(aboutLine("平台流程", "上架 / 签约流程为公开信息的简化整理，核对时间 " + PlatformGuides.VERIFIED + "，不代表任何平台官方，且政策可能调整；一切以官方作者后台最新页面为准。请通过官方入口操作，谨防付费代签骗局。"));
        about.addView(aboutLine("资源官与密钥安全", "“资源”页的墨寻机器人只做公开网页与 GitHub 搜索，并汇总官方免费额度 / API Key 申请入口；它不会抓取、保存、共享或内置任何人的 API Key。输入中检测到疑似密钥会被拦截。"));
        page.addView(about, Ui.matchWrap(12));

        refreshEngineForm();
        refreshStatus(cfg);
        return scrollWrap(page, false);
    }

    private NovelProject resolveProject() {
        String id = act().prefs.selectedProjectId();
        NovelProject p = TextUtils.isEmpty(id) ? null : act().store.get(id);
        if (p == null) p = act().store.latest();
        return p;
    }

    private View aboutLine(String title, String body) {
        LinearLayout col = Ui.column(getContext());
        TextView t = Ui.tv(getContext(), title, 13, C.INK, 4);
        LinearLayout.LayoutParams tlp = Ui.matchWrap(14);
        col.addView(t, tlp);
        TextView b = Ui.tv(getContext(), body, 12.5f, C.MUTED, 0);
        b.setLineSpacing(dp(5), 1f);
        col.addView(b, Ui.matchWrap(5));
        return col;
    }

    private LinearLayout buildOption(final boolean cloud, String title, String desc) {
        LinearLayout box = Ui.row(getContext());
        box.setGravity(Gravity.TOP);
        box.setPadding(dp(15), dp(14), dp(15), dp(14));
        box.setClickable(true);

        TextView radio = Ui.tv(getContext(), cloud ? "●" : "○", 16, C.TEAL_DARK, 4);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(24), ViewGroup.LayoutParams.WRAP_CONTENT);
        box.addView(radio, rlp);

        LinearLayout col = Ui.column(getContext());
        TextView t = Ui.tv(getContext(), title, 15, C.INK, 4);
        col.addView(t);
        TextView d = Ui.tv(getContext(), desc, 12, C.MUTED, 0);
        d.setLineSpacing(dp(4), 1f);
        col.addView(d, Ui.matchWrap(5));
        box.addView(col, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        box.setTag(radio);
        box.setOnClickListener(v -> {
            pendingCloud = cloud;
            refreshEngineForm();
        });
        return box;
    }

    private EditText addField(LinearLayout parent, String label, String hint, boolean password, String value, int topDp) {
        TextView l = Ui.tv(getContext(), label, 12, C.MUTED, 4);
        parent.addView(l, Ui.matchWrap(topDp));
        EditText e = Ui.input(getContext(), hint, 1);
        e.setText(value == null ? "" : value);
        if (password) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }
        e.setSingleLine(true);
        parent.addView(e, Ui.matchWrap(6));
        return e;
    }

    private void refreshEngineForm() {
        if (cloudFields == null) return;
        cloudFields.setVisibility(pendingCloud ? View.VISIBLE : View.GONE);
        styleOption(optionOffline, !pendingCloud);
        styleOption(optionCloud, pendingCloud);
        saveBtn.setText(pendingCloud ? "保存并启用云端引擎" : "保存并启用离线引擎");
    }

    private void styleOption(LinearLayout box, boolean selected) {
        TextView radio = (TextView) box.getTag();
        radio.setText(selected ? "●" : "○");
        radio.setTextColor(selected ? C.TEAL_DARK : C.MUTED_LIGHT);
        if (selected) {
            box.setBackground(Ui.shapeStroke(C.SURFACE, 16, C.TEAL, 1.6f));
        } else {
            box.setBackground(Ui.rippleStroke(C.SURFACE, 16, C.LINE, 1, 0x1A2F6B62));
        }
    }

    private void refreshStatus(EngineConfig cfg) {
        if (statusPill == null) return;
        if (cfg.useCloud) {
            statusPill.setText("云端大模型 · " + cfg.providerName + " / " + cfg.model);
            statusPill.setTextColor(C.ACCENT_DARK);
        } else {
            statusPill.setText("离线灵感引擎 · 免联网");
            statusPill.setTextColor(C.TEAL_DARK);
        }
    }

    private EngineConfig readCloudForm() {
        EngineConfig c = act().prefs.loadEngine();
        c.useCloud = true;
        c.providerName = etProvider.getText().toString().trim();
        c.baseUrl = etBaseUrl.getText().toString().trim();
        c.model = etModel.getText().toString().trim();
        c.apiKey = etKey.getText().toString().trim();
        return c;
    }

    private void saveEngine() {
        if (pendingCloud) {
            EngineConfig c = readCloudForm();
            if (TextUtils.isEmpty(c.providerName)) {
                toast("请填写服务商名称");
                return;
            }
            if (TextUtils.isEmpty(c.baseUrl) || !c.baseUrl.startsWith("http")) {
                toast("请填写以 http:// 或 https:// 开头的接口地址");
                return;
            }
            if (TextUtils.isEmpty(c.model)) {
                toast("请填写模型名称");
                return;
            }
            if (TextUtils.isEmpty(c.apiKey)) {
                toast("请填写 API Key；没有 Key 可先使用离线引擎");
                return;
            }
            act().prefs.saveEngine(c);
            refreshStatus(c);
            toast("已启用云端引擎：" + c.providerName + " / " + c.model);
        } else {
            EngineConfig c = readCloudForm();
            c.useCloud = false;
            act().prefs.saveEngine(c);
            refreshStatus(c);
            toast("已启用离线灵感引擎");
        }
    }

    private void testConnection() {
        EngineConfig c = readCloudForm();
        if (TextUtils.isEmpty(c.baseUrl) || !c.baseUrl.startsWith("http") || TextUtils.isEmpty(c.model) || TextUtils.isEmpty(c.apiKey)) {
            toast("测试前请先填写接口地址、模型名称与 API Key");
            return;
        }
        toast("正在测试连接，请稍候…");
        MainActivity activity = act();
        activity.executor.execute(() -> {
            String result;
            boolean ok;
            try {
                result = new CloudEngine().testConnection(c);
                ok = true;
            } catch (Exception e) {
                result = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                ok = false;
            }
            final boolean success = ok;
            final String msg = result == null ? "" : result;
            activity.mainHandler.post(() -> {
                if (!isAdded() || getActivity() == null) return;
                new AlertDialog.Builder(getActivity())
                        .setTitle(success ? "连接成功" : "连接失败")
                        .setMessage(success ? ("接口响应正常：\n" + msg) : (msg + "\n\n请检查接口地址、模型名称、API Key 与网络后重试。"))
                        .setPositiveButton("知道了", null)
                        .show();
            });
        });
    }
}