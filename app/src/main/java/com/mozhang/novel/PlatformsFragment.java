package com.mozhang.novel;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.List;

/** 平台页：六家主流小说平台的简化上架 / 签约流程入口。 */
public class PlatformsFragment extends BaseFragment {
    private LinearLayout listWrap;

    @Override
    public boolean showBottomNav() {
        return true;
    }

    @Override
    public String tabKey() {
        return "platforms";
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(18), dp(20), dp(28));

        page.addView(Ui.tv(getContext(), "按平台投稿", 27, C.INK, 3));
        TextView sub = Ui.tv(getContext(), "先选一家平台，查看简化上架 / 签约流程，再把当前作品一键整理成对应版本的简介、标签与投稿资料包。", 13, C.MUTED, 0);
        sub.setLineSpacing(dp(5), 1f);
        page.addView(sub, Ui.matchWrap(7));

        // 当前作品条
        listWrap = Ui.column(getContext());
        page.addView(listWrap, Ui.matchWrap(16));

        // 流程提示
        LinearLayout notice = Ui.column(getContext());
        notice.setPadding(dp(15), dp(13), dp(15), dp(13));
        notice.setBackground(Ui.shapeStroke(C.GOLD_SOFT, 16, 0xFFE7D4B4, 1));
        TextView nTitle = Ui.tv(getContext(), "简化参考 · 核对时间 " + PlatformGuides.VERIFIED, 12, 0xFF7A5A25, 4);
        notice.addView(nTitle);
        TextView nBody = Ui.tv(getContext(), "以下流程依据各平台官方作家专区 / 帮助中心公开信息整理，可能随政策调整；签约门槛、审核时效与展示规则一律以官方作者后台最新页面为准。", 12, 0xFF80663B, 0);
        nBody.setLineSpacing(dp(4), 1f);
        notice.addView(nBody, Ui.matchWrap(5));
        page.addView(notice, Ui.matchWrap(16));

        List<PlatformGuides.PlatformGuide> guides = PlatformGuides.all();
        page.addView(sectionTitle("台", "选择平台", guides.size() + " 家"), Ui.matchWrap(22));

        for (int i = 0; i < guides.size(); i++) {
            PlatformGuides.PlatformGuide g = guides.get(i);
            page.addView(buildPlatformCard(g), Ui.matchWrap(13));
        }

        TextView foot = Ui.tv(getContext(), "说明：本页只做公开流程整理与投稿资料辅助，不代表任何平台官方，也不提供代注册、代签约或保过服务。请通过官方入口操作，谨防付费代签骗局。", 11, C.MUTED_LIGHT, 0);
        foot.setLineSpacing(dp(4), 1f);
        page.addView(foot, Ui.matchWrap(18));

        return scrollWrap(page, false);
    }

    @Override
    public void onResume() {
        super.onResume();
        renderTop();
    }

    private void renderTop() {
        if (listWrap == null || !isAdded()) return;
        listWrap.removeAllViews();
        NovelProject p = null;
        String pid = act().prefs.selectedProjectId();
        if (!TextUtils.isEmpty(pid)) p = act().store.get(pid);
        if (p == null) p = act().store.latest();

        LinearLayout bar = Ui.row(getContext());
        bar.setPadding(dp(15), dp(13), dp(15), dp(13));
        bar.setBackground(Ui.rippleStroke(C.SURFACE, 16, C.LINE, 1, 0x1A2F6B62));
        if (p != null) {
            final String projectId = p.id;
            TextView dot = Ui.tv(getContext(), "当前作品", 10, C.WHITE, 4);
            dot.setPadding(dp(7), dp(4), dp(7), dp(4));
            dot.setBackground(Ui.shape(C.TEAL_DARK, 8));
            bar.addView(dot);
            LinearLayout col = Ui.column(getContext());
            col.setPadding(dp(10), 0, dp(6), 0);
            TextView t = Ui.tv(getContext(), "《" + p.title + "》", 14, C.INK, 3);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(t);
            col.addView(Ui.tv(getContext(), p.genre + " · " + p.chapters.size() + " 章 · 约 " + p.getWordCount() + " 字", 11, C.MUTED, 0));
            bar.addView(col, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView open = Ui.tv(getContext(), "作品概览 ›", 12, C.TEAL_DARK, 4);
            open.setPadding(dp(8), dp(8), 0, dp(8));
            open.setOnClickListener(v -> act().openWork(projectId));
            bar.addView(open);
        } else {
            LinearLayout col = Ui.column(getContext());
            col.addView(Ui.tv(getContext(), "还没有当前作品", 14, C.INK, 4));
            col.addView(Ui.tv(getContext(), "先去创作一部作品，再回来生成对应平台的投稿资料包。", 11, C.MUTED, 0));
            bar.addView(col, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView go = Ui.tv(getContext(), "去创作 ›", 12, C.TEAL_DARK, 4);
            go.setPadding(dp(8), dp(8), 0, dp(8));
            go.setOnClickListener(v -> act().showTab("home"));
            bar.addView(go);
        }
        listWrap.addView(bar);
    }

    private View buildPlatformCard(final PlatformGuides.PlatformGuide g) {
        LinearLayout card = Ui.row(getContext());
        card.setPadding(dp(15), dp(15), dp(15), dp(15));
        card.setBackground(Ui.rippleStroke(C.SURFACE, 19, C.LINE, 1, 0x122F6B62));
        card.setClickable(true);

        TextView badge = Ui.tv(getContext(), g.badge, 20, C.WHITE, 3);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.shape(g.accent, 14));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(48), dp(48));
        blp.rightMargin = dp(13);
        card.addView(badge, blp);

        LinearLayout col = Ui.column(getContext());
        LinearLayout nameRow = Ui.row(getContext());
        TextView name = Ui.tv(getContext(), g.name, 18, C.INK, 3);
        nameRow.addView(name);
        TextView model = Ui.tv(getContext(), g.modelLabel, 10, C.MUTED, 0);
        model.setPadding(dp(7), dp(4), dp(7), dp(4));
        model.setBackground(Ui.shape(C.SURFACE_ALT, 8));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.leftMargin = dp(8);
        nameRow.addView(model, mlp);
        col.addView(nameRow);

        TextView tagline = Ui.tv(getContext(), g.tagline, 12, C.MUTED, 0);
        LinearLayout.LayoutParams tlp = Ui.matchWrap(6);
        col.addView(tagline, tlp);

        TextView steps = Ui.tv(getContext(), "简化流程 " + g.steps.size() + " 步 · 查看流程与适配投稿资料", 12, C.TEAL_DARK, 4);
        LinearLayout.LayoutParams slp = Ui.matchWrap(9);
        col.addView(steps, slp);
        card.addView(col, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = Ui.tv(getContext(), "›", 22, C.MUTED_LIGHT, 0);
        arrow.setPadding(dp(8), 0, 0, 0);
        card.addView(arrow);

        card.setOnClickListener(v -> act().openPlatform(g.key));
        return card;
    }
}