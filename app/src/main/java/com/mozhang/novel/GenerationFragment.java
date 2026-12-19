package com.mozhang.novel;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 生成进度页：圆环进度、阶段清单、取消与失败重试。 */
public class GenerationFragment extends BaseFragment {
    private static final String ARG_SEED = "seed";
    private static final String[] PHASES = {"解析设定与读者", "搭建故事方案", "逐章写作正文", "打磨简介与标签", "整理写作思路"};

    private NovelProject seed;
    private boolean started = false;
    private boolean finished = false;
    private boolean cancelled = false;

    private InkProgressView progressView;
    private TextView stageTitle, stageDetail;
    private LinearLayout errorBox, runningActions;
    private TextView errorText, retryBtn, offlineBtn;
    private final List<TextView> phaseTexts = new ArrayList<>();
    private final List<View> phaseDots = new ArrayList<>();

    public static GenerationFragment newInstance(String seedJson) {
        GenerationFragment f = new GenerationFragment();
        Bundle b = new Bundle();
        b.putString(ARG_SEED, seedJson);
        f.setArguments(b);
        return f;
    }

    @Override
    public boolean onBackPressed() {
        if (finished) {
            act().showTab("home");
            return true;
        }
        confirmCancel();
        return true;
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        String json = getArguments() == null ? null : getArguments().getString(ARG_SEED);
        try {
            seed = NovelProject.fromJson(new org.json.JSONObject(json == null ? "{}" : json));
        } catch (Exception e) {
            seed = new NovelProject();
        }
        if (TextUtils.isEmpty(seed.id)) seed.id = NovelProject.newId();

        EngineConfig cfg = act().prefs.loadEngine();
        final boolean cloud = cfg.useCloud;

        LinearLayout root = Ui.column(getContext());
        root.setBackgroundColor(C.BG);
        root.addView(topBar("正在创作", "《" + seed.title + "》 · " + (cloud ? "云端大模型" : "离线灵感引擎")));

        LinearLayout page = Ui.column(getContext());
        page.setPadding(dp(20), dp(8), dp(20), dp(30));

        // 设定摘要
        LinearLayout brief = Ui.column(getContext());
        brief.setPadding(dp(16), dp(14), dp(16), dp(14));
        brief.setBackground(Ui.shapeStroke(C.SURFACE, 18, C.LINE, 1));
        LinearLayout briefRow = Ui.row(getContext());
        TextView briefTag = Ui.tv(getContext(), seed.genre, 11, C.ACCENT, 4);
        briefTag.setPadding(dp(9), dp(5), dp(9), dp(5));
        briefTag.setBackground(Ui.shape(C.ACCENT_SOFT, 9));
        briefRow.addView(briefTag);
        TextView briefMeta = Ui.tv(getContext(), "  " + seed.chapterCount + " 章 · 每章约 " + seed.wordsPerChapter + " 字", 12, C.MUTED, 0);
        briefRow.addView(briefMeta);
        brief.addView(briefRow);
        TextView briefTitle = Ui.tv(getContext(), "《" + seed.title + "》", 18, C.INK, 3);
        LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btlp.topMargin = dp(9);
        brief.addView(briefTitle, btlp);
        TextView briefSub = Ui.tv(getContext(), "目标读者：" + seed.audience, 12, C.MUTED, 0);
        briefSub.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bslp.topMargin = dp(5);
        brief.addView(briefSub, bslp);
        page.addView(brief);

        // 进度卡
        LinearLayout progCard = Ui.card(getContext(), 18);
        progCard.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams pclp = Ui.matchWrap(16);
        page.addView(progCard, pclp);

        progressView = new InkProgressView(getContext());
        progressView.setProgress(0);
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(dp(176), dp(176));
        ringLp.topMargin = dp(4);
        progCard.addView(progressView, ringLp);

        stageTitle = Ui.tv(getContext(), "正在准备创作…", 19, C.INK, 3);
        stageTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stlp.topMargin = dp(14);
        progCard.addView(stageTitle, stlp);

        stageDetail = Ui.tv(getContext(), "正在读取你的设定", 13, C.MUTED, 0);
        stageDetail.setGravity(Gravity.CENTER);
        stageDetail.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams sdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sdlp.topMargin = dp(8);
        progCard.addView(stageDetail, sdlp);

        View div = Ui.divider(getContext());
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dlp.topMargin = dp(18);
        progCard.addView(div, dlp);

        for (int i = 0; i < PHASES.length; i++) {
            LinearLayout row = Ui.row(getContext());
            row.setPadding(0, dp(10), 0, 0);
            View dot = new View(getContext());
            dot.setBackground(Ui.shape(C.LINE, 6));
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(12), dp(12));
            dotLp.rightMargin = dp(10);
            row.addView(dot, dotLp);
            TextView pt = Ui.tv(getContext(), PHASES[i], 14, C.MUTED, 0);
            row.addView(pt);
            phaseDots.add(dot);
            phaseTexts.add(pt);
            progCard.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        TextView tip = Ui.tv(getContext(), cloud ? "云端引擎将先请求故事方案，再逐章生成，通常需要 1–3 分钟；请不要离开本页面。" : "离线引擎不联网，通常 10 秒内完成；示例作品会直接输出精修稿。", 12, C.MUTED_LIGHT, 0);
        tip.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams tiplp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tiplp.topMargin = dp(16);
        page.addView(tip, tiplp);

        // 失败提示
        errorBox = Ui.column(getContext());
        errorBox.setPadding(dp(16), dp(16), dp(16), dp(16));
        errorBox.setBackground(Ui.shapeStroke(C.ACCENT_SOFT, 18, 0xFFE7C4B8, 1));
        errorBox.setVisibility(View.GONE);
        errorText = Ui.tv(getContext(), "", 13, C.ACCENT_DARK, 0);
        errorText.setLineSpacing(dp(5), 1f);
        errorBox.addView(errorText);

        retryBtn = Ui.buttonPrimary(getContext(), "重新生成");
        LinearLayout.LayoutParams rlp = Ui.matchWrap(14);
        errorBox.addView(retryBtn, rlp);
        retryBtn.setOnClickListener(v -> restart(false));

        offlineBtn = Ui.buttonSecondary(getContext(), "改用离线引擎重新生成");
        LinearLayout.LayoutParams olp = Ui.matchWrap(9);
        errorBox.addView(offlineBtn, olp);
        offlineBtn.setOnClickListener(v -> restart(true));

        TextView backEdit = Ui.tv(getContext(), "返回修改设定", 13, C.TEAL_DARK, 4);
        backEdit.setGravity(Gravity.CENTER);
        backEdit.setPadding(dp(10), dp(13), dp(10), dp(10));
        backEdit.setOnClickListener(v -> act().showTab("home"));
        errorBox.addView(backEdit, Ui.matchWrap(6));
        page.addView(errorBox, Ui.matchWrap(16));

        // 运行中操作
        runningActions = Ui.column(getContext());
        TextView cancel = Ui.buttonSecondary(getContext(), "取消本次创作");
        runningActions.addView(cancel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        cancel.setOnClickListener(v -> confirmCancel());
        page.addView(runningActions, Ui.matchWrap(18));

        root.addView(scrollWrap(page, true), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        updatePhases(-1);
        if (savedInstanceState == null) startGeneration(cfg);
        return root;
    }

    private void startGeneration(EngineConfig cfg) {
        if (started) return;
        started = true;
        cancelled = false;
        finished = false;
        if (errorBox != null) errorBox.setVisibility(View.GONE);
        if (runningActions != null) runningActions.setVisibility(View.VISIBLE);
        if (progressView != null) progressView.setProgress(0);
        if (stageTitle != null) stageTitle.setText("正在准备创作…");
        if (stageDetail != null) stageDetail.setText("正在读取你的设定");
        updatePhases(-1);

        final NovelProject seedRef = seed;
        MainActivity activity = act();
        activity.executor.execute(() -> {
            try {
                activity.generator.generate(seedRef, cfg, new GeneratorCallback() {
                    @Override
                    public void onProgress(int percent, String stage, String detail) {
                        postUi(() -> {
                            if (cancelled || finished) return;
                            progressView.setProgress(percent);
                            if (!TextUtils.isEmpty(stage)) stageTitle.setText(stage);
                            if (!TextUtils.isEmpty(detail)) stageDetail.setText(detail);
                            updatePhases(phaseFor(percent));
                        });
                    }

                    @Override
                    public void onSuccess(NovelProject project) {
                        if (cancelled) return;
                        finished = true;
                        try {
                            if (project.id == null || project.id.isEmpty()) project.id = seedRef.id;
                            if (project.createdAt == 0) project.createdAt = System.currentTimeMillis();
                            project.updatedAt = System.currentTimeMillis();
                            activity.store.upsert(project);
                            activity.prefs.setSelectedProjectId(project.id);
                        } catch (Exception ignored) {
                        }
                        final String id = project.id;
                        postUi(() -> {
                            if (cancelled) return;
                            progressView.setProgress(100);
                            stageTitle.setText("创作完成");
                            stageDetail.setText("共 " + project.chapters.size() + " 章 · 约 " + project.getWordCount() + " 字，正在打开作品…");
                            updatePhases(PHASES.length - 1);
                            runningActions.setVisibility(View.GONE);
                            activity.mainHandler.postDelayed(() -> {
                                if (!isAdded() || cancelled) return;
                                activity.replacePage(WorkDetailFragment.newInstance(id, "novel"));
                            }, 480);
                        });
                    }

                    @Override
                    public void onError(String message, boolean canRetryOffline) {
                        postUi(() -> {
                            if (cancelled) return;
                            finished = true;
                            progressView.setProgress(0);
                            stageTitle.setText("生成没有完成");
                            stageDetail.setText("你可以重试，或切换为离线引擎继续体验完整流程。");
                            runningActions.setVisibility(View.GONE);
                            errorBox.setVisibility(View.VISIBLE);
                            errorText.setText(message == null || message.isEmpty() ? "未知错误，请稍后重试。" : message);
                            offlineBtn.setVisibility(canRetryOffline ? View.VISIBLE : View.GONE);
                        });
                    }
                });
            } catch (Exception e) {
                postUi(() -> {
                    if (cancelled) return;
                    finished = true;
                    if (runningActions != null) runningActions.setVisibility(View.GONE);
                    if (errorBox != null) {
                        errorBox.setVisibility(View.VISIBLE);
                        errorText.setText("生成失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
                        offlineBtn.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void postUi(Runnable r) {
        if (!isAdded() || getActivity() == null) return;
        act().mainHandler.post(r);
    }

    private int phaseFor(int percent) {
        if (percent < 8) return 0;
        if (percent < 24) return 1;
        if (percent < 92) return 2;
        if (percent < 100) return 3;
        return 4;
    }

    private void updatePhases(int current) {
        for (int i = 0; i < phaseDots.size(); i++) {
            boolean done = i < current || (current == PHASES.length - 1 && i == current);
            boolean active = i == current && current < PHASES.length - 1;
            if (done) {
                phaseDots.get(i).setBackground(Ui.shape(C.TEAL, 6));
                phaseTexts.get(i).setTextColor(C.TEAL_DARK);
                phaseTexts.get(i).setTypeface(Ui.medium());
                phaseTexts.get(i).setText(PHASES[i] + "  ✓");
            } else if (active) {
                phaseDots.get(i).setBackground(Ui.shape(C.ACCENT, 6));
                phaseTexts.get(i).setTextColor(C.INK);
                phaseTexts.get(i).setTypeface(Ui.sans(Typeface.BOLD));
                phaseTexts.get(i).setText(PHASES[i] + " …");
            } else {
                phaseDots.get(i).setBackground(Ui.shape(C.LINE, 6));
                phaseTexts.get(i).setTextColor(C.MUTED);
                phaseTexts.get(i).setTypeface(Ui.sans(Typeface.NORMAL));
                phaseTexts.get(i).setText(PHASES[i]);
            }
        }
    }

    private void restart(boolean forceOffline) {
        if (forceOffline) {
            EngineConfig off = EngineConfig.offline();
            EngineConfig saved = act().prefs.loadEngine();
            saved.useCloud = false;
            act().prefs.saveEngine(saved);
            started = false;
            startGeneration(off);
        } else {
            started = false;
            startGeneration(act().prefs.loadEngine());
        }
    }

    private void confirmCancel() {
        if (finished) {
            act().showTab("home");
            return;
        }
        new AlertDialog.Builder(getContext())
                .setTitle("停止本次创作？")
                .setMessage("当前生成进度不会保存，返回创作台后已填写的设定仍会保留。")
                .setPositiveButton("停止创作", (dialog, which) -> {
                    cancelled = true;
                    finished = true;
                    act().showTab("home");
                })
                .setNegativeButton("继续等待", null)
                .show();
    }
}