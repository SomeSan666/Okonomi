package com.example.okonomi.data.local;

/*
Protocol Buffersファイルのローカル読み書き・シリアライズ／デシリアライズ処理（BinderRepository から呼び出す）。
* */
import android.content.Context;
import com.example.okonomi.BinderDataProto.Binder;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ProtoFileDataSource {

    private static final String DIR_NAME = "binders";
    private static final String FILE_EXTENSION = ".pb";

    private final File binderDir;

    public ProtoFileDataSource(Context context) {
        this.binderDir = new File(context.getApplicationContext().getFilesDir(), DIR_NAME);
        if (!binderDir.exists()) {
            binderDir.mkdirs();
        }
    }

    public void saveBinder(Binder binder) throws IOException {
        if (binder == null || binder.getId().isEmpty()) {
            throw new IllegalArgumentException("BinderまたはIDが空です");
        }

        File targetFile = getBinderFile(binder.getId());
        File tempFile = new File(binderDir, sanitizeId(binder.getId()) + FILE_EXTENSION + ".tmp");

        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            binder.writeTo(fos);
            fos.flush();
        } catch (IOException e) {
            if (tempFile.exists()) {
                tempFile.delete();
            }
            throw e;
        }

        if (targetFile.exists() && !targetFile.delete()) {
            tempFile.delete();
            throw new IOException("既存ファイルの置き換えに失敗しました: " + targetFile.getName());
        }

        if (!tempFile.renameTo(targetFile)) {
            tempFile.delete();
            throw new IOException("一時ファイルのリネームに失敗しました: " + targetFile.getName());
        }
    }

    public Binder loadBinder(String binderId) throws IOException {
        File file = getBinderFile(binderId);
        if (!file.exists()) {
            return null;
        }

        try (FileInputStream fis = new FileInputStream(file)) {
            return Binder.parseFrom(fis);
        }
    }

    public List<Binder> loadAllBinders() throws IOException {
        List<Binder> result = new ArrayList<>();
        File[] files = binderDir.listFiles((dir, name) -> name.endsWith(FILE_EXTENSION));

        if (files == null) {
            return result;
        }

        for (File file : files) {
            try (FileInputStream fis = new FileInputStream(file)) {
                result.add(Binder.parseFrom(fis));
            }
        }
        return result;
    }

    public boolean deleteBinder(String binderId) {
        File file = getBinderFile(binderId);
        if (!file.exists()) {
            return true;
        }
        return file.delete();
    }

    public boolean exists(String binderId) {
        return getBinderFile(binderId).exists();
    }

    public File getBinderFile(String binderId) {
        return new File(binderDir, sanitizeId(binderId) + FILE_EXTENSION);
    }

    private String sanitizeId(String binderId) {
        if (binderId == null || binderId.trim().isEmpty()) {
            throw new IllegalArgumentException("binderIdが不正です");
        }
        return binderId.replaceAll("[^a-zA-Z0-9_-]", "_");
    }
}