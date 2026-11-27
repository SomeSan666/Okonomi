package com.example.okonomi.data.remote;

/*Firebaseとのデータ送受信、削除、プレゼンス参照処理
 * */
import com.example.okonomi.BinderDataProto.Binder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FirebaseDataSource {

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


    public void uploadBinder(Binder binder, long updatedAt, OnCompleteListener listener) {
        if (binder == null || binder.getId().isEmpty()) {
            listener.onFailure(new IllegalArgumentException("BinderまたはIDが空です"));
            return;
        }

        // TODO: Firebase導入後、Storageへのバイト列保存＋FirestoreへのupdatedAt登録に置き換える
        byte[] bytes = binder.toByteArray();
        mockCloudBinders.put(
                binder.getId(),
                new RemoteBinderRecord(binder.getId(), bytes, updatedAt)
        );
        listener.onSuccess();
    }

    public void fetchBinder(String binderId, OnBinderFetchedListener listener) {
        // TODO: Firebase導入後、Firestore / Storageからの取得処理に置き換える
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
        // TODO: Firebase導入後、Firestoreのコレクション全件取得に置き換える
        listener.onSuccess(new ArrayList<>(mockCloudBinders.values()));
    }

    public void deleteBinder(String binderId, OnCompleteListener listener) {
        // TODO: Firebase導入後、FirestoreドキュメントおよびStorageファイルの削除に置き換える
        mockCloudBinders.remove(binderId);
        mockCloudLocks.remove(binderId);
        listener.onSuccess();
    }


    public void fetchLockInfo(String binderId, OnLockInfoFetchedListener listener) {
        // TODO: Firebase導入後、Firestore（またはRealtime Database）からロック情報を取得する
        listener.onSuccess(mockCloudLocks.get(binderId));
    }

    public void saveLockInfo(String binderId, String userId, long lockedAt, OnCompleteListener listener) {
        // TODO: Firebase導入後、トランザクションを使って同時書き込み競合を防ぎつつ登録する
        mockCloudLocks.put(binderId, new RemoteLockInfo(binderId, userId, lockedAt));
        listener.onSuccess();
    }

    public void deleteLockInfo(String binderId, OnCompleteListener listener) {
        // TODO: Firebase導入後、クラウド上のロック情報を削除する
        mockCloudLocks.remove(binderId);
        listener.onSuccess();
    }
}