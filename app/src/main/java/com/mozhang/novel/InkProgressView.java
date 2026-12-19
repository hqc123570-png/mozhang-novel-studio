package com.mozhang.novel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/** 生成进度圆环：朱砂色进度弧 + 墨绿底环 + 中心百分比。 */
public class InkProgressView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private int progress = 0;

    public InkProgressView(Context context) {
        super(context);
    }

    public InkProgressView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float size = Math.min(w, h);
        float stroke = Ui.dp(getContext(), 12);
        float inset = stroke / 2f + Ui.dp(getContext(), 4);
        oval.set((w - size) / 2f + inset, (h - size) / 2f + inset, (w + size) / 2f - inset, (h + size) / 2f - inset);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(C.TEAL_SOFT);
        canvas.drawArc(oval, -90, 360, false, paint);

        paint.setColor(C.ACCENT);
        float sweep = 360f * progress / 100f;
        if (sweep > 0.5f) canvas.drawArc(oval, -90, sweep, false, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(C.INK);
        paint.setTypeface(Ui.serif(Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(Ui.sp(getContext(), 42));
        Paint.FontMetrics fm = paint.getFontMetrics();
        float cy = h / 2f - (fm.ascent + fm.descent) / 2f - Ui.dp(getContext(), 6);
        canvas.drawText(progress + "%", w / 2f, cy, paint);

        paint.setColor(C.MUTED);
        paint.setTypeface(Ui.sans(Typeface.NORMAL));
        paint.setTextSize(Ui.sp(getContext(), 11));
        paint.setLetterSpacing(0.12f);
        canvas.drawText("CREATING", w / 2f, cy + Ui.dp(getContext(), 30), paint);
    }
}