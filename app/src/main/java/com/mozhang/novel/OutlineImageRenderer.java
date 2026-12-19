package com.mozhang.novel;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地绘制 1080×1440 竖版“作品大纲图”，无需联网或图片生成服务。
 * 三种视觉主题：宣纸墨韵（paper）、暮色胶片（dusk）、青岚书页（mint）。
 */
public final class OutlineImageRenderer {
    public static final int W = 1080;
    public static final int H = 1440;

    public static final String[] STYLE_KEYS = {"paper", "dusk", "mint"};
    public static final String[] STYLE_NAMES = {"宣纸墨韵", "暮色胶片", "青岚书页"};

    private OutlineImageRenderer() {
    }

    private static class Palette {
        int bg, ink, sub, accent, teal, gold, card, cardStroke, softLine, chipBg;
    }

    private static Palette palette(String key) {
        Palette p = new Palette();
        if ("dusk".equals(key)) {
            p.bg = Color.parseColor("#1B2832");
            p.ink = Color.parseColor("#F4EBDD");
            p.sub = Color.parseColor("#B8C8C8");
            p.accent = Color.parseColor("#F08A5D");
            p.teal = Color.parseColor("#7FC8BE");
            p.gold = Color.parseColor("#E0B36A");
            p.card = Color.parseColor("#243843");
            p.cardStroke = Color.parseColor("#3C5762");
            p.softLine = Color.parseColor("#38505B");
            p.chipBg = Color.parseColor("#2D4652");
        } else if ("mint".equals(key)) {
            p.bg = Color.parseColor("#E7F0EB");
            p.ink = Color.parseColor("#1C382F");
            p.sub = Color.parseColor("#5E746C");
            p.accent = Color.parseColor("#C25E42");
            p.teal = Color.parseColor("#2E7164");
            p.gold = Color.parseColor("#AE8A4C");
            p.card = Color.parseColor("#F8FCF8");
            p.cardStroke = Color.parseColor("#C8DCD3");
            p.softLine = Color.parseColor("#BBD1C7");
            p.chipBg = Color.parseColor("#D8E8E0");
        } else {
            p.bg = Color.parseColor("#F3EBDD");
            p.ink = Color.parseColor("#202D29");
            p.sub = Color.parseColor("#6D726B");
            p.accent = Color.parseColor("#B74D36");
            p.teal = Color.parseColor("#2E665E");
            p.gold = Color.parseColor("#B1874C");
            p.card = Color.parseColor("#FBF6EC");
            p.cardStroke = Color.parseColor("#DED2BE");
            p.softLine = Color.parseColor("#D8CCB8");
            p.chipBg = Color.parseColor("#EAE0CF");
        }
        return p;
    }

    public static Bitmap render(NovelProject p, String styleKey) {
        Palette pal = palette(styleKey);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(pal.bg);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setStyle(Paint.Style.FILL);
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2f);

        // 背景装饰：大圆、远山与细线
        fill.setColor(withAlpha(pal.teal, "dusk".equals(styleKey) ? 26 : 16));
        c.drawCircle(980, 70, 280, fill);
        fill.setColor(withAlpha(pal.accent, "dusk".equals(styleKey) ? 24 : 14));
        c.drawCircle(40, 1330, 230, fill);

        Path hills = new Path();
        hills.moveTo(0, 1320);
        hills.cubicTo(180, 1230, 260, 1310, 420, 1270);
        hills.cubicTo(590, 1225, 700, 1320, 840, 1260);
        hills.cubicTo(950, 1215, 1030, 1260, 1080, 1235);
        hills.lineTo(1080, 1440);
        hills.lineTo(0, 1440);
        hills.close();
        fill.setColor(withAlpha(pal.teal, "dusk".equals(styleKey) ? 34 : 18));
        c.drawPath(hills, fill);

        // 外框
        stroke.setColor(pal.softLine);
        RectF frame = new RectF(34, 34, W - 34, H - 34);
        c.drawRoundRect(frame, 26, 26, stroke);
        stroke.setColor(withAlpha(pal.gold, 110));
        stroke.setStrokeWidth(3f);
        c.drawLine(74, 58, 74, 100, stroke);
        c.drawLine(58, 74, 100, 74, stroke);
        c.drawLine(W - 74, H - 100, W - 74, H - 58, stroke);
        c.drawLine(W - 100, H - 74, W - 58, H - 74, stroke);

        Typeface serifBold = Typeface.create("serif", Typeface.BOLD);
        Typeface serif = Typeface.create("serif", Typeface.NORMAL);
        Typeface sans = Typeface.create("sans-serif", Typeface.NORMAL);
        Typeface sansBold = Typeface.create("sans-serif", Typeface.BOLD);

        // 顶部品牌行
        RectF seal = new RectF(70, 72, 142, 144);
        fill.setColor(pal.accent);
        c.drawRoundRect(seal, 12, 12, fill);
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(serifBold);
        tp.setColor(Color.WHITE);
        tp.setTextSize(46);
        tp.setTextAlign(Paint.Align.CENTER);
        c.drawText("墨", seal.centerX(), seal.centerY() + 17, tp);

        tp.setTypeface(sans);
        tp.setTextSize(27);
        tp.setColor(pal.sub);
        tp.setTextAlign(Paint.Align.LEFT);
        c.drawText("墨章 · 作品大纲", 162, 104, tp);
        tp.setTextSize(21);
        tp.setColor(pal.gold);
        c.drawText("STORY OUTLINE  /  " + p.chapters.size() + " CHAPTERS", 162, 136, tp);

        tp.setTypeface(sansBold);
        tp.setTextSize(22);
        tp.setColor(pal.accent);
        tp.setTextAlign(Paint.Align.RIGHT);
        c.drawText(p.genre, W - 76, 112, tp);

        // 标题
        tp.setTypeface(serifBold);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(pal.ink);
        String titleText = "《" + p.title + "》";
        float titleSize = 72;
        tp.setTextSize(titleSize);
        while (tp.measureText(titleText) > W - 140 && titleSize > 40) {
            titleSize -= 3;
            tp.setTextSize(titleSize);
        }
        c.drawText(titleText, 68, 238, tp);

        // 元信息行
        tp.setTypeface(sans);
        tp.setTextSize(25);
        tp.setColor(pal.sub);
        String meta = "目标读者 · " + p.audience;
        drawSingleLineEllipsis(c, meta, 72, 286, W - 144, tp);

        // 一句话卖点卡片
        RectF logCard = new RectF(68, 322, W - 68, 502);
        fill.setColor(pal.card);
        c.drawRoundRect(logCard, 22, 22, fill);
        stroke.setColor(pal.cardStroke);
        stroke.setStrokeWidth(2f);
        c.drawRoundRect(logCard, 22, 22, stroke);
        fill.setColor(pal.accent);
        c.drawRoundRect(new RectF(68, 348, 76, 476), 4, 4, fill);

        tp.setTypeface(sansBold);
        tp.setTextSize(21);
        tp.setColor(pal.gold);
        c.drawText("一句话卖点  /  LOGLINE", 102, 364, tp);
        tp.setTypeface(serif);
        tp.setTextSize(31);
        tp.setColor(pal.ink);
        String logline = p.logline == null || p.logline.trim().isEmpty() ? p.synopsis : p.logline;
        drawWrapped(c, logline, 102, 408, W - 102 - 100, tp, 3, 42);

        // 故事锚点（标签）
        tp.setTypeface(sansBold);
        tp.setTextSize(24);
        tp.setColor(pal.ink);
        c.drawText("故事锚点", 72, 560, tp);
        tp.setTypeface(sans);
        tp.setTextSize(20);
        tp.setColor(pal.sub);
        c.drawText("KEYWORDS", 186, 560, tp);
        stroke.setColor(pal.softLine);
        stroke.setStrokeWidth(1.5f);
        c.drawLine(300, 552, W - 72, 552, stroke);

        float chipX = 72;
        float chipY = 578;
        int maxChips = 5;
        tp.setTypeface(sans);
        tp.setTextSize(22);
        int count = 0;
        for (String tag : p.tags) {
            if (count >= maxChips) break;
            String t = "# " + tag;
            float tw = tp.measureText(t) + 34;
            if (chipX + tw > W - 72) break;
            RectF chip = new RectF(chipX, chipY, chipX + tw, chipY + 44);
            fill.setColor(pal.chipBg);
            c.drawRoundRect(chip, 22, 22, fill);
            tp.setColor(pal.teal);
            c.drawText(t, chipX + 17, chipY + 30, tp);
            chipX += tw + 14;
            count++;
        }

        // 分章脉络
        float gridTop = 682;
        tp.setTypeface(sansBold);
        tp.setTextSize(24);
        tp.setColor(pal.ink);
        c.drawText("分章脉络", 72, 660, tp);
        tp.setTypeface(sans);
        tp.setTextSize(20);
        tp.setColor(pal.sub);
        c.drawText("CHAPTER MAP", 186, 660, tp);
        stroke.setColor(pal.softLine);
        c.drawLine(322, 652, W - 72, 652, stroke);

        List<NovelProject.ChapterOutline> outline = p.outline;
        int n = Math.max(1, outline.size());
        int rows = (n + 1) / 2;
        float contentW = W - 144;
        float colGap = 24;
        float cardW = (contentW - colGap) / 2;
        float bottomLimit = 1340;
        float rowGap = rows <= 3 ? 20 : (rows == 4 ? 16 : 11);
        float cardH = Math.min(220, (bottomLimit - gridTop - rowGap * (rows - 1)) / rows);
        if (cardH < 96) cardH = 96;

        for (int i = 0; i < outline.size(); i++) {
            NovelProject.ChapterOutline o = outline.get(i);
            int col = i % 2;
            int row = i / 2;
            float x = 72 + col * (cardW + colGap);
            float y = gridTop + row * (cardH + rowGap);
            RectF card = new RectF(x, y, x + cardW, y + cardH);
            fill.setColor(pal.card);
            c.drawRoundRect(card, 18, 18, fill);
            stroke.setColor(pal.cardStroke);
            stroke.setStrokeWidth(2f);
            c.drawRoundRect(card, 18, 18, stroke);

            // 序号
            tp.setTypeface(serifBold);
            tp.setTextSize(cardH >= 180 ? 34 : (cardH >= 135 ? 28 : 23));
            tp.setColor(pal.accent);
            String num = String.format("%02d", i + 1);
            c.drawText(num, x + 22, y + (cardH >= 135 ? 48 : 34), tp);

            // 竖分隔线
            stroke.setColor(pal.softLine);
            stroke.setStrokeWidth(1.5f);
            float lineX = x + (cardH >= 180 ? 82 : 68);
            c.drawLine(lineX, y + 18, lineX, y + cardH - 18, stroke);

            // 标题
            tp.setTypeface(serifBold);
            tp.setTextSize(cardH >= 180 ? 29 : (cardH >= 135 ? 25 : 21));
            tp.setColor(pal.ink);
            float textX = lineX + 16;
            float textW = x + cardW - textX - 18;
            String chTitle = stripNo(o.title);
            drawSingleLineEllipsis(c, chTitle, textX, y + (cardH >= 180 ? 46 : 33), textW, tp);

            // 摘要
            if (cardH >= 110) {
                tp.setTypeface(sans);
                tp.setTextSize(cardH >= 180 ? 23 : (cardH >= 135 ? 20 : 18));
                tp.setColor(pal.sub);
                int maxLines = cardH >= 200 ? 3 : (cardH >= 140 ? 2 : 1);
                float sumStart = y + (cardH >= 180 ? 86 : 66);
                drawWrapped(c, o.summary, textX, sumStart, textW, tp, maxLines, cardH >= 180 ? 34 : (cardH >= 135 ? 29 : 25));
            }

            // 钩子/页码角标
            if (cardH >= 200) {
                tp.setTypeface(sans);
                tp.setTextSize(17);
                tp.setColor(pal.gold);
                tp.setTextAlign(Paint.Align.RIGHT);
                c.drawText("HOOK", x + cardW - 20, y + cardH - 16, tp);
                tp.setTextAlign(Paint.Align.LEFT);
            }
        }

        // 页脚
        float footY = 1376;
        stroke.setColor(pal.softLine);
        stroke.setStrokeWidth(1.5f);
        c.drawLine(72, footY - 22, W - 72, footY - 22, stroke);
        tp.setTypeface(sans);
        tp.setTextSize(20);
        tp.setColor(pal.sub);
        tp.setTextAlign(Paint.Align.LEFT);
        c.drawText("墨章 · AI 小说工坊  |  正文与写作思路已分别整理为 Word 文档", 72, footY + 8, tp);
        tp.setTypeface(serifBold);
        tp.setColor(pal.accent);
        tp.setTextAlign(Paint.Align.RIGHT);
        c.drawText("墨章", W - 112, footY + 8, tp);

        return bmp;
    }

    private static String stripNo(String title) {
        if (title == null) return "";
        int idx = title.indexOf(' ');
        if (idx > 0 && idx < 9) return title.substring(idx + 1);
        return title;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private static void drawSingleLineEllipsis(Canvas c, String text, float x, float y, float maxWidth, TextPaint tp) {
        if (text == null) return;
        String s = text;
        if (tp.measureText(s) > maxWidth) {
            while (s.length() > 1 && tp.measureText(s + "…") > maxWidth) {
                s = s.substring(0, s.length() - 1);
            }
            s = s + "…";
        }
        c.drawText(s, x, y, tp);
    }

    /** 中文按字换行，返回下一行基线 y。 */
    private static float drawWrapped(Canvas c, String text, float x, float y, float maxWidth, TextPaint tp, int maxLines, float lineHeight) {
        if (text == null || text.trim().isEmpty() || maxLines <= 0) return y;
        String s = text.replace("\r", "").replace("\n", " ").trim();
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            String candidate = line.toString() + ch;
            if (tp.measureText(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line.setLength(0);
                if (lines.size() == maxLines) break;
                line.append(ch);
            } else {
                line.append(ch);
            }
        }
        if (lines.size() < maxLines && line.length() > 0) lines.add(line.toString());

        // 如果原文未显示完，给最后一行加省略号
        int consumed = 0;
        for (String l : lines) consumed += l.length();
        if (consumed < s.length() && !lines.isEmpty()) {
            String last = lines.get(lines.size() - 1);
            while (last.length() > 1 && tp.measureText(last + "…") > maxWidth) {
                last = last.substring(0, last.length() - 1);
            }
            lines.set(lines.size() - 1, last + "…");
        }

        float cy = y;
        for (String l : lines) {
            c.drawText(l, x, cy, tp);
            cy += lineHeight;
        }
        return cy;
    }

    public static boolean savePng(Bitmap bmp, File out) {
        try {
            File parent = out.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            try (FileOutputStream fos = new FileOutputStream(out)) {
                return bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
        } catch (Exception e) {
            return false;
        }
    }
}