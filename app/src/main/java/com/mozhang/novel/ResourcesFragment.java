package com.mozhang.novel;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.List;

/**
 * 资源页：内置机器人「墨寻 · 资源官」。
 * 对话式检索官方免费额度 / API Key 申请入口、公开网页结果与 GitHub 开源项目。
 */
public class ResourcesFragment extends BaseFragment {
    private static final String[] QUICK_QUERIES = {
            "免费大模型 API 额度",
            "智谱 / 硅基流动怎么申请 Key",
            "GitHub 免费 LLM 资源",
            "安卓小说写作开源项目",
            "Markdown / Word 导出工具"
    };

    // 同进程内保留最近一次问答，切回页签时不丢结果（不落盘，不保存任何密钥）。
    private static String lastQuery;
    private static ResourceBot.Reply lastReply;

    private LinearLayout rootWrap, chatList;
    private ScrollView chatScroll;
    private EditText inputEt;
    private TextView sendBtn;
    private LinearLayout pendingBubble;
    private boolean busy = false;
    private int session = 0;

    @Override
    public boolean showBottomNav() {
        return true;
    }

    @Override
    public String tabKey() {
        return "resources";
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, Bundle savedInstanceState) {
        final Context ctx = getContext();
        rootWrap = Ui.column(ctx);
        rootWrap.setBackgroundColor(C.BG);

        // 顶部标题栏
        LinearLayout header = Ui.column(ctx);
        header.setPadding(dp(18), dp(15), dp(18), dp(10));
        LinearLayout titleRow = Ui.row(ctx);

        TextView mark = Ui.tv(ctx, "寻", 18, C.WHITE, 3);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.shape(C.TEAL_DARK, 11));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(38), dp(38));
        mlp.rightMargin = dp(11);
        titleRow.addView(mark, mlp);

        LinearLayout titleCol = Ui.column(ctx);
        titleCol.addView(Ui.tv(ctx, "墨寻 · 资源官", 19, C.INK, 3));
        TextView sub = Ui.tv(ctx, "内置机器人 · 免费额度 / API 申请 / GitHub 开源雷达", 11, C.MUTED, 0);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        titleCol.addView(sub, Ui.matchWrap(3));
        titleRow.addView(titleCol, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView reset = Ui.tv(ctx, "新对话", 12, C.TEAL_DARK, 4);
        reset.setPadding(dp(10), dp(7), dp(10), dp(7));
        reset.setBackground(Ui.rippleStroke(C.SURFACE, 14, C.LINE, 1, 0x1A2F6B62));
        reset.setOnClickListener(v -> resetChat());
        titleRow.addView(reset);
        header.addView(titleRow);

        LinearLayout safeBar = Ui.row(ctx);
        safeBar.setPadding(dp(11), dp(8), dp(11), dp(8));
        safeBar.setBackground(Ui.shape(C.GOLD_SOFT, 12));
        TextView shield = Ui.tv(ctx, "盾", 10, 0xFF7A5A25, 4);
        shield.setGravity(Gravity.CENTER);
        shield.setBackground(Ui.shape(0xFFEBD9B8, 6));
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(dp(20), dp(20));
        shlp.rightMargin = dp(8);
        safeBar.addView(shield, shlp);
        TextView safeTv = Ui.tv(ctx, "只找官方入口与公开项目，不抓取、不共享、不内置任何人的 API Key。", 11, 0xFF7A5A25, 0);
        safeTv.setLineSpacing(dp(3), 1f);
        safeBar.addView(safeTv, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(safeBar, Ui.matchWrap(11));
        rootWrap.addView(header);

        // 对话滚动区
        chatScroll = new ScrollView(ctx);
        chatScroll.setFillViewport(true);
        chatScroll.setClipToPadding(false);
        chatScroll.setVerticalScrollBarEnabled(false);
        chatList = Ui.column(ctx);
        chatList.setPadding(dp(14), dp(4), dp(14), dp(18));
        chatScroll.addView(chatList, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rootWrap.addView(chatScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 底部输入栏
        LinearLayout bar = Ui.row(ctx);
        bar.setBackgroundColor(C.SURFACE);
        bar.setElevation(dp(10));
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        inputEt = Ui.input(ctx, "问免费额度、API 申请或 GitHub 开源工具…", 1);
        inputEt.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
        inputEt.setImeOptions(EditorInfo.IME_ACTION_SEND);
        inputEt.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submit();
                return true;
            }
            return false;
        });
        bar.addView(inputEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        sendBtn = Ui.tv(ctx, "检索", 14, C.WHITE, 1);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setPadding(dp(16), dp(13), dp(16), dp(13));
        sendBtn.setBackground(Ui.ripple(C.TEAL_DARK, 14, 0x33FFFFFF));
        sendBtn.setClickable(true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = dp(9);
        bar.addView(sendBtn, slp);
        sendBtn.setOnClickListener(v -> submit());
        rootWrap.addView(bar);

        if (lastQuery != null && lastReply != null) {
            addUserBubble(lastQuery);
            addReplyBubble(lastReply);
        } else {
            addWelcome();
        }
        scrollBottom();
        return rootWrap;
    }

    private void addWelcome() {
        final Context ctx = getContext();
        LinearLayout bubble = botBubble();
        LinearLayout head = Ui.row(ctx);
        head.addView(miniSeal("寻"));
        LinearLayout hc = Ui.column(ctx);
        hc.setPadding(dp(8), 0, 0, 0);
        hc.addView(Ui.tv(ctx, "墨寻 · 资源官", 12, C.TEAL_DARK, 4));
        hc.addView(Ui.tv(ctx, "公开检索 · 无需登录 · 不内置他人密钥", 10, C.MUTED_LIGHT, 0), Ui.matchWrap(2));
        head.addView(hc, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bubble.addView(head);

        TextView intro = Ui.tv(ctx, "我是内置在墨章里的资源检索机器人，可以帮你做三件事：\n① 汇总主流大模型的官方免费额度与 API Key 申请入口，并支持复制 Base URL；\n② 实时检索公开网页，找额度盘点与避坑说明；\n③ 在 GitHub 上搜索小说写作、漫画、配音、Markdown / Word 等开源工具。\n\n我不会抓取、共享或内置任何人的 API Key。想用大模型，请点官方入口，用本人账号自行申请密钥。点击下方快捷问题，或直接输入需求。", 13, C.INK_SOFT, 0);
        intro.setLineSpacing(dp(5), 1f);
        bubble.addView(intro, Ui.matchWrap(9));

        TextView qtitle = Ui.tv(ctx, "试试这样问", 11, C.ACCENT, 4);
        bubble.addView(qtitle, Ui.matchWrap(13));

        FlowLayout flow = new FlowLayout(ctx);
        flow.setGaps(dp(7), dp(7));
        for (String q : QUICK_QUERIES) {
            TextView chip = Ui.chip(ctx, q, false);
            chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setPadding(dp(11), dp(7), dp(11), dp(7));
            final String query = q;
            chip.setOnClickListener(v -> submitText(query));
            flow.addView(chip);
        }
        bubble.addView(flow, Ui.matchWrap(8));

        TextView tip = Ui.tv(ctx, "结果来自公开搜索与 GitHub API，额度、限流、活动与项目许可证以原站为准；请勿在聊天中粘贴你的 API Key。", 10.5f, C.MUTED_LIGHT, 0);
        tip.setLineSpacing(dp(3), 1f);
        bubble.addView(tip, Ui.matchWrap(12));
    }

    private void resetChat() {
        if (busy) {
            session++;
            busy = false;
            if (sendBtn != null) sendBtn.setAlpha(1f);
            pendingBubble = null;
        }
        lastQuery = null;
        lastReply = null;
        if (chatList != null) {
            chatList.removeAllViews();
            addWelcome();
            scrollBottom();
        }
    }

    private void submit() {
        if (inputEt == null) return;
        String raw = inputEt.getText().toString().trim();
        if (raw.isEmpty()) {
            toast("先输入想找的免费额度、Key 申请或 GitHub 项目");
            return;
        }
        if (busy) {
            toast("墨寻还在检索，请稍候");
            return;
        }
        if (ResourceBot.containsSecret(raw)) {
            // 安全拦截：疑似密钥不发送给任何网络服务，也不进入对话记录。
            addUserBubble("[已拦截：输入包含疑似 API Key，未发送、未保存]");
            LinearLayout bubble = botBubble();
            bubble.addView(Ui.tv(getContext(), "安全拦截", 12, C.ACCENT, 4));
            TextView msg = Ui.tv(getContext(), "你输入的内容里疑似包含 API Key / Token，我已拦截，不会把它发送给搜索服务或保存到对话里。\n\n请不要把密钥发给任何人、粘贴到聊天或提交到公开仓库；如果已经泄露，请立刻到对应平台控制台作废并重建。你可以改用不含密钥的提问，例如“智谱免费额度怎么申请”。", 13, C.INK_SOFT, 0);
            msg.setLineSpacing(dp(5), 1f);
            bubble.addView(msg, Ui.matchWrap(7));
            chatList.addView(bubble, Ui.matchWrap(9));
            inputEt.setText("");
            scrollBottom();
            return;
        }
        submitText(raw);
    }

    private void submitText(final String raw) {
        if (busy || chatList == null) return;
        final Context ctx = getContext();
        if (ctx == null) return;
        busy = true;
        sendBtn.setAlpha(0.45f);
        hideKeyboard();
        inputEt.setText("");
        if (lastQuery == null) {
            // 第一次提问时清掉欢迎卡，保留更清爽的对话区
            chatList.removeAllViews();
        }
        addUserBubble(raw);

        pendingBubble = botBubble();
        LinearLayout ph = Ui.row(ctx);
        ph.addView(miniSeal("寻"));
        TextView pt = Ui.tv(ctx, "墨寻正在检索公开网页与 GitHub，请稍候…", 12.5f, C.MUTED, 0);
        LinearLayout.LayoutParams ptlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ptlp.leftMargin = dp(8);
        ph.addView(pt, ptlp);
        pendingBubble.addView(ph);
        chatList.addView(pendingBubble, Ui.matchWrap(9));
        scrollBottom();

        final int mySession = ++session;
        final MainActivity activity = act();
        activity.executor.execute(() -> {
            ResourceBot.Reply reply;
            try {
                reply = ResourceBot.ask(raw);
            } catch (Throwable t) {
                reply = new ResourceBot.Reply();
                reply.query = ResourceBot.sanitize(raw);
                reply.summary = "检索时遇到问题：" + (t.getMessage() == null ? "未知错误" : ResourceBot.sanitize(t.getMessage()));
                reply.webError = "网络检索失败";
                reply.githubError = "GitHub 检索失败";
            }
            final ResourceBot.Reply finalReply = reply;
            activity.mainHandler.post(() -> {
                if (mySession != session) return;
                lastQuery = ResourceBot.sanitize(raw);
                lastReply = finalReply;
                if (!isAdded() || getView() == null || chatList == null) return;
                busy = false;
                if (sendBtn != null) sendBtn.setAlpha(1f);
                if (pendingBubble != null) {
                    chatList.removeView(pendingBubble);
                    pendingBubble = null;
                }
                addReplyBubble(finalReply);
                scrollBottom();
            });
        });
    }

    private void addUserBubble(String text) {
        Context ctx = getContext();
        if (ctx == null) return;
        LinearLayout row = Ui.row(ctx);
        row.addView(new View(ctx), Ui.mp(0, 1, 1f));
        TextView bubble = Ui.tv(ctx, text, 14, C.WHITE, 0);
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        bubble.setBackground(Ui.shape(C.TEAL_DARK, 17));
        bubble.setLineSpacing(dp(4), 1f);
        bubble.setMaxWidth(dp(286));
        row.addView(bubble);
        chatList.addView(row, Ui.matchWrap(8));
    }

    private void addReplyBubble(ResourceBot.Reply r) {
        Context ctx = getContext();
        if (ctx == null || r == null) return;
        LinearLayout bubble = botBubble();

        LinearLayout head = Ui.row(ctx);
        head.addView(miniSeal("寻"));
        LinearLayout hc = Ui.column(ctx);
        hc.setPadding(dp(8), 0, 0, 0);
        hc.addView(Ui.tv(ctx, "墨寻 · 资源官", 12, C.TEAL_DARK, 4));
        String subline = r.totalCount() > 0
                ? "已汇总 " + r.totalCount() + " 条结果 · 官方入口 " + r.providers.size() + " · 网页 " + r.web.size() + " · GitHub " + r.repos.size()
                : "本次检索结果";
        hc.addView(Ui.tv(ctx, subline, 10, C.MUTED_LIGHT, 0), Ui.matchWrap(2));
        head.addView(hc, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView live = Ui.tv(ctx, "实时检索", 10, C.TEAL, 4);
        live.setPadding(dp(8), dp(4), dp(8), dp(4));
        live.setBackground(Ui.shape(C.TEAL_SOFT, 8));
        head.addView(live);
        bubble.addView(head);

        TextView summary = Ui.tv(ctx, r.summary, 13, C.INK_SOFT, 0);
        summary.setLineSpacing(dp(5), 1f);
        bubble.addView(summary, Ui.matchWrap(9));

        if (!TextUtils.isEmpty(r.safetyNote)) {
            TextView warn = Ui.tv(ctx, "安全提示：" + r.safetyNote, 12, 0xFF7A5A25, 0);
            warn.setLineSpacing(dp(4), 1f);
            warn.setPadding(dp(11), dp(9), dp(11), dp(9));
            warn.setBackground(Ui.shape(C.GOLD_SOFT, 11));
            bubble.addView(warn, Ui.matchWrap(10));
        }

        // 1. 官方免费额度入口
        if (!r.providers.isEmpty()) {
            bubble.addView(sectionLabel("官方免费额度 / API Key 申请入口", "核对至 2026.12"), Ui.matchWrap(14));
            for (ResourceBot.Provider p : r.providers) {
                bubble.addView(buildProviderCard(p));
            }
        }

        // 2. 公开网页结果
        bubble.addView(sectionLabel("公开网页检索", r.web.isEmpty() ? "暂无结果" : r.web.size() + " 条"), Ui.matchWrap(14));
        if (!r.web.isEmpty()) {
            for (ResourceBot.Item it : r.web) {
                bubble.addView(buildWebCard(it));
            }
        }
        if (!TextUtils.isEmpty(r.webError) && r.web.isEmpty()) {
            TextView err = Ui.tv(ctx, "网页检索暂不可用：" + r.webError + "。可稍后重试，官方入口仍可直接使用。", 12, C.MUTED, 0);
            err.setLineSpacing(dp(4), 1f);
            bubble.addView(err, Ui.matchWrap(4));
        }

        // 3. GitHub 开源项目
        if (r.githubIntent || !r.repos.isEmpty()) {
            bubble.addView(sectionLabel("GitHub 开源项目", r.repos.isEmpty() ? "暂无结果" : r.repos.size() + " 个"), Ui.matchWrap(14));
            if (!r.repos.isEmpty()) {
                for (ResourceBot.Item it : r.repos) {
                    bubble.addView(buildRepoCard(it));
                }
            }
            if (!TextUtils.isEmpty(r.githubError)) {
                TextView err = Ui.tv(ctx, "GitHub 说明：" + r.githubError, 11, 0xFF80663B, 0);
                err.setLineSpacing(dp(4), 1f);
                err.setPadding(dp(10), dp(8), dp(10), dp(8));
                err.setBackground(Ui.shape(C.GOLD_SOFT, 10));
                bubble.addView(err, Ui.matchWrap(8));
            }
        }

        View div = new View(ctx);
        div.setBackgroundColor(C.LINE);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.7f)));
        divLp.topMargin = dp(13);
        bubble.addView(div, divLp);

        TextView foot = Ui.tv(ctx, "结果来自实时公开搜索与 GitHub API；平台活动、额度、限流与项目许可证以原站为准。申请 Key 请只走官网，不要购买或使用来源不明的共享密钥。", 10.5f, C.MUTED_LIGHT, 0);
        foot.setLineSpacing(dp(3), 1f);
        bubble.addView(foot, Ui.matchWrap(8));

        chatList.addView(bubble, Ui.matchWrap(9));
    }

    private LinearLayout botBubble() {
        Context ctx = getContext();
        LinearLayout b = Ui.column(ctx);
        b.setPadding(dp(14), dp(13), dp(14), dp(12));
        b.setBackground(Ui.shapeStroke(C.SURFACE, 19, C.LINE, 1));
        return b;
    }

    private TextView miniSeal(String text) {
        Context ctx = getContext();
        TextView seal = Ui.tv(ctx, text, 11, C.WHITE, 3);
        seal.setGravity(Gravity.CENTER);
        seal.setBackground(Ui.shape(C.TEAL_DARK, 8));
        seal.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        return seal;
    }

    private LinearLayout sectionLabel(String title, String hint) {
        Context ctx = getContext();
        LinearLayout row = Ui.row(ctx);
        View bar = new View(ctx);
        bar.setBackgroundColor(C.ACCENT);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(3), dp(13));
        blp.rightMargin = dp(7);
        row.addView(bar, blp);
        row.addView(Ui.tv(ctx, title, 13, C.INK, 3));
        TextView h = Ui.tv(ctx, hint, 10, C.MUTED_LIGHT, 0);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.leftMargin = dp(8);
        row.addView(h, hlp);
        // 返回 row 作为不可见壳：用容器包一层保证宽度充满
        LinearLayout wrap = Ui.column(ctx);
        wrap.addView(row);
        return wrap;
    }

    private LinearLayout buildProviderCard(final ResourceBot.Provider p) {
        final Context ctx = getContext();
        LinearLayout card = Ui.column(ctx);
        card.setPadding(dp(11), dp(10), dp(11), dp(10));
        card.setBackground(Ui.shapeStroke(C.BG, 14, C.LINE, 1));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(7);
        card.setLayoutParams(clp);

        LinearLayout head = Ui.row(ctx);
        TextView badge = Ui.tv(ctx, p.badge, p.badge.length() > 1 ? 11 : 13, C.WHITE, 3);
        badge.setGravity(Gravity.CENTER);
        int accent;
        try {
            accent = Color.parseColor(p.accentHex);
        } catch (Exception e) {
            accent = C.TEAL;
        }
        badge.setBackground(Ui.shape(accent, 9));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(30), dp(30));
        blp.rightMargin = dp(9);
        head.addView(badge, blp);

        LinearLayout hc = Ui.column(ctx);
        hc.addView(Ui.tv(ctx, p.name, 14, C.INK, 4));
        hc.addView(Ui.tv(ctx, p.region + "平台 · 官方入口", 10, C.MUTED_LIGHT, 0), Ui.matchWrap(2));
        head.addView(hc, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView openApply = smallButton("去申请 Key", C.TEAL_DARK, C.WHITE);
        openApply.setOnClickListener(v -> openUrl(p.applyUrl));
        head.addView(openApply);
        card.addView(head);

        TextView hint = Ui.tv(ctx, p.freeHint, 12, C.INK_SOFT, 0);
        hint.setLineSpacing(dp(4), 1f);
        card.addView(hint, Ui.matchWrap(8));

        TextView base = Ui.tv(ctx, "Base URL  " + p.baseUrl, 11, C.TEAL_DARK, 4);
        base.setTextIsSelectable(true);
        base.setPadding(dp(8), dp(6), dp(8), dp(6));
        base.setBackground(Ui.shape(C.TEAL_SOFT, 8));
        card.addView(base, Ui.matchWrap(8));

        LinearLayout btns = Ui.row(ctx);
        TextView copy = smallButton("复制 Base URL", C.TEAL_SOFT, C.TEAL_DARK);
        copy.setOnClickListener(v -> copyText("Base URL", p.baseUrl));
        LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cplp.rightMargin = dp(7);
        btns.addView(copy, cplp);
        TextView console = smallButton("打开控制台", C.SURFACE, C.TEAL_DARK);
        console.setBackground(Ui.rippleStroke(C.SURFACE, 11, C.LINE, 1, 0x1A2F6B62));
        console.setOnClickListener(v -> openUrl(p.consoleUrl));
        btns.addView(console);
        card.addView(btns, Ui.matchWrap(8));
        return card;
    }

    private LinearLayout buildWebCard(final ResourceBot.Item it) {
        final Context ctx = getContext();
        LinearLayout card = Ui.column(ctx);
        card.setPadding(dp(11), dp(10), dp(11), dp(9));
        card.setBackground(Ui.rippleStroke(C.BG, 13, C.LINE, 1, 0x142F6B62));
        card.setClickable(true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(7);
        card.setLayoutParams(clp);

        TextView title = Ui.tv(ctx, it.title, 13, C.INK, 4);
        title.setLineSpacing(dp(4), 1f);
        card.addView(title);
        if (!TextUtils.isEmpty(it.snippet)) {
            TextView sn = Ui.tv(ctx, it.snippet, 12, C.MUTED, 0);
            sn.setLineSpacing(dp(4), 1f);
            card.addView(sn, Ui.matchWrap(5));
        }
        String meta = (TextUtils.isEmpty(it.host) ? "网页" : it.host) + " · 点击打开原文 ›";
        TextView host = Ui.tv(ctx, meta, 11, C.TEAL_DARK, 4);
        card.addView(host, Ui.matchWrap(7));
        card.setOnClickListener(v -> openUrl(it.url));
        return card;
    }

    private LinearLayout buildRepoCard(final ResourceBot.Item it) {
        final Context ctx = getContext();
        LinearLayout card = Ui.column(ctx);
        card.setPadding(dp(11), dp(10), dp(11), dp(9));
        card.setBackground(Ui.rippleStroke(C.BG, 13, C.LINE, 1, 0x142F6B62));
        card.setClickable(true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(7);
        card.setLayoutParams(clp);

        LinearLayout top = Ui.row(ctx);
        TextView gh = Ui.tv(ctx, "GH", 9, C.WHITE, 4);
        gh.setGravity(Gravity.CENTER);
        gh.setBackground(Ui.shape(C.INK, 6));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(24), dp(20));
        glp.rightMargin = dp(7);
        top.addView(gh, glp);
        TextView name = Ui.tv(ctx, it.title, 13, C.TEAL_DARK, 4);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(name, Ui.mp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);

        if (!TextUtils.isEmpty(it.snippet)) {
            TextView sn = Ui.tv(ctx, it.snippet, 12, C.INK_SOFT, 0);
            sn.setLineSpacing(dp(4), 1f);
            card.addView(sn, Ui.matchWrap(6));
        }
        String meta = TextUtils.isEmpty(it.meta) ? "github.com · 打开仓库 ›" : it.meta + " · 打开仓库 ›";
        TextView m = Ui.tv(ctx, meta, 11, C.MUTED, 0);
        card.addView(m, Ui.matchWrap(6));
        card.setOnClickListener(v -> openUrl(it.url));
        return card;
    }

    private TextView smallButton(String text, int bg, int fg) {
        Context ctx = getContext();
        TextView t = Ui.tv(ctx, text, 11.5f, fg, 4);
        t.setPadding(dp(10), dp(7), dp(10), dp(7));
        t.setBackground(Ui.ripple(bg, 11, 0x22FFFFFF));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    private void openUrl(String url) {
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
            toast("链接无效");
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("没有可用的浏览器，无法打开链接");
        }
    }

    private void copyText(String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(label, text));
                toast("已复制 " + label + "：" + text);
            }
        } catch (Exception e) {
            toast("复制失败");
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && inputEt != null) imm.hideSoftInputFromWindow(inputEt.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    private void scrollBottom() {
        if (chatScroll == null) return;
        chatScroll.post(() -> {
            if (chatScroll != null) chatScroll.fullScroll(View.FOCUS_DOWN);
        });
    }
}