package com.mozhang.novel;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** 自动换行流式布局，用于标签、类型选项、受众选项。 */
public class FlowLayout extends ViewGroup {
    private int hGap = 0;
    private int vGap = 0;

    public FlowLayout(Context context) {
        super(context);
    }

    public FlowLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setGaps(int hGapPx, int vGapPx) {
        this.hGap = hGapPx;
        this.vGap = vGapPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int maxWidth = width - getPaddingLeft() - getPaddingRight();
        int lineWidth = 0;
        int lineHeight = 0;
        int totalHeight = 0;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            measureChild(child, widthMeasureSpec, heightMeasureSpec);
            int cw = child.getMeasuredWidth();
            int ch = child.getMeasuredHeight();
            if (lineWidth > 0 && lineWidth + hGap + cw > maxWidth) {
                totalHeight += lineHeight + vGap;
                lineWidth = 0;
                lineHeight = 0;
            }
            if (lineWidth > 0) lineWidth += hGap;
            lineWidth += cw;
            lineHeight = Math.max(lineHeight, ch);
        }
        totalHeight += lineHeight;
        int desired = totalHeight + getPaddingTop() + getPaddingBottom();
        int height = resolveSize(desired, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = getPaddingLeft();
        int top = getPaddingTop();
        int maxWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        int lineWidth = 0;
        int lineHeight = 0;
        int count = getChildCount();
        int y = top;
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            int cw = child.getMeasuredWidth();
            int ch = child.getMeasuredHeight();
            if (lineWidth > 0 && lineWidth + hGap + cw > maxWidth) {
                y += lineHeight + vGap;
                lineWidth = 0;
                lineHeight = 0;
            }
            int cx = left + lineWidth;
            if (lineWidth > 0) cx += hGap;
            child.layout(cx, y, cx + cw, y + ch);
            lineWidth = (lineWidth > 0 ? lineWidth + hGap : 0) + cw;
            lineHeight = Math.max(lineHeight, ch);
        }
    }
}