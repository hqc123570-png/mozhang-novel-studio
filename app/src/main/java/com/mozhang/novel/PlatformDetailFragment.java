package com.mozhang.novel;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.List;

/** 单个平台的简化上架 / 签约流程、材料清单、官方入口，以及基于当前作品的一键投稿资料包。 */
public class PlatformDetailFragment extends BaseFragment {
    private static final String ARG_KEY = "key";
    private PlatformGuides.PlatformGuide guide;

    public static PlatformDetailFragment newInstance(String key) {
        PlatformDetailFragment f = new PlatformDetailFragment();
        Bundle b = new Bundle();
        b.putString(ARG_KEY, key);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        String key = getArguments() == null ? "" : getArguments().getString(ARG_KEY);
        guide = PlatformGuides.find(key);
        if (guide == null) guide = PlatformGuides.all().get(0);

        LinearLayout root = Ui.column(getContext());
        root.setBackgroundColor(C.BG);
        root.addView(topBar(guide.name, guide.modelLabel + " · 简化上架流程"));

        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(6), dp(20), dp(32));

        // 平台头图卡
        LinearLayout hero = Ui.column(getContext());
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setBackground(Ui.shape(guide.accent, 22));
        LinearLayout heroTop = Ui.row(getContext());
        TextView badge = Ui.tv(getContext(), guide.badge, 23, guide.accent, 3);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.shape(C.WHITE, 14));
        heroTop.addView(badge, new LinearLayout.LayoutParams(dp(50), dp(50)));
        LinearLayout hcol = Ui.column(getContext());
        hcol.setPadding(dp(12), 0, 0, 0);
        hcol.addView(Ui.tv(getContext(), guide.name, 23, C.WHITE, 3));
        TextView tl = Ui.tv(getContext(), guide.tagline, 12, 0xE6FFFFFF, 0);
        hcol.addView(tl, Ui.matchWrap(5));
        heroTop.addView(hcol, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hero.addView(heroTop);

        TextView fit = Ui.tv(getContext(), "适合题材：" + guide.fitFor, 13, C.WHITE, 0);
        fit.setLineSpacing(dp(4), 1f);
        hero.addView(fit, Ui.matchWrap(14));
        TextView positioning = Ui.tv(getContext(), guide.positioning, 12, 0xE6FFFFFF, 0);
        positioning.setLineSpacing(dp(4), 1f);
        hero.addView(positioning, Ui.matchWrap(8));
        page.addView(hero);

        // 当前作品 & 投稿资料包
        NovelProject project = resolveProject();
        if (project != null) {
            final NovelProject work = project;
            PlatformGuides.SubmissionPackage sp = PlatformGuides.buildPackage(project, guide);

            LinearLayout match = Ui.card(getContext(), 17);
            LinearLayout mh = Ui.row(getContext());
            mh.addView(Ui.tv(getContext(), "当前作品 · 平台适配", 12, C.ACCENT, 4));
            mh.addView(new View(getContext()), Ui.mp(0, 1, 1f));
            TextView openWork = Ui.tv(getContext(), "打开作品 ›", 12, C.TEAL_DARK, 4);
            openWork.setOnClickListener(v -> act().openWork(work.id));
            mh.addView(openWork);
            match.addView(mh);

            TextView wt = Ui.tv(getContext(), "《" + project.title + "》", 19, C.INK, 3);
            match.addView(wt, Ui.matchWrap(10));
            TextView wmeta = Ui.tv(getContext(), project.genre + " · " + project.chapters.size() + " 章 · 约 " + project.getWordCount() + " 字 · 目标读者：" + project.audience, 12, C.MUTED, 0);
            wmeta.setLineSpacing(dp(4), 1f);
            match.addView(wmeta, Ui.matchWrap(6));

            TextView packTitle = Ui.tv(getContext(), "投稿定位", 12, C.MUTED, 0);
            match.addView(packTitle, Ui.matchWrap(14));
            TextView pos = Ui.tv(getContext(), sp.positioning, 13, C.INK_SOFT, 0);
            pos.setLineSpacing(dp(5), 1f);
            match.addView(pos, Ui.matchWrap(5));

            TextView synLabel = Ui.tv(getContext(), "本平台版作品简介", 12, C.MUTED, 0);
            match.addView(synLabel, Ui.matchWrap(14));
            TextView syn = Ui.tv(getContext(), sp.synopsis, 13.5f, C.INK_SOFT, 2);
            syn.setLineSpacing(dp(6), 1f);
            match.addView(syn, Ui.matchWrap(5));

            TextView tagLabel = Ui.tv(getContext(), "本平台版作品标签", 12, C.MUTED, 0);
            match.addView(tagLabel, Ui.matchWrap(14));
            FlowLayout tf = new FlowLayout(getContext());
            tf.setGaps(dp(7), dp(7));
            for (String t : sp.tags) tf.addView(Ui.tag(getContext(), t));
            match.addView(tf, Ui.matchWrap(6));

            match.addView(Ui.tv(getContext(), "投稿前检查清单", 12, C.MUTED, 0), Ui.matchWrap(15));
            for (int i = 0; i < sp.checklist.size(); i++) {
                match.addView(checkRow(sp.checklist.get(i)), Ui.matchWrap(7));
            }
            if (!TextUtils.isEmpty(sp.extraAdvice)) {
                TextView extra = Ui.tv(getContext(), sp.extraAdvice, 12, C.MUTED, 0);
                extra.setLineSpacing(dp(4), 1f);
                match.addView(extra, Ui.matchWrap(11));
            }

            TextView exportPack = Ui.buttonAccent(getContext(), "导出本平台投稿资料包 Word");
            match.addView(exportPack, Ui.matchWrap(15));
            exportPack.setOnClickListener(v -> {
                try {
                    PlatformGuides.SubmissionPackage fresh = PlatformGuides.buildPackage(work, guide);
                    byte[] data = DocxExporter.submissionPackageDocx(work, guide, fresh);
                    ExportManager.exportDocx(getContext(), work.title + "-" + guide.name + "-投稿资料包.docx", data);
                } catch (Exception e) {
                    toast("导出失败：" + e.getMessage());
                }
            });
            TextView packNote = Ui.tv(getContext(), "资料包内含：投稿定位、作品信息卡、本平台版简介与标签、简化流程、材料清单与官方来源。", 11, C.MUTED_LIGHT, 0);
            packNote.setLineSpacing(dp(4), 1f);
            match.addView(packNote, Ui.matchWrap(8));

            page.addView(match, Ui.matchWrap(16));
        } else {
            LinearLayout noWork = Ui.card(getContext(), 17);
            noWork.addView(Ui.tv(getContext(), "还没有当前作品", 16, C.INK, 3));
            TextView s = Ui.tv(getContext(), "先创作一部小说，这里会自动按「" + guide.name + "」的简介口径与标签规则生成适配版本，并可一键导出投稿资料包 Word。", 13, C.MUTED, 0);
            s.setLineSpacing(dp(5), 1f);
            noWork.addView(s, Ui.matchWrap(8));
            TextView go = Ui.buttonPrimary(getContext(), "去创作台写一部作品");
            noWork.addView(go, Ui.matchWrap(14));
            go.setOnClickListener(v -> act().showTab("home"));
            page.addView(noWork, Ui.matchWrap(16));
        }

        // 平台口径速记
        page.addView(sectionTitle("记", "平台口径速记", null), Ui.matchWrap(24));
        LinearLayout note = Ui.card(getContext(), 17);
        note.addView(noteBlock("简介怎么写", guide.synopsisHint));
        note.addView(noteBlock("标签怎么选", guide.tagHint));
        note.addView(noteBlock("字数与门槛", guide.openingHint));
        page.addView(note, Ui.matchWrap(12));

        // 简化流程
        page.addView(sectionTitle("程", "简化上架 / 签约流程", "共 " + guide.steps.size() + " 步"), Ui.matchWrap(24));
        LinearLayout flowCard = Ui.card(getContext(), 17);
        for (int i = 0; i < guide.steps.size(); i++) {
            PlatformGuides.Step s = guide.steps.get(i);
            LinearLayout row = Ui.row(getContext());
            row.setGravity(Gravity.TOP);
            LinearLayout.LayoutParams rowlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowlp.topMargin = i > 0 ? dp(16) : 0;
            flowCard.addView(row, rowlp);
            TextView num = Ui.tv(getContext(), String.valueOf(i + 1), 12, C.WHITE, 4);
            num.setGravity(Gravity.CENTER);
            num.setBackground(Ui.shape(guide.accent, 14));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(dp(28), dp(28));
            nlp.rightMargin = dp(11);
            row.addView(num, nlp);
            LinearLayout col = Ui.column(getContext());
            TextView st = Ui.tv(getContext(), s.title, 15, C.INK, 4);
            col.addView(st);
            TextView sd = Ui.tv(getContext(), s.detail, 13, C.INK_SOFT, 0);
            sd.setLineSpacing(dp(6), 1f);
            col.addView(sd, Ui.matchWrap(5));
            row.addView(col, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        page.addView(flowCard, Ui.matchWrap(12));

        // 材料清单
        page.addView(sectionTitle("材", "需要准备的材料", null), Ui.matchWrap(24));
        LinearLayout matCard = Ui.card(getContext(), 17);
        for (int i = 0; i < guide.materials.size(); i++) {
            TextView row = Ui.tv(getContext(), "□  " + guide.materials.get(i), 13.5f, C.INK_SOFT, 0);
            row.setLineSpacing(dp(5), 1f);
            if (i > 0) matCard.addView(row, Ui.matchWrap(10));
            else matCard.addView(row);
        }
        page.addView(matCard, Ui.matchWrap(12));

        // 避坑提示
        if (!guide.tips.isEmpty()) {
            page.addView(sectionTitle("醒", "投稿避坑提示", null), Ui.matchWrap(24));
            LinearLayout tipsCard = Ui.card(getContext(), 17);
            for (int i = 0; i < guide.tips.size(); i++) {
                TextView tip = Ui.tv(getContext(), "·  " + guide.tips.get(i), 13, C.INK_SOFT, 0);
                tip.setLineSpacing(dp(5), 1f);
                if (i > 0) tipsCard.addView(tip, Ui.matchWrap(10));
                else tipsCard.addView(tip);
            }
            page.addView(tipsCard, Ui.matchWrap(12));
        }

        // 官方入口与来源
        page.addView(sectionTitle("源", "官方入口与参考来源", null), Ui.matchWrap(24));
        LinearLayout srcCard = Ui.card(getContext(), 17);
        TextView official = Ui.tv(getContext(), guide.officialLabel + "  ↗", 14, C.TEAL_DARK, 4);
        official.setPadding(dp(12), dp(11), dp(12), dp(11));
        official.setBackground(Ui.ripple(C.TEAL_SOFT, 12, 0x1A2F6B62));
        official.setOnClickListener(v -> openUrl(guide.officialUrl));
        srcCard.addView(official);
        TextView url = Ui.tv(getContext(), guide.officialUrl, 11, C.MUTED, 0);
        srcCard.addView(url, Ui.matchWrap(8));
        TextView srcLabel = Ui.tv(getContext(), "参考来源（点击可打开）", 12, C.MUTED, 0);
        srcCard.addView(srcLabel, Ui.matchWrap(14));
        for (int i = 0; i < guide.sources.size(); i++) {
            final String s = guide.sources.get(i);
            TextView item = Ui.tv(getContext(), "· " + s, 11, C.TEAL, 0);
            item.setLineSpacing(dp(3), 1f);
            item.setOnClickListener(v -> openUrl(s));
            if (i > 0) srcCard.addView(item, Ui.matchWrap(7));
            else srcCard.addView(item, Ui.matchWrap(6));
        }
        page.addView(srcCard, Ui.matchWrap(12));

        TextView verified = Ui.tv(getContext(), "流程核对时间：" + PlatformGuides.VERIFIED + "。以上为公开信息的简化整理，非平台官方文件；签约门槛、审核时效与页面字段请以官方作者后台最新要求为准。", 11, C.MUTED_LIGHT, 0);
        verified.setLineSpacing(dp(4), 1f);
        page.addView(verified, Ui.matchWrap(16));

        ScrollView sv = scrollWrap(page, false);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private NovelProject resolveProject() {
        String id = act().prefs.selectedProjectId();
        NovelProject p = TextUtils.isEmpty(id) ? null : act().store.get(id);
        if (p == null) p = act().store.latest();
        return p;
    }

    private View noteBlock(String title, String body) {
        LinearLayout col = Ui.column(getContext());
        col.addView(Ui.tv(getContext(), title, 13, C.INK, 4));
        TextView b = Ui.tv(getContext(), body, 13, C.INK_SOFT, 0);
        b.setLineSpacing(dp(5), 1f);
        col.addView(b, Ui.matchWrap(5));
        return col;
    }

    private View checkRow(String text) {
        LinearLayout row = Ui.row(getContext());
        row.setGravity(Gravity.TOP);
        TextView dot = Ui.tv(getContext(), "□", 13, guide.accent, 4);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(20), ViewGroup.LayoutParams.WRAP_CONTENT);
        row.addView(dot, dlp);
        TextView t = Ui.tv(getContext(), text, 13, C.INK_SOFT, 0);
        t.setLineSpacing(dp(4), 1f);
        row.addView(t, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private void openUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            toast("无法打开链接，请复制到浏览器访问：" + url);
        }
    }
}