package com.example.okonomi.data.share;

/**
 * 外部共有用の.dpファイル一時生成,受け取った.dpファイルの読み込み・復元
 *  */

import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.example.okonomi.BinderDataProto.Binder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ProtoShareDataSource {

    private static final String SHARE_CACHE_DIR = "shared_binders";
    private static final String FILE_EXTENSION = ".pb";

    private final Context appContext;
    private final File shareDir;

    public ProtoShareDataSource(Context context) {
        this.appContext = context.getApplicationContext();
        // 永続保存（filesDir）ではなく、共有用の一時キャッシュ（cacheDir）を使用
        this.shareDir = new File(appContext.getCacheDir(), SHARE_CACHE_DIR);
        if (!shareDir.exists()) {
            shareDir.mkdirs();
        }
    }


    //送信側】Binderを共有用の.pbファイルとしてキャッシュへ書き出し、Fileオブジェクトを返す

    public File createShareFile(Binder binder) throws IOException {
        if (binder == null || binder.getId().isEmpty()) {
            throw new IllegalArgumentException("BinderまたはIDが空です");
        }

        String fileName = sanitizeFileName(binder.getId()) + FILE_EXTENSION;
        File shareFile = new File(shareDir, fileName);

        try (FileOutputStream fos = new FileOutputStream(shareFile)) {
            binder.writeTo(fos);
            fos.flush();
        }
        return shareFile;
    }

    //送信側】他アプリへ安全に共有するためのContent Uriを発行する
    //※ShareValidatorで共有許可の検証を通過した後に呼び出す
    public Uri createShareUri(Binder binder) throws IOException {
        File shareFile = createShareFile(binder);
        String authority = appContext.getPackageName() + ".fileprovider";
        return FileProvider.getUriForFile(appContext, authority, shareFile);
    }

    //受信側】外部から受け取ったUri（.pbファイル）を読み込み、Binderへデシリアライズする
    public Binder importFromUri(Uri uri) throws IOException {
        if (uri == null) {
            throw new IllegalArgumentException("読み込み対象のUriがnullです");
        }

        try (InputStream is = appContext.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Uriからストリームを開けませんでした: " + uri);
            }
            return Binder.parseFrom(is);
        }
    }

    //共有用に作成した一時キャッシュファイルをすべて削除する
    public void clearShareCache() {
        File[] files = shareDir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            file.delete();
        }
    }

    private String sanitizeFileName(String raw) {
        return raw.replaceAll("[^a-zA-Z0-9_-]", "_");
    }
}