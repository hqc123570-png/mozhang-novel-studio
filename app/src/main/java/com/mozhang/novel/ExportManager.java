package com.mozhang.novel;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** 导出 Word / PNG：应用私有目录留档 + Android 10+ 同步保存到「下载/墨章小说」+ 系统分享面板。 */
public final class ExportManager {
    public static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private ExportManager() {
    }

    public static void exportDocx(Context ctx, String fileName, byte[] data) {
        exportBytes(ctx, safeName(fileName, ".docx"), DOCX_MIME, data);
    }

    public static void exportPng(Context ctx, String fileName, Bitmap bmp) {
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
            exportBytes(ctx, safeName(fileName, ".png"), "image/png", bos.toByteArray());
        } catch (Exception e) {
            Toast.makeText(ctx, "导出图片失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String safeName(String name, String ext) {
        String s = name == null ? "未命名" : name.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (s.isEmpty()) s = "未命名";
        if (!s.toLowerCase().endsWith(ext)) s += ext;
        return s;
    }

    private static void exportBytes(Context ctx, String fileName, String mime, byte[] data) {
        try {
            File dir = new File(ctx.getExternalFilesDir(null), "exports");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, fileName);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(data);
            }

            boolean savedToDownloads = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                savedToDownloads = saveToDownloads(ctx, fileName, mime, data);
            }

            Uri shareUri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", out);
            String msg = savedToDownloads
                    ? "已保存到「下载/墨章小说」\n" + fileName + "\n\n也可以立即分享或发送到其他应用。"
                    : "文件已生成：\n" + fileName + "\n\n点击下方按钮分享或发送到其他应用。";

            new AlertDialog.Builder(ctx)
                    .setTitle("导出完成")
                    .setMessage(msg)
                    .setPositiveButton("分享 / 发送", (dialog, which) -> shareFile(ctx, shareUri, mime))
                    .setNegativeButton("完成", null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(ctx, "导出失败：" + (e.getMessage() == null ? "未知错误" : e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private static boolean saveToDownloads(Context ctx, String fileName, String mime, byte[] data) {
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, mime);
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/墨章小说");
            values.put(MediaStore.Downloads.IS_PENDING, 1);
            Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return false;
            try (OutputStream os = ctx.getContentResolver().openOutputStream(uri)) {
                if (os == null) return false;
                os.write(data);
                os.flush();
            }
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            ctx.getContentResolver().update(uri, values, null, null);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void shareFile(Context ctx, Uri uri, String mime) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType(mime);
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        Intent chooser = Intent.createChooser(send, "分享到");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(chooser);
    }

    public static void shareText(Context ctx, String text) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        Intent chooser = Intent.createChooser(send, "分享到");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(chooser);
    }
}