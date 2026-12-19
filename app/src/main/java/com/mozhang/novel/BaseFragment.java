package com.mozhang.novel;

import android.app.Fragment;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 所有页面的基类：提供返回拦截与统一顶栏。 */
public abstract class BaseFragment extends Fragment {
    protected MainActivity act() {
        return (MainActivity) getActivity();
    }

    /** 是否显示底部 Tab（仅五个根页面为 true）。 */
    public boolean showBottomNav() {
        return false;
    }

    public String tabKey() {
        return null;
    }

    /** 返回 true 表示页面自己消费了返回事件。 */
    public boolean onBackPressed() {
        return false;
    }

    protected LinearLayout topBar(String title, String subtitle) {
        LinearLayout bar = Ui.row(getContext());
        bar.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 10), Ui.dp(getContext(), 18), Ui.dp(getContext(), 10));

        FrameLayout backWrap = new FrameLayout(getContext());
        backWrap.setBackground(Ui.rippleStroke(C.SURFACE, 22, C.LINE, 1, 0x1A2F6B62));
        ImageView back = new ImageView(getContext());
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(C.INK);
        int bs = Ui.dp(getContext(), 20);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(bs, bs, Gravity.CENTER);
        backWrap.addView(back, blp);
        LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(Ui.dp(getContext(), 42), Ui.dp(getContext(), 42));
        wrapLp.rightMargin = Ui.dp(getContext(), 12);
        bar.addView(backWrap, wrapLp);
        backWrap.setOnClickListener(v -> act().onBackPressed());

        LinearLayout col = Ui.column(getContext());
        TextView t = Ui.tv(getContext(), title, 19, C.INK, 3);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = Ui.tv(getContext(), subtitle, 12, C.MUTED, 0);
            s.setSingleLine(true);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(getContext(), 3);
            col.addView(s, slp);
        }
        bar.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }

    protected ScrollView scrollWrap(View content, boolean withBottomSpace) {
        ScrollView sv = new ScrollView(getContext());
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.setBackgroundColor(C.BG);
        if (withBottomSpace) content.setPadding(0, 0, 0, Ui.dp(getContext(), 28));
        sv.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    protected View sectionTitle(String index, String title, String hint) {
        LinearLayout row = Ui.row(getContext());
        if (index != null) {
            TextView idx = Ui.tv(getContext(), index, 12, C.ACCENT, 4);
            idx.setPadding(Ui.dp(getContext(), 8), Ui.dp(getContext(), 4), Ui.dp(getContext(), 8), Ui.dp(getContext(), 4));
            idx.setBackground(Ui.shape(C.ACCENT_SOFT, 8));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ilp.rightMargin = Ui.dp(getContext(), 9);
            row.addView(idx, ilp);
        }
        TextView t = Ui.tv(getContext(), title, 18, C.INK, 3);
        row.addView(t);
        if (hint != null) {
            TextView h = Ui.tv(getContext(), hint, 12, C.MUTED, 0);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.leftMargin = Ui.dp(getContext(), 10);
            row.addView(h, hlp);
        }
        return row;
    }

    protected void toast(String msg) {
        android.widget.Toast.makeText(getContext(), msg, android.widget.Toast.LENGTH_SHORT).show();
    }

    protected int dp(float v) {
        return Ui.dp(getContext(), v);
    }
}