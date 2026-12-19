package com.mozhang.novel;

/** 小说生成引擎的统一回调。onProgress 会在后台线程被调用。 */
public interface GeneratorCallback {
    void onProgress(int percent, String stage, String detail);

    void onSuccess(NovelProject project);

    void onError(String message, boolean canRetryOffline);
}