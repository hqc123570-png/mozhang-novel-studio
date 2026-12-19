package com.mozhang.novel;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

/** 创作台：输入标题、主要内容、目标读者，选择类型与体量，一键生成。 */
public class HomeFragment extends BaseFragment {
    private static final String[] GENRES = {"都市奇幻", "悬疑推理", "古代言情", "科幻末日", "现实成长", "玄幻修仙"};
    private static final int[] CHAPTER_OPTIONS = {6, 10, 12};
    private static final int[] WORD_OPTIONS = {800, 1200, 1600};

    private EditText titleEt, ideaEt, audienceEt;
    private FlowLayout genreFlow, chapterFlow, wordFlow;
    private TextView enginePill;
    private String selectedGenre = "都市奇幻";
    private int selectedChapters = 6;
    private int selectedWords = 1200;

    @Override
    public boolean showBottomNav() {
        return true;
    }

    @Override
    public String tabKey() {
        return "home";
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        Prefs prefs = act().prefs;
        selectedGenre = prefs.draftGenre();
        if (selectedGenre == null || selectedGenre.isEmpty()) selectedGenre = "都市奇幻";
        selectedChapters = prefs.draftChapters();
        selectedWords = prefs.draftWords();

        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(16), dp(20), dp(28));

        // 品牌栏
        LinearLayout brandRow = Ui.row(getContext());
        TextView seal = Ui.tv(getContext(), "墨", 19, C.WHITE, 3);
        seal.setGravity(Gravity.CENTER);
        seal.setBackground(Ui.shape(C.TEAL_DARK, 11));
        brandRow.addView(seal, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout brandCol = Ui.column(getContext());
        brandCol.setPadding(dp(10), 0, 0, 0);
        brandCol.addView(Ui.tv(getContext(), "墨章 · AI 小说工坊", 15, C.INK, 3));
        TextView tiny = Ui.tv(getContext(), "MOZHANG NOVEL STUDIO", 9, C.MUTED_LIGHT, 4);
        tiny.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(3);
        brandCol.addView(tiny, tlp);
        brandRow.addView(brandCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        enginePill = Ui.tv(getContext(), "", 12, C.TEAL_DARK, 4);
        enginePill.setPadding(dp(12), dp(8), dp(12), dp(8));
        enginePill.setBackground(Ui.rippleStroke(C.SURFACE, 18, C.LINE, 1, 0x1A2F6B62));
        enginePill.setOnClickListener(v -> act().showTab("settings"));
        brandRow.addView(enginePill);
        page.addView(brandRow);

        // 主标题
        TextView hero = Ui.tv(getContext(), "把脑海里的故事，\n写成一部小说。", 29, C.INK, 3);
        hero.setLineSpacing(dp(7), 1f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(22);
        page.addView(hero, hlp);

        TextView heroSub = Ui.tv(getContext(), "给出标题、主要内容与目标读者，墨章会生成小说正文、作品简介、标签、分章大纲图和写作思路，并按平台整理投稿流程。", 14, C.MUTED, 0);
        heroSub.setLineSpacing(dp(6), 1f);
        LinearLayout.LayoutParams hslp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hslp.topMargin = dp(10);
        page.addView(heroSub, hslp);

        // 创作表单卡片
        LinearLayout card = Ui.card(getContext(), 18);
        LinearLayout.LayoutParams clp = Ui.matchWrap(20);
        page.addView(card, clp);

        LinearLayout cardHead = Ui.row(getContext());
        TextView cardTitle = Ui.tv(getContext(), "给作品一个起点", 17, C.INK, 3);
        cardHead.addView(cardTitle);
        cardHead.addView(new View(getContext()), Ui.mp(0, 1, 1f));
        TextView stepTag = Ui.tv(getContext(), "3 项必填", 11, C.ACCENT, 4);
        stepTag.setPadding(dp(9), dp(5), dp(9), dp(5));
        stepTag.setBackground(Ui.shape(C.ACCENT_SOFT, 10));
        cardHead.addView(stepTag);
        card.addView(cardHead);

        card.addView(label("作品标题", "主角的故事叫什么名字", true), Ui.matchWrap(16));
        titleEt = Ui.input(getContext(), "例如：雾港来信", 1);
        card.addView(titleEt, Ui.matchWrap(8));

        card.addView(label("主要内容", "用几句话写清主角、异常、冲突与期待", true), Ui.matchWrap(16));
        ideaEt = Ui.input(getContext(), "例如：失业的旧书修复师回到海港小城，在停摆的座钟里发现一封寄给十年后自己的信……", 4);
        card.addView(ideaEt, Ui.matchWrap(8));

        card.addView(label("目标读者", "写给谁看？他们的阅读偏好是什么？", true), Ui.matchWrap(16));
        audienceEt = Ui.input(getContext(), "例如：18–30 岁喜欢轻悬疑、治愈成长与海港氛围的读者", 2);
        card.addView(audienceEt, Ui.matchWrap(8));

        card.addView(label("作品类型", "选一个最贴近的主类型，大纲会按它调整叙事节奏", false), Ui.matchWrap(18));
        genreFlow = new FlowLayout(getContext());
        genreFlow.setGaps(dp(8), dp(8));
        card.addView(genreFlow, Ui.matchWrap(8));
        refreshGenre();

        card.addView(label("规划章节数", "离线引擎支持 6 / 10 / 12 章", false), Ui.matchWrap(18));
        chapterFlow = new FlowLayout(getContext());
        chapterFlow.setGaps(dp(8), dp(8));
        card.addView(chapterFlow, Ui.matchWrap(8));
        refreshChapters();

        card.addView(label("每章目标字数", "实际字数会略有浮动", false), Ui.matchWrap(18));
        wordFlow = new FlowLayout(getContext());
        wordFlow.setGaps(dp(8), dp(8));
        card.addView(wordFlow, Ui.matchWrap(8));
        refreshWords();

        // 主按钮
        TextView startBtn = Ui.buttonPrimary(getContext(), "开始创作，生成我的小说");
        LinearLayout.LayoutParams blp = Ui.matchWrap(22);
        page.addView(startBtn, blp);
        startBtn.setOnClickListener(v -> startCreate());

        // 示例按钮
        TextView sampleBtn = Ui.buttonSecondary(getContext(), "一键体验示例：《雾港来信》 · 6 章 · 约 7200 字");
        LinearLayout.LayoutParams slp = Ui.matchWrap(10);
        page.addView(sampleBtn, slp);
        sampleBtn.setOnClickListener(v -> fillSampleAndStart());

        TextView sampleNote = Ui.tv(getContext(), "示例使用内置精修样稿，离线即可完整跑通生成、导出与平台投稿流程。", 12, C.MUTED, 0);
        sampleNote.setGravity(Gravity.CENTER);
        page.addView(sampleNote, Ui.matchWrap(8));

        // 产出物预览
        page.addView(sectionTitle("产出", "写完之后，你会得到", null), Ui.matchWrap(28));
        LinearLayout row1 = Ui.row(getContext());
        row1.addView(miniCard("01", "小说正文", "分章生成，可导出 Word\n或直接分享", C.TEAL_SOFT, C.TEAL_DARK));
        row1.addView(new View(getContext()), Ui.mp(dp(12), 1));
        row1.addView(miniCard("02", "简介与标签", "作品简介、类型标签\n按平台适配投稿文案", C.ACCENT_SOFT, C.ACCENT));
        page.addView(row1, Ui.matchWrap(12));

        LinearLayout row2 = Ui.row(getContext());
        row2.addView(miniCard("03", "分章大纲图", "1080×1440 竖版长图\n三种主题可切换", C.GOLD_SOFT, 0xFF8A642C));
        row2.addView(new View(getContext()), Ui.mp(dp(12), 1));
        row2.addView(miniCard("04", "写作思路", "人物、结构、伏笔、节奏\n单独成册的 Word 文档", C.TEAL_SOFT, C.TEAL_DARK));
        page.addView(row2, Ui.matchWrap(12));

        // 平台入口提示
        LinearLayout platformHint = Ui.row(getContext());
        platformHint.setPadding(dp(16), dp(14), dp(16), dp(14));
        platformHint.setBackground(Ui.rippleStroke(C.SURFACE, 18, C.LINE, 1, 0x1A2F6B62));
        LinearLayout phCol = Ui.column(getContext());
        phCol.addView(Ui.tv(getContext(), "写完后去哪里投稿？", 14, C.INK, 4));
        TextView phs = Ui.tv(getContext(), "已整理番茄、起点、七猫、晋江、知乎盐言、豆瓣阅读 6 家平台的简化上架 / 签约流程。", 12, C.MUTED, 0);
        LinearLayout.LayoutParams phslp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        phslp.topMargin = dp(4);
        phCol.addView(phs, phslp);
        platformHint.addView(phCol, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView go = Ui.tv(getContext(), "查看 ›", 13, C.TEAL_DARK, 4);
        go.setPadding(dp(10), 0, 0, 0);
        platformHint.addView(go);
        platformHint.setOnClickListener(v -> act().showTab("platforms"));
        page.addView(platformHint, Ui.matchWrap(18));

        // 内置资源官入口
        LinearLayout botHint = Ui.row(getContext());
        botHint.setPadding(dp(16), dp(14), dp(16), dp(14));
        botHint.setBackground(Ui.rippleStroke(C.GOLD_SOFT, 18, 0xFFE7D4B4, 1, 0x1A2F6B62));
        TextView botSeal = Ui.tv(getContext(), "寻", 15, C.WHITE, 3);
        botSeal.setGravity(Gravity.CENTER);
        botSeal.setBackground(Ui.shape(C.TEAL_DARK, 9));
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(dp(32), dp(32));
        bslp.rightMargin = dp(11);
        botHint.addView(botSeal, bslp);
        LinearLayout bhCol = Ui.column(getContext());
        bhCol.addView(Ui.tv(getContext(), "墨寻 · 资源官（内置机器人）", 14, C.INK, 4));
        TextView bhs = Ui.tv(getContext(), "联网找官方免费 API 额度、Key 申请入口与 GitHub 开源工具；不内置、不共享他人密钥。", 12, 0xFF80663B, 0);
        LinearLayout.LayoutParams bhslp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bhslp.topMargin = dp(4);
        bhCol.addView(bhs, bhslp);
        botHint.addView(bhCol, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView goBot = Ui.tv(getContext(), "去检索 ›", 13, C.TEAL_DARK, 4);
        goBot.setPadding(dp(10), 0, 0, 0);
        botHint.addView(goBot);
        botHint.setOnClickListener(v -> act().showTab("resources"));
        page.addView(botHint, Ui.matchWrap(12));

        TextView legal = Ui.tv(getContext(), "你的创意与作品保存在本机；未开启云端引擎时不会联网。AI 生成内容为创作草稿，请人工润色后发布，平台规则以官方作者后台为准。", 11, C.MUTED_LIGHT, 0);
        legal.setLineSpacing(dp(4), 1f);
        page.addView(legal, Ui.matchWrap(16));

        restoreDraft(prefs);
        refreshEnginePill();
        return scrollWrap(page, false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (enginePill != null) refreshEnginePill();
    }

    private void refreshEnginePill() {
        if (enginePill == null) return;
        EngineConfig cfg = act().prefs.loadEngine();
        enginePill.setText(cfg.useCloud ? "云端 · " + cfg.providerName : "离线引擎 · 免联网");
        enginePill.setTextColor(cfg.useCloud ? C.ACCENT : C.TEAL_DARK);
    }

    private View label(String main, String hint, boolean required) {
        LinearLayout col = Ui.column(getContext());
        LinearLayout row = Ui.row(getContext());
        TextView t = Ui.tv(getContext(), main, 14, C.INK_SOFT, 4);
        row.addView(t);
        if (required) {
            TextView star = Ui.tv(getContext(), " *", 14, C.ACCENT, 4);
            row.addView(star);
        }
        col.addView(row);
        TextView h = Ui.tv(getContext(), hint, 11, C.MUTED_LIGHT, 0);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(3);
        col.addView(h, hlp);
        return col;
    }

    private void refreshGenre() {
        if (genreFlow == null) return;
        genreFlow.removeAllViews();
        for (String g : GENRES) {
            TextView chip = Ui.chip(getContext(), g, g.equals(selectedGenre));
            chip.setOnClickListener(v -> {
                selectedGenre = g;
                refreshGenre();
            });
            genreFlow.addView(chip);
        }
    }

    private void refreshChapters() {
        if (chapterFlow == null) return;
        chapterFlow.removeAllViews();
        for (int n : CHAPTER_OPTIONS) {
            TextView chip = Ui.chip(getContext(), n + " 章", n == selectedChapters);
            chip.setOnClickListener(v -> {
                selectedChapters = n;
                refreshChapters();
            });
            chapterFlow.addView(chip);
        }
    }

    private void refreshWords() {
        if (wordFlow == null) return;
        wordFlow.removeAllViews();
        for (int n : WORD_OPTIONS) {
            TextView chip = Ui.chip(getContext(), "每章约 " + n + " 字", n == selectedWords);
            chip.setOnClickListener(v -> {
                selectedWords = n;
                refreshWords();
            });
            wordFlow.addView(chip);
        }
    }

    private View miniCard(String num, String title, String sub, int iconBg, int iconFg) {
        LinearLayout card = Ui.column(getContext());
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(Ui.shapeStroke(C.SURFACE, 18, C.LINE, 1));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        card.setLayoutParams(clp);

        TextView badge = Ui.tv(getContext(), num, 11, iconFg, 4);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.shape(iconBg, 9));
        card.addView(badge, new LinearLayout.LayoutParams(dp(30), dp(26)));
        TextView t = Ui.tv(getContext(), title, 15, C.INK, 3);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(10);
        card.addView(t, tlp);
        TextView s = Ui.tv(getContext(), sub, 11, C.MUTED, 0);
        s.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(5);
        card.addView(s, slp);
        return card;
    }

    private void restoreDraft(Prefs prefs) {
        String t = prefs.draftTitle();
        String i = prefs.draftIdea();
        String a = prefs.draftAudience();
        if (t != null) titleEt.setText(t);
        if (i != null) ideaEt.setText(i);
        if (a != null) audienceEt.setText(a);
        boolean chapterOk = false;
        for (int n : CHAPTER_OPTIONS) if (n == selectedChapters) chapterOk = true;
        if (!chapterOk) selectedChapters = 6;
        boolean wordOk = false;
        for (int n : WORD_OPTIONS) if (n == selectedWords) wordOk = true;
        if (!wordOk) selectedWords = 1200;
        boolean genreOk = false;
        for (String g : GENRES) if (g.equals(selectedGenre)) genreOk = true;
        if (!genreOk) selectedGenre = "都市奇幻";
        refreshGenre();
        refreshChapters();
        refreshWords();
    }

    private void saveDraft() {
        act().prefs.saveDraft(titleEt.getText().toString().trim(), ideaEt.getText().toString().trim(),
                audienceEt.getText().toString().trim(), selectedGenre, selectedChapters, selectedWords);
    }

    private void fillSampleAndStart() {
        titleEt.setText(SampleNovel.TITLE);
        ideaEt.setText(SampleNovel.IDEA);
        audienceEt.setText(SampleNovel.AUDIENCE);
        selectedGenre = SampleNovel.GENRE;
        selectedChapters = 6;
        selectedWords = 1200;
        refreshGenre();
        refreshChapters();
        refreshWords();
        startCreate();
    }

    private void startCreate() {
        String title = titleEt.getText().toString().trim();
        String idea = ideaEt.getText().toString().trim();
        String audience = audienceEt.getText().toString().trim();
        if (title.isEmpty()) {
            toast("请先填写作品标题");
            titleEt.requestFocus();
            return;
        }
        if (idea.isEmpty()) {
            toast("请用几句话写下主要内容");
            ideaEt.requestFocus();
            return;
        }
        if (idea.length() < 10) {
            toast("主要内容再具体一点：主角是谁、遇到了什么异常？");
            ideaEt.requestFocus();
            return;
        }
        if (audience.isEmpty()) {
            toast("请填写目标读者，例如年龄、阅读偏好");
            audienceEt.requestFocus();
            return;
        }
        saveDraft();

        NovelProject seed = new NovelProject();
        seed.title = title;
        seed.idea = idea;
        seed.audience = audience;
        seed.genre = selectedGenre;
        seed.chapterCount = selectedChapters;
        seed.wordsPerChapter = selectedWords;

        EngineConfig cfg = act().prefs.loadEngine();
        if (cfg.useCloud && !cfg.isValidCloud()) {
            toast("云端引擎尚未填写完整，请到「我的」补全，或先切换为离线引擎");
            return;
        }
        act().openGeneration(seed.toJson().toString());
    }
}