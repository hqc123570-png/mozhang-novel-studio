package com.mozhang.novel;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 程序化 UI 小工具，统一圆角、字重、间距与点击反馈。 */
public final class Ui {
    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static float sp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics());
    }

    public static GradientDrawable shape(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(AppHolder.ctx, radiusDp));
        return g;
    }

    public static GradientDrawable shapeStroke(int color, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable g = shape(color, radiusDp);
        g.setStroke(dp(AppHolder.ctx, strokeDp), strokeColor);
        return g;
    }

    public static GradientDrawable gradient(int[] colors, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        g.setCornerRadius(dp(AppHolder.ctx, radiusDp));
        return g;
    }

    public static RippleDrawable ripple(int color, float radiusDp, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), shape(color, radiusDp), null);
    }

    public static RippleDrawable rippleStroke(int color, float radiusDp, int strokeColor, float strokeDp, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), shapeStroke(color, radiusDp, strokeColor, strokeDp), null);
    }

    public static Typeface sans(int style) {
        return Typeface.create("sans-serif", style);
    }

    public static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    public static Typeface serif(int style) {
        return Typeface.create("serif", style);
    }

    /** type 0 normal, 1 bold sans, 2 serif, 3 serif bold, 4 medium */
    public static TextView tv(Context c, String text, float sizeSp, int color, int type) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        if (type == 1) t.setTypeface(sans(Typeface.BOLD));
        else if (type == 2) t.setTypeface(serif(Typeface.NORMAL));
        else if (type == 3) t.setTypeface(serif(Typeface.BOLD));
        else if (type == 4) t.setTypeface(medium());
        else t.setTypeface(sans(Typeface.NORMAL));
        t.setLineSpacing(dp(c, 4), 1f);
        return t;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c, float paddingDp) {
        LinearLayout l = column(c);
        l.setPadding(dp(c, paddingDp), dp(c, paddingDp), dp(c, paddingDp), dp(c, paddingDp));
        l.setBackground(shapeStroke(C.SURFACE, 20, C.LINE, 1));
        l.setElevation(dp(c, 0.5f));
        return l;
    }

    public static TextView buttonPrimary(Context c, String text) {
        TextView t = tv(c, text, 16, C.WHITE, 1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 16));
        t.setBackground(ripple(C.TEAL_DARK, 16, 0x33FFFFFF));
        t.setClickable(true);
        t.setFocusable(true);
        t.setElevation(dp(c, 1));
        return t;
    }

    public static TextView buttonAccent(Context c, String text) {
        TextView t = tv(c, text, 15, C.WHITE, 1);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        t.setBackground(ripple(C.ACCENT, 14, 0x33FFFFFF));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView buttonSecondary(Context c, String text) {
        TextView t = tv(c, text, 14, C.TEAL_DARK, 4);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 13), dp(c, 14), dp(c, 13));
        t.setBackground(rippleStroke(C.SURFACE, 14, C.LINE, 1, 0x1A2F6B62));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView buttonSoft(Context c, String text) {
        TextView t = tv(c, text, 14, C.TEAL_DARK, 4);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        t.setBackground(ripple(C.TEAL_SOFT, 14, 0x1A2F6B62));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView chip(Context c, String text, boolean selected) {
        TextView t = tv(c, text, 13, selected ? C.WHITE : C.INK_SOFT, selected ? 4 : 0);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 13), dp(c, 8), dp(c, 13), dp(c, 8));
        if (selected) {
            t.setBackground(shape(C.TEAL, 20));
        } else {
            t.setBackground(rippleStroke(C.SURFACE, 20, C.LINE, 1, 0x1A2F6B62));
        }
        return t;
    }

    public static TextView tag(Context c, String text) {
        TextView t = tv(c, "# " + text, 12, C.TEAL, 0);
        t.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        t.setBackground(shape(C.TEAL_SOFT, 14));
        return t;
    }

    public static EditText input(Context c, String hint, int lines) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(C.MUTED_LIGHT);
        e.setTextColor(C.INK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setTypeface(sans(Typeface.NORMAL));
        e.setBackground(shapeStroke(C.BG, 14, C.LINE, 1));
        e.setPadding(dp(c, 14), dp(c, 13), dp(c, 14), dp(c, 13));
        e.setLineSpacing(dp(c, 3), 1f);
        if (lines <= 1) {
            e.setSingleLine(true);
            e.setInputType(InputType.TYPE_CLASS_TEXT);
        } else {
            e.setSingleLine(false);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setMinLines(lines);
            e.setMaxLines(lines + 3);
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        }
        return e;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(C.LINE);
        return v;
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, heightDp)));
        return v;
    }

    public static void margins(View v, float l, float t, float r, float b) {
        ViewGroup.LayoutParams raw = v.getLayoutParams();
        ViewGroup.MarginLayoutParams lp;
        if (raw instanceof ViewGroup.MarginLayoutParams) {
            lp = (ViewGroup.MarginLayoutParams) raw;
        } else {
            lp = new ViewGroup.MarginLayoutParams(raw == null ? ViewGroup.LayoutParams.MATCH_PARENT : raw.width,
                    raw == null ? ViewGroup.LayoutParams.WRAP_CONTENT : raw.height);
        }
        Context c = v.getContext();
        lp.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        v.setLayoutParams(lp);
    }

    public static void margins(ViewGroup.MarginLayoutParams p, float l, float t, float r, float b) {
        p.setMargins(dp(AppHolder.ctx, l), dp(AppHolder.ctx, t), dp(AppHolder.ctx, r), dp(AppHolder.ctx, b));
    }

    public static LinearLayout.LayoutParams mp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams mp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static LinearLayout.LayoutParams matchWrap(float topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(AppHolder.ctx, topDp);
        return p;
    }

    public static LinearLayout.LayoutParams matchWrapBottom(float bottomDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.bottomMargin = dp(AppHolder.ctx, bottomDp);
        return p;
    }

    public static void setSelectableBg(TextView v, boolean selected) {
        if (selected) v.setBackground(shape(C.TEAL, 20));
        else v.setBackground(rippleStroke(C.SURFACE, 20, C.LINE, 1, 0x1A2F6B62));
        v.setTextColor(selected ? C.WHITE : C.INK_SOFT);
        v.setTypeface(selected ? medium() : sans(Typeface.NORMAL));
    }

    public static int colorWithAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    public static String ellipsize(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    public static boolean empty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** 保存 application context，避免工具方法传 Context 过多。 */
    public static class AppHolder {
        public static Context ctx;
    }
}