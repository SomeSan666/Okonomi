package com.example.okonomi.util;

/**
 * 受信済みshareIdを記録し、重複取り込みを防止
 */
import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public class ShareSyncPrefs {
    private static final String PREF_NAME = "okonomi_share_sync_prefs";
    private static final String KEY_IMPORTED_IDS = "imported_share_ids";

    public static boolean isImported(Context context, String shareId) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        Set<String> ids = prefs.getStringSet(KEY_IMPORTED_IDS, new HashSet<>());
        return ids != null && ids.contains(shareId);
    }

    public static void markAsImported(Context context, String shareId) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        // 元のSetを直接変更すると保存されないAndroid仕様のため、必ずコピーを作る
        Set<String> current = prefs.getStringSet(KEY_IMPORTED_IDS, new HashSet<>());
        Set<String> updated = new HashSet<>(current != null ? current : new HashSet<>());
        updated.add(shareId);
        prefs.edit().putStringSet(KEY_IMPORTED_IDS, updated).apply();
    }
}
