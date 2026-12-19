package com.mozhang.novel;

import android.content.Context;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 本地书架：把作品以 JSON 保存在应用私有目录，不依赖网络与账号。 */
public class Store {
    private static final String FILE_NAME = "novels.json";
    private final Context context;

    public Store(Context context) {
        this.context = context.getApplicationContext();
    }

    public synchronized List<NovelProject> loadAll() {
        List<NovelProject> list = new ArrayList<>();
        File f = new File(context.getFilesDir(), FILE_NAME);
        if (!f.exists()) return list;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                if (arr.optJSONObject(i) != null) list.add(NovelProject.fromJson(arr.optJSONObject(i)));
            }
        } catch (Exception ignored) {
        }
        sort(list);
        return list;
    }

    private void sort(List<NovelProject> list) {
        Collections.sort(list, new Comparator<NovelProject>() {
            @Override
            public int compare(NovelProject a, NovelProject b) {
                return Long.compare(b.updatedAt, a.updatedAt);
            }
        });
    }

    private void saveAll(List<NovelProject> list) {
        JSONArray arr = new JSONArray();
        for (NovelProject p : list) arr.put(p.toJson());
        File f = new File(context.getFilesDir(), FILE_NAME);
        File tmp = new File(context.getFilesDir(), FILE_NAME + ".tmp");
        try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            w.write(arr.toString());
            w.flush();
        } catch (Exception ignored) {
            return;
        }
        if (tmp.exists()) {
            //noinspection ResultOfMethodCallIgnored
            tmp.renameTo(f);
        }
    }

    public synchronized void upsert(NovelProject p) {
        if (p == null) return;
        if (p.updatedAt == 0) p.updatedAt = System.currentTimeMillis();
        List<NovelProject> list = loadAll();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(p.id)) {
                list.set(i, p);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(p);
        sort(list);
        saveAll(list);
    }

    public synchronized NovelProject get(String id) {
        if (id == null) return null;
        for (NovelProject p : loadAll()) if (p.id.equals(id)) return p;
        return null;
    }

    public synchronized NovelProject latest() {
        List<NovelProject> list = loadAll();
        return list.isEmpty() ? null : list.get(0);
    }

    public synchronized void delete(String id) {
        List<NovelProject> list = loadAll();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id.equals(id)) list.remove(i);
        }
        saveAll(list);
    }

    public synchronized boolean isEmpty() {
        return loadAll().isEmpty();
    }
}