package com.mozhang.novel;

import android.app.AlertDialog;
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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 书架：本机作品列表，支持打开、导出三件套、去投稿与删除。 */
public class LibraryFragment extends BaseFragment {
    private LinearLayout listWrap;
    private ScrollView scrollView;

    @Override
    public boolean showBottomNav() {
        return true;
    }

    @Override
    public String tabKey() {
        return "library";
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(18), dp(20), dp(28));

        LinearLayout head = Ui.row(getContext());
        LinearLayout hc = Ui.column(getContext());
        hc.addView(Ui.tv(getContext(), "我的书架", 27, C.INK, 3));
        TextView sub = Ui.tv(getContext(), "作品仅保存在本机，随时可导出 Word、大纲图与投稿资料。", 13, C.MUTED, 0);
        sub.setLineSpacing(dp(4), 1f);
        hc.addView(sub, Ui.matchWrap(7));
        head.addView(hc, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        listWrap = Ui.column(getContext());
        page.addView(listWrap, Ui.matchWrap(18));

        scrollView = scrollWrap(page, false);
        renderList();
        return scrollView;
    }

    @Override
    public void onResume() {
        super.onResume();
        renderList();
    }

    private void renderList() {
        if (listWrap == null || !isAdded()) return;
        listWrap.removeAllViews();
        List<NovelProject> list = act().store.loadAll();
        if (list.isEmpty()) {
            listWrap.addView(buildEmptyState());
            return;
        }

        TextView count = Ui.tv(getContext(), "共 " + list.size() + " 部作品 · 按最近更新排序", 12, C.MUTED, 0);
        listWrap.addView(count, Ui.matchWrapBottom(10));

        for (final NovelProject p : list) {
            listWrap.addView(buildWorkCard(p), Ui.matchWrap(14));
        }

        TextView tip = Ui.tv(getContext(), "删除作品只会移除本机记录，不会删除已导出到「下载/墨章小说」的文件。", 11, C.MUTED_LIGHT, 0);
        tip.setLineSpacing(dp(4), 1f);
        listWrap.addView(tip, Ui.matchWrap(16));
    }

    private View buildEmptyState() {
        LinearLayout box = Ui.column(getContext());
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(24), dp(44), dp(24), dp(40));
        box.setBackground(Ui.shapeStroke(C.SURFACE, 24, C.LINE, 1));

        TextView seal = Ui.tv(getContext(), "墨", 30, C.WHITE, 3);
        seal.setGravity(Gravity.CENTER);
        seal.setBackground(Ui.shape(C.TEAL_DARK, 22));
        box.addView(seal, new LinearLayout.LayoutParams(dp(74), dp(74)));

        TextView t = Ui.tv(getContext(), "书架还是空的", 20, C.INK, 3);
        LinearLayout.LayoutParams tlp = Ui.matchWrap(18);
        box.addView(t, tlp);

        TextView s = Ui.tv(getContext(), "去创作台写下一部小说，只要标题、主要内容与目标读者三项信息。第一次使用也可以直接体验内置示例《雾港来信》。", 13, C.MUTED, 0);
        s.setGravity(Gravity.CENTER);
        s.setLineSpacing(dp(5), 1f);
        box.addView(s, Ui.matchWrap(9));

        TextView go = Ui.buttonPrimary(getContext(), "去创作台开始创作");
        box.addView(go, Ui.matchWrap(22));
        go.setOnClickListener(v -> act().showTab("home"));

        TextView sample = Ui.buttonSecondary(getContext(), "直接生成示例《雾港来信》");
        box.addView(sample, Ui.matchWrap(10));
        sample.setOnClickListener(v -> {
            NovelProject seed = new NovelProject();
            seed.title = SampleNovel.TITLE;
            seed.idea = SampleNovel.IDEA;
            seed.audience = SampleNovel.AUDIENCE;
            seed.genre = SampleNovel.GENRE;
            seed.chapterCount = 6;
            seed.wordsPerChapter = 1200;
            act().openGeneration(seed.toJson().toString());
        });
        return box;
    }

    private View buildWorkCard(final NovelProject p) {
        LinearLayout card = Ui.column(getContext());
        card.setPadding(dp(17), dp(16), dp(17), dp(16));
        card.setBackground(Ui.rippleStroke(C.SURFACE, 20, C.LINE, 1, 0x0A1B2927));
        card.setClickable(true);

        // 顶行：类型 + 引擎
        LinearLayout top = Ui.row(getContext());
        TextView genre = Ui.tv(getContext(), p.genre, 11, C.ACCENT, 4);
        genre.setPadding(dp(10), dp(5), dp(10), dp(5));
        genre.setBackground(Ui.shape(C.ACCENT_SOFT, 10));
        top.addView(genre);
        top.addView(new View(getContext()), Ui.mp(0, 1, 1f));
        TextView engine = Ui.tv(getContext(), p.getEngineLabel(), 11, C.MUTED, 0);
        top.addView(engine);
        card.addView(top);

        // 标题
        TextView title = Ui.tv(getContext(), "《" + p.title + "》", 20, C.INK, 3);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(title, Ui.matchWrap(11));

        // 一句话/想法
        String desc = TextUtils.isEmpty(p.logline) ? p.idea : p.logline;
        TextView d = Ui.tv(getContext(), desc, 13, C.MUTED, 0);
        d.setMaxLines(2);
        d.setEllipsize(TextUtils.TruncateAt.END);
        d.setLineSpacing(dp(5), 1f);
        card.addView(d, Ui.matchWrap(8));

        // 标签
        if (!p.tags.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            int max = Math.min(4, p.tags.size());
            for (int i = 0; i < max; i++) {
                if (i > 0) sb.append("  ");
                sb.append("#").append(p.tags.get(i));
            }
            if (p.tags.size() > max) sb.append("  +").append(p.tags.size() - max);
            TextView tags = Ui.tv(getContext(), sb.toString(), 12, C.TEAL, 0);
            tags.setSingleLine(true);
            tags.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(tags, Ui.matchWrap(10));
        }

        // 元信息
        String time = p.updatedAt > 0 ? new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(p.updatedAt)) : "";
        TextView meta = Ui.tv(getContext(), p.chapters.size() + " 章 · 约 " + p.getWordCount() + " 字 · 更新于 " + time, 12, C.MUTED_LIGHT, 0);
        card.addView(meta, Ui.matchWrap(10));

        // 操作行
        LinearLayout actions = Ui.row(getContext());
        TextView open = Ui.tv(getContext(), "打开作品", 14, C.WHITE, 4);
        open.setGravity(Gravity.CENTER);
        open.setPadding(dp(12), dp(12), dp(12), dp(12));
        open.setBackground(Ui.ripple(C.TEAL_DARK, 13, 0x33FFFFFF));
        open.setOnClickListener(v -> act().openWork(p.id));
        actions.addView(open, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(new View(getContext()), Ui.mp(dp(9), 1));
        TextView more = Ui.tv(getContext(), "导出 / 管理", 14, C.TEAL_DARK, 4);
        more.setGravity(Gravity.CENTER);
        more.setPadding(dp(12), dp(12), dp(12), dp(12));
        more.setBackground(Ui.rippleStroke(C.SURFACE, 13, C.LINE, 1, 0x1A2F6B62));
        more.setOnClickListener(v -> showManageDialog(p));
        actions.addView(more, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(actions, Ui.matchWrap(15));

        card.setOnClickListener(v -> act().openWork(p.id));
        return card;
    }

    private void showManageDialog(final NovelProject p) {
        String[] items = {"打开作品", "导出小说正文 Word", "导出写作思路 Word", "导出分章大纲图 PNG", "去「上架」匹配投稿平台", "删除这部作品"};
        new AlertDialog.Builder(getContext())
                .setTitle("《" + p.title + "》")
                .setItems(items, (dialog, which) -> {
                    if (!isAdded()) return;
                    switch (which) {
                        case 0:
                            act().openWork(p.id);
                            break;
                        case 1:
                            try {
                                ExportManager.exportDocx(getContext(), p.title + "-小说正文.docx", DocxExporter.novelDocx(p));
                            } catch (Exception e) {
                                toast("导出失败：" + e.getMessage());
                            }
                            break;
                        case 2:
                            try {
                                ExportManager.exportDocx(getContext(), p.title + "-写作思路.docx", DocxExporter.writingPlanDocx(p));
                            } catch (Exception e) {
                                toast("导出失败：" + e.getMessage());
                            }
                            break;
                        case 3:
                            try {
                                android.graphics.Bitmap bmp = OutlineImageRenderer.render(p, act().prefs.outlineStyle());
                                ExportManager.exportPng(getContext(), p.title + "-分章大纲.png", bmp);
                            } catch (Exception e) {
                                toast("导出失败：" + e.getMessage());
                            }
                            break;
                        case 4:
                            act().prefs.setSelectedProjectId(p.id);
                            act().showTab("platforms");
                            break;
                        case 5:
                            confirmDelete(p);
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void confirmDelete(final NovelProject p) {
        new AlertDialog.Builder(getContext())
                .setTitle("删除《" + p.title + "》？")
                .setMessage("删除后本机书架中的这部作品不可恢复；已导出的 Word 和图片文件不受影响。")
                .setPositiveButton("删除", (dialog, which) -> {
                    act().store.delete(p.id);
                    toast("已删除《" + p.title + "》");
                    renderList();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}