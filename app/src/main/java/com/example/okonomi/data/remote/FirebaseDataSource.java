package com.example.okonomi.data.remote;

/*Firebaseとのデータ送受信、削除、プレゼンス参照処理
- */
import com.example.okonomi.BinderDataProto.Binder;
import com.example.okonomi.model.UserModel;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FirebaseDataSource {

    private static final long MAX_PB_DOWNLOAD_BYTES = 10 * 1024 * 1024; // 上限10MB

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    //private final FirebaseStorage storage = FirebaseStorage.getInstance();
    //private final FirebaseDatabase realtimeDb = FirebaseDatabase.getInstance();
    private final FirebaseDatabase realtimeDb =
            FirebaseDatabase.getInstance(
                    "https://okonomi-9ab58-default-rtdb.asia-southeast1.firebasedatabase.app/"
            );
    private final DatabaseReference realtimeRef = realtimeDb.getReference();
    private final Map<String, RemoteBinderRecord> mockCloudBinders = new ConcurrentHashMap<>();
    private final Map<String, RemoteLockInfo> mockCloudLocks = new ConcurrentHashMap<>();

    public static class RemoteBinderRecord {
        public final String binderId;
        public final byte[] protoBytes;
        public final long updatedAt;

        public RemoteBinderRecord(String binderId, byte[] protoBytes, long updatedAt) {
            this.binderId = binderId;
            this.protoBytes = protoBytes;
            this.updatedAt = updatedAt;
        }
    }

    public static class RemoteLockInfo {
        public final String binderId;
        public final String userId;
        public final long lockedAt;

        public RemoteLockInfo(String binderId, String userId, long lockedAt) {
            this.binderId = binderId;
            this.userId = userId;
            this.lockedAt = lockedAt;
        }
    }

    // --- 既存リスナー ---
    public interface OnCompleteListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface OnBinderFetchedListener {
        void onSuccess(Binder binder, long updatedAt);
        void onNotFound();
        void onFailure(Exception e);
    }

    public interface OnAllBindersFetchedListener {
        void onSuccess(List<RemoteBinderRecord> records);
        void onFailure(Exception e);
    }

    public interface OnLockInfoFetchedListener {
        void onSuccess(RemoteLockInfo lockInfo);
        void onFailure(Exception e);
    }

    // --- 共有機能用に追加したリスナー ---
    public interface OnUsersFetchedListener {
        void onSuccess(List<UserModel> users);
        void onFailure(Exception e);
    }

    public interface OnIncomingShareListener {
        void onNewShare(String shareId, String storagePath);
        void onFailure(Exception e);
    }

    public interface OnBinderDownloadedListener {
        void onSuccess(Binder binder);
        void onFailure(Exception e);
    }

    // --- 既存メソッド（LockManager等との互換性のため維持） ---
    public void uploadBinder(Binder binder, long updatedAt, OnCompleteListener listener) {
        if (binder == null || binder.getId().isEmpty()) {
            listener.onFailure(new IllegalArgumentException("BinderまたはIDが空です"));
            return;
        }

        byte[] bytes = binder.toByteArray();
        mockCloudBinders.put(
                binder.getId(),
                new RemoteBinderRecord(binder.getId(), bytes, updatedAt)
        );
        listener.onSuccess();
    }

    public void fetchBinder(String binderId, OnBinderFetchedListener listener) {
        RemoteBinderRecord record = mockCloudBinders.get(binderId);
        if (record == null) {
            listener.onNotFound();
            return;
        }

        try {
            Binder binder = Binder.parseFrom(record.protoBytes);
            listener.onSuccess(binder, record.updatedAt);
        } catch (Exception e) {
            listener.onFailure(e);
        }
    }

    public void fetchAllBinders(OnAllBindersFetchedListener listener) {
        listener.onSuccess(new ArrayList<>(mockCloudBinders.values()));
    }

    public void deleteBinder(String binderId, OnCompleteListener listener) {
        mockCloudBinders.remove(binderId);
        mockCloudLocks.remove(binderId);
        listener.onSuccess();
    }

    public void fetchLockInfo(String binderId, OnLockInfoFetchedListener listener) {
        listener.onSuccess(mockCloudLocks.get(binderId));
    }

    public void saveLockInfo(String binderId, String userId, long lockedAt, OnCompleteListener listener) {
        mockCloudLocks.put(binderId, new RemoteLockInfo(binderId, userId, lockedAt));
        listener.onSuccess();
    }

    public void deleteLockInfo(String binderId, OnCompleteListener listener) {
        mockCloudLocks.remove(binderId);
        listener.onSuccess();
    }

    // ==========================================
// ユーザー登録
// ==========================================
    public void registerUser(
            String userId,
            String userName,
            OnCompleteListener listener) {

        android.util.Log.d("USER_DEBUG", "Firestore登録開始");

        Map<String, Object> userData = new HashMap<>();
        userData.put("userId", userId);
        userData.put("userName", userName);

        db.collection("users")
                .document(userId)
                .set(userData)
                .addOnSuccessListener(unused -> {

                    android.util.Log.d(
                            "USER_DEBUG",
                            "Firestore保存成功！ UID = " + userId
                    );

                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {

                    android.util.Log.e(
                            "USER_DEBUG",
                            "Firestore保存失敗",
                            e
                    );

                    listener.onFailure(e);
                });
    }


    // ==========================================
    // 共有機能用に追加したメソッド
    // ==========================================

    // 1. テストユーザー検索（ID・名前の部分一致、自分は除外）
    public void searchUsers(String keyword, String myUserId, OnUsersFetchedListener listener) {
        db.collection("users")
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<UserModel> result = new ArrayList<>();
                    String key = keyword == null ? "" : keyword.trim().toLowerCase();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        UserModel user = doc.toObject(UserModel.class);
                        if (user == null || user.getUserId() == null) continue;
                        if (user.getUserId().equals(myUserId)) continue;

                        boolean matchId = user.getUserId().toLowerCase().contains(key);
                        boolean matchName = user.getUserName() != null
                                && user.getUserName().toLowerCase().contains(key);
                        if (key.isEmpty() || matchId || matchName) {
                            result.add(user);
                        }
                    }
                    listener.onSuccess(result);
                })
                .addOnFailureListener(listener::onFailure);
    }

    // 2. バインダー共有（Storageへ.pb保存 → Firestoreへ伝票登録）
    public void shareBinder(
            Binder binder,
            String senderId,
            List<String> recipientIds,
            OnCompleteListener listener
    ) {
        if (binder == null || recipientIds == null || recipientIds.isEmpty()) {
            listener.onFailure(
                    new IllegalArgumentException("バインダーまたは共有先が空です")
            );
            return;
        }

        // 共有データを識別するID
        String shareId = UUID.randomUUID().toString();

        // Realtime Database上の保存先
        String storagePath = "shared/" + shareId;

        // protobufをバイト配列に変換
        byte[] pbBytes = binder.toByteArray();

        // バイト配列をBase64文字列に変換
        String encodedData = android.util.Base64.encodeToString(
                pbBytes,
                android.util.Base64.NO_WRAP
        );

        // Realtime Databaseに保存
        //realtimeRef.child(storagePath)
          //      .setValue(encodedData)
            //    .addOnSuccessListener(unused -> {
        Map<String, Boolean> recipientMap = new HashMap<>();
        for (String recipientId : recipientIds) {
            recipientMap.put(recipientId, true);
        }

        // Realtime Databaseに保存するデータを作成
        Map<String, Object> sharedData = new HashMap<>();
        sharedData.put("senderId", senderId);
        sharedData.put("recipientIds", recipientMap);
        sharedData.put("data", encodedData);

        // Realtime Databaseに保存
        realtimeRef.child(storagePath)
                .setValue(sharedData)
                .addOnSuccessListener(unused -> {

                    // Firestoreに共有通知を登録
                    Map<String, Object> shareDoc = new HashMap<>();
                    shareDoc.put("shareId", shareId);
                    shareDoc.put("senderId", senderId);

                    // Firestore側はListのまま保存する
                    shareDoc.put("recipientIds", recipientIds);

                    shareDoc.put("binderTitle", binder.getTitle());
                    shareDoc.put("storagePath", storagePath);
                    shareDoc.put("createdAt", System.currentTimeMillis());

                    db.collection("shares")
                            .document(shareId)
                            .set(shareDoc)
                            .addOnSuccessListener(result -> listener.onSuccess())
                            .addOnFailureListener(listener::onFailure);
                })
                .addOnFailureListener(listener::onFailure);
    }

    // 3. 自分宛ての共有データをリアルタイム監視
    public ListenerRegistration listenIncomingShares(String myUserId, OnIncomingShareListener listener) {
        return db.collection("shares")
                .whereArrayContains("recipientIds", myUserId)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        listener.onFailure(error);
                        return;
                    }
                    if (snapshots == null) return;

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String shareId = doc.getString("shareId");
                        String storagePath = doc.getString("storagePath");
                        if (shareId != null && storagePath != null) {
                            listener.onNewShare(shareId, storagePath);
                        }
                    }
                });
    }

    // 4. Storageから.pbをダウンロードしてBinderに復元
    public void downloadSharedBinder(String storagePath, OnBinderDownloadedListener listener) {

        // Realtime Databaseから共有データを取得
        realtimeRef.child(storagePath)
                .get()
                .addOnSuccessListener(snapshot -> {

                    //String encodedData = snapshot.getValue(String.class);
                    String encodedData = snapshot.child("data").getValue(String.class);
                    if (encodedData == null) {
                        listener.onFailure(
                                new Exception("共有データが見つかりません")
                        );
                        return;
                    }

                    try {
                        // Base64文字列をバイト配列に戻す
                        byte[] pbBytes = android.util.Base64.decode(
                                encodedData,
                                android.util.Base64.NO_WRAP
                        );

                        // protobufのBinderに復元
                        Binder binder = Binder.parseFrom(pbBytes);

                        listener.onSuccess(binder);

                    } catch (Exception e) {
                        listener.onFailure(e);
                    }
                })
                .addOnFailureListener(listener::onFailure);
    }
}