package com.mozhang.novel;

import android.app.Activity;
import android.app.Fragment;
import android.app.FragmentManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 单 Activity + Fragment 架构：底部五个页签，详情/生成页全屏压栈。 */
public class MainActivity extends Activity {
    public Store store;
    public Prefs prefs;
    public NovelGenerator generator;
    public ExecutorService executor;
    public android.os.Handler mainHandler;

    private FrameLayout container;
    private LinearLayout bottomNav;
    private final List<TabItem> tabs = new ArrayList<>();
    private String currentTab = "home";

    private static class TabItem {
        String key, label;
        LinearLayout view;
        ImageView icon;
        TextView text;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.AppHolder.ctx = getApplicationContext();
        store = new Store(this);
        prefs = new Prefs(this);
        generator = new NovelGenerator();
        executor = Executors.newCachedThreadPool();
        mainHandler = new android.os.Handler(getMainLooper());

        Window w = getWindow();
        w.setStatusBarColor(C.BG);
        w.setNavigationBarColor(C.SURFACE);
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        w.getDecorView().setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(C.BG);

        container = new FrameLayout(this);
        container.setId(R.id.container);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(container, clp);

        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setBackgroundColor(C.SURFACE);
        bottomNav.setElevation(Ui.dp(this, 12));
        bottomNav.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        buildTabs();

        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 68));
        blp.gravity = Gravity.BOTTOM;
        root.addView(bottomNav, blp);

        setContentView(root);

        if (savedInstanceState == null) {
            showTab("home");
        }
    }

    private void buildTabs() {
        String[][] defs = {
                {"home", "创作", "ic_home"},
                {"library", "书架", "ic_library"},
                {"resources", "资源", "ic_radar"},
                {"platforms", "上架", "ic_compass"},
                {"settings", "我的", "ic_settings"}
        };
        for (String[] d : defs) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setClickable(true);
            item.setFocusable(true);
            item.setBackground(Ui.ripple(0x00000000, 16, 0x1A2F6B62));
            item.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));

            ImageView icon = new ImageView(this);
            int iconId = getResources().getIdentifier(d[2], "drawable", getPackageName());
            icon.setImageResource(iconId);
            int is = Ui.dp(this, 23);
            item.addView(icon, new LinearLayout.LayoutParams(is, is));

            TextView label = Ui.tv(this, d[1], 11, C.MUTED, 0);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = Ui.dp(this, 4);
            item.addView(label, tlp);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            bottomNav.addView(item, lp);

            TabItem ti = new TabItem();
            ti.key = d[0];
            ti.label = d[1];
            ti.view = item;
            ti.icon = icon;
            ti.text = label;
            tabs.add(ti);

            final String key = d[0];
            item.setOnClickListener(v -> showTab(key));
        }
    }

    private void selectTabUi(String key) {
        for (TabItem t : tabs) {
            boolean sel = t.key.equals(key);
            int color = sel ? C.TEAL_DARK : C.MUTED_LIGHT;
            t.icon.setColorFilter(color);
            t.text.setTextColor(color);
            t.text.setTypeface(sel ? Ui.medium() : Ui.sans(Typeface.NORMAL));
            t.view.setAlpha(sel ? 1f : 0.86f);
        }
    }

    public void showTab(String key) {
        currentTab = key;
        getFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        BaseFragment f;
        switch (key) {
            case "library":
                f = new LibraryFragment();
                break;
            case "resources":
                f = new ResourcesFragment();
                break;
            case "platforms":
                f = new PlatformsFragment();
                break;
            case "settings":
                f = new SettingsFragment();
                break;
            default:
                key = "home";
                currentTab = "home";
                f = new HomeFragment();
                break;
        }
        getFragmentManager().beginTransaction().replace(R.id.container, f).commit();
        getFragmentManager().executePendingTransactions();
        syncBottomNav();
    }

    public void openPage(BaseFragment f) {
        getFragmentManager().beginTransaction()
                .replace(R.id.container, f)
                .addToBackStack("page_" + System.nanoTime())
                .commit();
        getFragmentManager().executePendingTransactions();
        syncBottomNav();
    }

    public void openWork(String projectId) {
        prefs.setSelectedProjectId(projectId);
        openPage(WorkDetailFragment.newInstance(projectId, "novel"));
    }

    public void openWorkAdvice(String projectId) {
        prefs.setSelectedProjectId(projectId);
        openPage(WorkDetailFragment.newInstance(projectId, "advice"));
    }

    public void openPlatform(String key) {
        openPage(PlatformDetailFragment.newInstance(key));
    }

    public void replacePage(BaseFragment f) {
        getFragmentManager().beginTransaction().replace(R.id.container, f).commit();
        getFragmentManager().executePendingTransactions();
        syncBottomNav();
    }

    public void openGeneration(String seedJson) {
        // 生成页不压入返回栈：成功后整页替换为作品页，取消则回到创作台
        replacePage(GenerationFragment.newInstance(seedJson));
    }

    private void syncBottomNav() {
        Fragment f = getFragmentManager().findFragmentById(R.id.container);
        boolean show = f instanceof BaseFragment && ((BaseFragment) f).showBottomNav();
        bottomNav.setVisibility(show ? View.VISIBLE : View.GONE);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) container.getLayoutParams();
        lp.bottomMargin = show ? Ui.dp(this, 68) : 0;
        container.setLayoutParams(lp);
        if (show) selectTabUi(((BaseFragment) f).tabKey());
    }

    @Override
    public void onBackPressed() {
        Fragment f = getFragmentManager().findFragmentById(R.id.container);
        if (f instanceof BaseFragment && ((BaseFragment) f).onBackPressed()) return;
        if (getFragmentManager().getBackStackEntryCount() > 0) {
            getFragmentManager().popBackStackImmediate();
            syncBottomNav();
        } else if (f instanceof BaseFragment && !((BaseFragment) f).showBottomNav()) {
            showTab("home");
        } else if (!"home".equals(currentTab)) {
            showTab("home");
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null) executor.shutdownNow();
    }
}