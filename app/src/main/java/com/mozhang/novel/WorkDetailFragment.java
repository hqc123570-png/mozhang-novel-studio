package com.mozhang.novel;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.List;

/** 作品工作台：正文、简介与标签、大纲图、写作思路四个页签 + Word/PNG 导出。 */
public class WorkDetailFragment extends BaseFragment {
    private static final String ARG_ID = "id";
    private static final String ARG_TAB = "tab";
    private static final String[] TAB_KEYS = {"novel", "synopsis", "outline", "advice"};
    private static final String[] TAB_NAMES = {"正文", "简介与标签", "大纲图", "写作思路"};

    private NovelProject project;
    private String currentTab = "novel";
    private LinearLayout tabTrack;
    private FrameLayout contentHolder;

    private FlowLayout outlineStyleFlow;
    private ImageView outlinePreview;
    private Bitmap outlineBitmap;
    private String outlineStyle = "paper";

    public static WorkDetailFragment newInstance(String id, String initialTab) {
        WorkDetailFragment f = new WorkDetailFragment();
        Bundle b = new Bundle();
        b.putString(ARG_ID, id);
        b.putString(ARG_TAB, TextUtils.isEmpty(initialTab) ? "novel" : initialTab);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        String id = getArguments() == null ? "" : getArguments().getString(ARG_ID);
        String initTab = getArguments() == null ? "novel" : getArguments().getString(ARG_TAB);
        if (savedInstanceState != null && savedInstanceState.getString("tab") != null) {
            initTab = savedInstanceState.getString("tab");
        }
        project = act().store.get(id);
        if (project == null) project = act().store.latest();

        LinearLayout root = Ui.column(getContext());
        root.setBackgroundColor(C.BG);
        if (project == null) {
            root.addView(topBar("作品不存在", "可能已被删除"));
            LinearLayout empty = Ui.column(getContext());
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(dp(32), dp(80), dp(32), dp(32));
            empty.addView(Ui.tv(getContext(), "没有找到这部作品", 20, C.INK, 3));
            TextView sub = Ui.tv(getContext(), "返回书架，或去创作台开始一部新小说。", 14, C.MUTED, 0);
            sub.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams slp = Ui.matchWrap(10);
            empty.addView(sub, slp);
            TextView back = Ui.buttonPrimary(getContext(), "回到书架");
            LinearLayout.LayoutParams blp = Ui.matchWrap(24);
            empty.addView(back, blp);
            back.setOnClickListener(v -> act().showTab("library"));
            root.addView(empty);
            return root;
        }
        act().prefs.setSelectedProjectId(project.id);

        for (String k : TAB_KEYS) if (k.equals(initTab)) currentTab = k;
        outlineStyle = act().prefs.outlineStyle();
        if (outlineStyle == null || outlineStyle.isEmpty()) outlineStyle = "paper";

        root.addView(topBar("《" + project.title + "》",
                project.genre + " · " + project.chapters.size() + " 章 · 约 " + project.getWordCount() + " 字 · " + project.getEngineLabel()));

        tabTrack = new LinearLayout(getContext());
        tabTrack.setOrientation(LinearLayout.HORIZONTAL);
        tabTrack.setPadding(dp(4), dp(4), dp(4), dp(4));
        tabTrack.setBackground(Ui.shape(C.SURFACE_ALT, 16));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(dp(20), dp(2), dp(20), dp(10));
        root.addView(tabTrack, tlp);

        contentHolder = new FrameLayout(getContext());
        root.addView(contentHolder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        refreshTabs();
        showTabContent();
        return root;
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("tab", currentTab);
        if (project != null) act().prefs.setSelectedProjectId(project.id);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (outlineBitmap != null && !outlineBitmap.isRecycled()) outlineBitmap.recycle();
        outlineBitmap = null;
    }

    private void refreshTabs() {
        if (tabTrack == null) return;
        tabTrack.removeAllViews();
        for (int i = 0; i < TAB_KEYS.length; i++) {
            final String key = TAB_KEYS[i];
            boolean sel = key.equals(currentTab);
            TextView t = Ui.tv(getContext(), TAB_NAMES[i], 13, sel ? C.TEAL_DARK : C.MUTED, sel ? 4 : 0);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(4), dp(10), dp(4), dp(10));
            if (sel) {
                t.setBackground(Ui.shape(C.SURFACE, 12));
                t.setElevation(dp(1));
            } else {
                t.setBackground(Ui.ripple(0x00000000, 12, 0x142F6B62));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tabTrack.addView(t, lp);
            t.setOnClickListener(v -> {
                if (key.equals(currentTab)) return;
                currentTab = key;
                refreshTabs();
                showTabContent();
            });
        }
    }

    private void showTabContent() {
        if (contentHolder == null) return;
        contentHolder.removeAllViews();
        View scroll;
        switch (currentTab) {
            case "synopsis":
                scroll = buildSynopsisTab();
                break;
            case "outline":
                scroll = buildOutlineTab();
                break;
            case "advice":
                scroll = buildAdviceTab();
                break;
            default:
                scroll = buildNovelTab();
                break;
        }
        contentHolder.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private ScrollView pageWrap() {
        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(4), dp(20), dp(32));
        ScrollView sv = scrollWrap(page, false);
        return sv;
    }

    private LinearLayout pageFrom(ScrollView sv) {
        return (LinearLayout) sv.getChildAt(0);
    }

    // ==================== 正文 ====================

    private ScrollView buildNovelTab() {
        ScrollView sv = pageWrap();
        LinearLayout page = pageFrom(sv);

        // 概览
        LinearLayout intro = Ui.column(getContext());
        intro.setPadding(dp(16), dp(15), dp(16), dp(15));
        intro.setBackground(Ui.gradient(new int[]{C.TEAL_DARK, 0xFF24504A}, 18));
        TextView kicker = Ui.tv(getContext(), "作品正文 · " + project.getEngineLabel(), 11, 0xFFB9D6CF, 4);
        kicker.setLetterSpacing(0.08f);
        intro.addView(kicker);
        TextView logline = Ui.tv(getContext(), TextUtils.isEmpty(project.logline) ? project.idea : project.logline, 15, C.WHITE, 3);
        logline.setLineSpacing(dp(6), 1f);
        LinearLayout.LayoutParams llp = Ui.matchWrap(10);
        intro.addView(logline, llp);
        LinearLayout metaRow = Ui.row(getContext());
        LinearLayout.LayoutParams mrlp = Ui.matchWrap(12);
        TextView meta = Ui.tv(getContext(), "共 " + project.chapters.size() + " 章 · 约 " + project.getWordCount() + " 字 · " + project.genre, 12, 0xFFD7E5E1, 0);
        metaRow.addView(meta);
        intro.addView(metaRow, mrlp);
        page.addView(intro, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 导出操作
        LinearLayout actions = Ui.row(getContext());
        TextView exportWord = Ui.buttonPrimary(getContext(), "导出小说正文 Word");
        actions.addView(exportWord, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(new View(getContext()), Ui.mp(dp(10), 1));
        TextView copyAll = Ui.buttonSecondary(getContext(), "复制全文");
        actions.addView(copyAll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(actions, Ui.matchWrap(14));
        exportWord.setOnClickListener(v -> {
            try {
                byte[] data = DocxExporter.novelDocx(project);
                ExportManager.exportDocx(getContext(), project.title + "-小说正文.docx", data);
            } catch (Exception e) {
                toast("导出失败：" + e.getMessage());
            }
        });
        copyAll.setOnClickListener(v -> copyToClipboard("小说全文", "《" + project.title + "》\n\n" + project.getFullText()));

        TextView exportHint = Ui.tv(getContext(), "Word 文档包含封面、动态目录和分章正文（A4 纸，宋体小四，1.5 倍行距，首行缩进 2 字符）。", 12, C.MUTED, 0);
        exportHint.setLineSpacing(dp(4), 1f);
        page.addView(exportHint, Ui.matchWrap(9));

        // 章节
        page.addView(sectionTitle("章", "分章正文", "点击章节标题展开或收起"), Ui.matchWrap(24));
        if (project.chapters.isEmpty()) {
            TextView none = Ui.tv(getContext(), "这部作品还没有正文。", 14, C.MUTED, 0);
            page.addView(none, Ui.matchWrap(12));
        } else {
            for (int i = 0; i < project.chapters.size(); i++) {
                final NovelProject.Chapter ch = project.chapters.get(i);
                LinearLayout card = Ui.column(getContext());
                card.setBackground(Ui.shapeStroke(C.SURFACE, 18, C.LINE, 1));
                card.setElevation(dp(0.5f));

                LinearLayout head = Ui.row(getContext());
                head.setPadding(dp(14), dp(14), dp(14), dp(14));
                head.setBackground(Ui.ripple(0x00000000, 18, 0x122F6B62));
                TextView num = Ui.tv(getContext(), String.format(java.util.Locale.CHINA, "%02d", ch.index > 0 ? ch.index : i + 1), 12, C.ACCENT, 4);
                num.setGravity(Gravity.CENTER);
                num.setBackground(Ui.shape(C.ACCENT_SOFT, 9));
                head.addView(num, new LinearLayout.LayoutParams(dp(32), dp(28)));
                LinearLayout hc = Ui.column(getContext());
                hc.setPadding(dp(11), 0, dp(8), 0);
                TextView ht = Ui.tv(getContext(), ch.title, 15, C.INK, 3);
                hc.addView(ht);
                hc.addView(Ui.tv(getContext(), NovelProject.countChineseWords(ch.content) + " 字", 11, C.MUTED_LIGHT, 0));
                head.addView(hc, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView arrow = Ui.tv(getContext(), "展开", 12, C.TEAL_DARK, 4);
                head.addView(arrow);

                TextView body = Ui.tv(getContext(), formatBody(ch.content), 16, C.INK_SOFT, 2);
                body.setLineSpacing(dp(8), 1f);
                body.setPadding(dp(16), dp(2), dp(16), dp(18));
                body.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
                if (i == 0) arrow.setText("收起");

                head.setOnClickListener(v -> {
                    boolean show = body.getVisibility() != View.VISIBLE;
                    body.setVisibility(show ? View.VISIBLE : View.GONE);
                    arrow.setText(show ? "收起" : "展开");
                });
                card.addView(head);
                card.addView(body);
                page.addView(card, Ui.matchWrap(12));
            }
        }

        TextView themeNote = Ui.tv(getContext(), "正文为 AI 辅助创作草稿。发布前请通读润色、核对设定一致性，并遵守目标平台关于 AI 辅助创作与原创性的规定。", 11, C.MUTED_LIGHT, 0);
        themeNote.setLineSpacing(dp(4), 1f);
        page.addView(themeNote, Ui.matchWrap(18));
        return sv;
    }

    private String formatBody(String content) {
        if (content == null) return "";
        String s = content.trim().replace("\r\n", "\n");
        String[] paras = s.split("\n+");
        StringBuilder sb = new StringBuilder();
        for (String p : paras) {
            String t = p.trim();
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("　　").append(t);
        }
        return sb.toString();
    }

    // ==================== 简介与标签 ====================

    private ScrollView buildSynopsisTab() {
        ScrollView sv = pageWrap();
        LinearLayout page = pageFrom(sv);

        // 简介
        LinearLayout card = Ui.card(getContext(), 18);
        LinearLayout head = Ui.row(getContext());
        head.addView(sectionTitle(null, "作品简介", null));
        head.addView(new View(getContext()), Ui.mp(0, 1, 1f));
        TextView copy = Ui.tv(getContext(), "复制简介", 12, C.TEAL_DARK, 4);
        copy.setPadding(dp(10), dp(6), dp(10), dp(6));
        copy.setBackground(Ui.ripple(C.TEAL_SOFT, 12, 0x1A2F6B62));
        head.addView(copy);
        card.addView(head);

        String synopsis = TextUtils.isEmpty(project.synopsis) ? project.logline : project.synopsis;
        String[] paras = synopsis.trim().split("\n+");
        for (String p : paras) {
            if (TextUtils.isEmpty(p.trim())) continue;
            TextView t = Ui.tv(getContext(), "　　" + p.trim(), 15, C.INK_SOFT, 2);
            t.setLineSpacing(dp(7), 1f);
            card.addView(t, Ui.matchWrap(12));
        }
        page.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        copy.setOnClickListener(v -> copyToClipboard("作品简介", synopsis));

        // 类型与标签
        LinearLayout card2 = Ui.card(getContext(), 18);
        LinearLayout head2 = Ui.row(getContext());
        head2.addView(sectionTitle(null, "作品类型与标签", null));
        head2.addView(new View(getContext()), Ui.mp(0, 1, 1f));
        TextView copyTags = Ui.tv(getContext(), "复制标签", 12, C.TEAL_DARK, 4);
        copyTags.setPadding(dp(10), dp(6), dp(10), dp(6));
        copyTags.setBackground(Ui.ripple(C.TEAL_SOFT, 12, 0x1A2F6B62));
        head2.addView(copyTags);
        card2.addView(head2);

        TextView typeLabel = Ui.tv(getContext(), "作品类型", 12, C.MUTED, 0);
        card2.addView(typeLabel, Ui.matchWrap(14));
        LinearLayout typeRow = Ui.row(getContext());
        TextView genreBadge = Ui.tv(getContext(), project.genre, 14, C.WHITE, 4);
        genreBadge.setPadding(dp(14), dp(8), dp(14), dp(8));
        genreBadge.setBackground(Ui.shape(C.TEAL_DARK, 14));
        typeRow.addView(genreBadge);
        TextView audience = Ui.tv(getContext(), "  写给：" + project.audience, 12, C.MUTED, 0);
        audience.setSingleLine(false);
        typeRow.addView(audience, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card2.addView(typeRow, Ui.matchWrap(8));

        card2.addView(Ui.tv(getContext(), "作品标签", 12, C.MUTED, 0), Ui.matchWrap(16));
        FlowLayout tagFlow = new FlowLayout(getContext());
        tagFlow.setGaps(dp(8), dp(8));
        for (String tag : project.tags) tagFlow.addView(Ui.tag(getContext(), tag));
        if (project.tags.isEmpty()) tagFlow.addView(Ui.tv(getContext(), "暂无标签", 13, C.MUTED_LIGHT, 0));
        card2.addView(tagFlow, Ui.matchWrap(8));

        StringBuilder tagLine = new StringBuilder();
        for (String tag : project.tags) {
            if (tagLine.length() > 0) tagLine.append(" ");
            tagLine.append("#").append(tag);
        }
        copyTags.setOnClickListener(v -> copyToClipboard("作品标签", tagLine.toString()));
        page.addView(card2, Ui.matchWrap(14));

        // 作品档案
        LinearLayout card3 = Ui.card(getContext(), 18);
        card3.addView(sectionTitle(null, "作品档案", null));
        addInfoRow(card3, "作品名称", project.title, true);
        addInfoRow(card3, "一句话卖点", project.logline, false);
        addInfoRow(card3, "作品类型", project.genre, false);
        addInfoRow(card3, "目标读者", project.audience, false);
        addInfoRow(card3, "作品体量", project.chapters.size() + " 章 · 每章约 " + project.wordsPerChapter + " 字 · 全文约 " + project.getWordCount() + " 字", false);
        addInfoRow(card3, "生成引擎", project.getEngineLabel(), false);
        addInfoRow(card3, "最近更新", project.updatedAt > 0 ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(new java.util.Date(project.updatedAt)) : NovelProject.nowIso(), false);
        page.addView(card3, Ui.matchWrap(14));

        // 复制全部 + 平台
        TextView copyPack = Ui.buttonSecondary(getContext(), "复制全部投稿文案（标题 / 类型 / 标签 / 简介）");
        page.addView(copyPack, Ui.matchWrap(14));
        copyPack.setOnClickListener(v -> {
            String all = "作品名称：《" + project.title + "》\n作品类型：" + project.genre + "\n作品标签：" + tagLine
                    + "\n目标读者：" + project.audience + "\n一句话卖点：" + project.logline + "\n\n作品简介：\n" + synopsis;
            copyToClipboard("投稿文案", all);
        });

        TextView toPlatform = Ui.buttonAccent(getContext(), "选择目标平台，生成投稿资料包");
        page.addView(toPlatform, Ui.matchWrap(10));
        toPlatform.setOnClickListener(v -> pickPlatform());

        TextView hint = Ui.tv(getContext(), "不同平台的简介口径与标签数量不同；进入平台详情后，可基于这部作品生成对应版本的作品简介、标签与材料清单。", 12, C.MUTED, 0);
        hint.setLineSpacing(dp(4), 1f);
        page.addView(hint, Ui.matchWrap(9));
        return sv;
    }

    private void addInfoRow(LinearLayout parent, String key, String value, boolean emphasize) {
        LinearLayout row = Ui.row(getContext());
        row.setPadding(0, dp(12), 0, 0);
        TextView k = Ui.tv(getContext(), key, 12, C.MUTED, 0);
        k.setMinWidth(dp(76));
        row.addView(k);
        TextView v = Ui.tv(getContext(), TextUtils.isEmpty(value) ? "—" : value, emphasize ? 15 : 13, emphasize ? C.INK : C.INK_SOFT, emphasize ? 3 : 0);
        v.setLineSpacing(dp(4), 1f);
        row.addView(v, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void pickPlatform() {
        List<PlatformGuides.PlatformGuide> guides = PlatformGuides.all();
        String[] names = new String[guides.size()];
        for (int i = 0; i < guides.size(); i++) names[i] = guides.get(i).name + " · " + guides.get(i).modelLabel;
        new AlertDialog.Builder(getContext())
                .setTitle("选择目标平台")
                .setItems(names, (dialog, which) -> act().openPlatform(guides.get(which).key))
                .setNegativeButton("取消", null)
                .show();
    }

    // ==================== 大纲图 ====================

    private ScrollView buildOutlineTab() {
        ScrollView sv = pageWrap();
        LinearLayout page = pageFrom(sv);

        // 预览卡
        LinearLayout previewCard = Ui.card(getContext(), 14);
        LinearLayout head = Ui.row(getContext());
        head.addView(sectionTitle(null, "作品大纲图", "1080 × 1440"));
        previewCard.addView(head);

        TextView styleHint = Ui.tv(getContext(), "选择视觉主题", 12, C.MUTED, 0);
        previewCard.addView(styleHint, Ui.matchWrap(14));
        outlineStyleFlow = new FlowLayout(getContext());
        outlineStyleFlow.setGaps(dp(8), dp(8));
        previewCard.addView(outlineStyleFlow, Ui.matchWrap(8));

        outlinePreview = new ImageView(getContext());
        outlinePreview.setAdjustViewBounds(true);
        outlinePreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        outlinePreview.setBackground(Ui.shapeStroke(C.BG, 14, C.LINE, 1));
        outlinePreview.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams plp = Ui.matchWrap(14);
        previewCard.addView(outlinePreview, plp);

        page.addView(previewCard, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        refreshOutlineStyles();
        refreshOutlineImage();

        TextView exportPng = Ui.buttonPrimary(getContext(), "导出 / 分享大纲图 PNG");
        page.addView(exportPng, Ui.matchWrap(14));
        exportPng.setOnClickListener(v -> {
            try {
                Bitmap bmp = outlineBitmap;
                if (bmp == null || bmp.isRecycled()) bmp = OutlineImageRenderer.render(project, outlineStyle);
                ExportManager.exportPng(getContext(), project.title + "-分章大纲.png", bmp);
            } catch (Exception e) {
                toast("导出失败：" + e.getMessage());
            }
        });
        TextView hint = Ui.tv(getContext(), "竖版 3:4 长图，适合作为作品封面、大纲图或社媒配图。图片在本机绘制，可反复更换主题导出；平台投稿以官方后台上传要求为准。", 12, C.MUTED, 0);
        hint.setLineSpacing(dp(4), 1f);
        page.addView(hint, Ui.matchWrap(9));

        // 分章大纲列表
        page.addView(sectionTitle("纲", "分章大纲", project.outline.size() + " 章"), Ui.matchWrap(24));
        for (int i = 0; i < project.outline.size(); i++) {
            NovelProject.ChapterOutline o = project.outline.get(i);
            LinearLayout card = Ui.card(getContext(), 16);
            LinearLayout row = Ui.row(getContext());
            row.setGravity(Gravity.TOP);
            TextView idx = Ui.tv(getContext(), String.format(java.util.Locale.CHINA, "%02d", i + 1), 12, C.ACCENT, 4);
            idx.setGravity(Gravity.CENTER);
            idx.setBackground(Ui.shape(C.ACCENT_SOFT, 9));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(32), dp(28));
            ilp.rightMargin = dp(10);
            row.addView(idx, ilp);
            TextView title = Ui.tv(getContext(), o.title, 15, C.INK, 3);
            title.setLineSpacing(dp(4), 1f);
            row.addView(title, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);

            addOutlineLine(card, "核心事件", o.summary, C.INK_SOFT);
            if (!TextUtils.isEmpty(o.purpose)) addOutlineLine(card, "叙事作用", o.purpose, C.MUTED);
            if (!TextUtils.isEmpty(o.hook)) addOutlineLine(card, "章末钩子", o.hook, C.ACCENT_DARK);
            page.addView(card, Ui.matchWrap(12));
        }
        return sv;
    }

    private void addOutlineLine(LinearLayout parent, String label, String text, int color) {
        TextView t = Ui.tv(getContext(), label + "｜" + text, 13, color, 0);
        t.setLineSpacing(dp(5), 1f);
        LinearLayout.LayoutParams lp = Ui.matchWrap(10);
        parent.addView(t, lp);
    }

    private void refreshOutlineStyles() {
        if (outlineStyleFlow == null) return;
        outlineStyleFlow.removeAllViews();
        for (int i = 0; i < OutlineImageRenderer.STYLE_KEYS.length; i++) {
            final String key = OutlineImageRenderer.STYLE_KEYS[i];
            TextView chip = Ui.chip(getContext(), OutlineImageRenderer.STYLE_NAMES[i], key.equals(outlineStyle));
            chip.setOnClickListener(v -> {
                if (key.equals(outlineStyle)) return;
                outlineStyle = key;
                act().prefs.setOutlineStyle(key);
                refreshOutlineStyles();
                refreshOutlineImage();
            });
            outlineStyleFlow.addView(chip);
        }
    }

    private void refreshOutlineImage() {
        if (outlinePreview == null) return;
        Bitmap old = outlineBitmap;
        outlineBitmap = OutlineImageRenderer.render(project, outlineStyle);
        outlinePreview.setImageBitmap(outlineBitmap);
        if (old != null && old != outlineBitmap && !old.isRecycled()) old.recycle();
    }

    // ==================== 写作思路 ====================

    private ScrollView buildAdviceTab() {
        ScrollView sv = pageWrap();
        LinearLayout page = pageFrom(sv);

        LinearLayout banner = Ui.column(getContext());
        banner.setPadding(dp(16), dp(15), dp(16), dp(15));
        banner.setBackground(Ui.shapeStroke(C.GOLD_SOFT, 18, 0xFFE6D3B2, 1));
        TextView bTitle = Ui.tv(getContext(), "正文归正文，思路归思路", 16, 0xFF5F4521, 3);
        banner.addView(bTitle);
        TextView bSub = Ui.tv(getContext(), "本页整理人物、结构、伏笔与节奏等创作说明，与小说正文分开成册，方便改稿与和编辑沟通。导出时同样生成独立的 Word 文档。", 13, 0xFF7A6038, 0);
        bSub.setLineSpacing(dp(5), 1f);
        banner.addView(bSub, Ui.matchWrap(7));
        page.addView(banner);

        LinearLayout actions = Ui.row(getContext());
        TextView exportWord = Ui.buttonPrimary(getContext(), "导出写作思路 Word");
        actions.addView(exportWord, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(new View(getContext()), Ui.mp(dp(10), 1));
        TextView copyPlan = Ui.buttonSecondary(getContext(), "复制思路");
        actions.addView(copyPlan);
        page.addView(actions, Ui.matchWrap(14));

        exportWord.setOnClickListener(v -> {
            try {
                byte[] data = DocxExporter.writingPlanDocx(project);
                ExportManager.exportDocx(getContext(), project.title + "-写作思路.docx", data);
            } catch (Exception e) {
                toast("导出失败：" + e.getMessage());
            }
        });
        copyPlan.setOnClickListener(v -> copyToClipboard("写作思路", buildPlanPlainText()));

        TextView hint = Ui.tv(getContext(), "文档含封面、动态目录、创作维度分节与「分章大纲速览」附录，可直接打印或发给编辑。", 12, C.MUTED, 0);
        hint.setLineSpacing(dp(4), 1f);
        page.addView(hint, Ui.matchWrap(9));

        // 创作维度
        page.addView(sectionTitle("思", "创作思路", project.writingPlan.size() + " 节"), Ui.matchWrap(24));
        if (project.writingPlan.isEmpty()) {
            page.addView(Ui.tv(getContext(), "这部作品还没有写作思路内容。", 14, C.MUTED, 0), Ui.matchWrap(12));
        }
        for (int i = 0; i < project.writingPlan.size(); i++) {
            NovelProject.PlanSection s = project.writingPlan.get(i);
            LinearLayout card = Ui.card(getContext(), 17);
            LinearLayout head = Ui.row(getContext());
            View bar = new View(getContext());
            bar.setBackground(Ui.shape(C.ACCENT, 2));
            LinearLayout.LayoutParams barlp = new LinearLayout.LayoutParams(dp(4), dp(17));
            barlp.rightMargin = dp(10);
            head.addView(bar, barlp);
            TextView title = Ui.tv(getContext(), s.heading, 17, C.INK, 3);
            head.addView(title, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(head);

            String[] lines = s.content == null ? new String[0] : s.content.trim().split("\n+");
            for (String line : lines) {
                String tline = line.trim();
                if (tline.isEmpty()) continue;
                TextView body = Ui.tv(getContext(), tline, 14.5f, C.INK_SOFT, 0);
                body.setLineSpacing(dp(7), 1f);
                card.addView(body, Ui.matchWrap(11));
            }
            page.addView(card, Ui.matchWrap(12));
        }

        // 分章大纲速览
        page.addView(sectionTitle("附", "分章大纲速览", "与大纲图内容一致"), Ui.matchWrap(24));
        for (int i = 0; i < project.outline.size(); i++) {
            NovelProject.ChapterOutline o = project.outline.get(i);
            LinearLayout card = Ui.card(getContext(), 16);
            TextView title = Ui.tv(getContext(), o.title, 15, C.INK, 3);
            card.addView(title);
            addOutlineLine(card, "核心事件", o.summary, C.INK_SOFT);
            if (!TextUtils.isEmpty(o.purpose)) addOutlineLine(card, "叙事作用", o.purpose, C.MUTED);
            if (!TextUtils.isEmpty(o.hook)) addOutlineLine(card, "章末钩子", o.hook, C.ACCENT_DARK);
            page.addView(card, Ui.matchWrap(12));
        }

        TextView aiNote = Ui.tv(getContext(), "写作思路与正文均为 AI 辅助生成的创作草稿。请结合个人经历、语感与价值判断进行人工修改后再发布或投稿。", 11, C.MUTED_LIGHT, 0);
        aiNote.setLineSpacing(dp(4), 1f);
        page.addView(aiNote, Ui.matchWrap(18));
        return sv;
    }

    private String buildPlanPlainText() {
        StringBuilder sb = new StringBuilder();
        sb.append("《").append(project.title).append("》写作思路\n\n");
        sb.append("核心卖点：").append(project.logline).append("\n\n");
        for (NovelProject.PlanSection s : project.writingPlan) {
            sb.append(s.heading).append("\n").append(s.content).append("\n\n");
        }
        sb.append("附录：分章大纲速览\n");
        for (int i = 0; i < project.outline.size(); i++) {
            NovelProject.ChapterOutline o = project.outline.get(i);
            sb.append(i + 1).append(". ").append(o.title).append("\n核心事件：").append(o.summary).append("\n");
            if (!TextUtils.isEmpty(o.purpose)) sb.append("叙事作用：").append(o.purpose).append("\n");
            if (!TextUtils.isEmpty(o.hook)) sb.append("章末钩子：").append(o.hook).append("\n");
            sb.append("\n");
        }
        return sb.toString();
    }

    private void copyToClipboard(String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            toast("已复制" + label);
        } catch (Exception e) {
            toast("复制失败：" + e.getMessage());
        }
    }
}