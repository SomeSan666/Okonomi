package com.example.okonomi.manager;

import com.example.okonomi.data.remote.FirebaseDataSource;
import com.example.okonomi.data.remote.FirebaseDataSource.RemoteLockInfo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*編集ロックの取得・解除、他者編集中の検知、デッドロック防止
 * */
public class LockManager {
        //タイムアウトによるロックの有効期限（デフォルト：５分、異常終了時のデッドロック防止用）
        public static final long DEFAULT_LOCK_TIMEOUT_MS = 5 * 60 * 1000L;
        private final FirebaseDataSource firebaseDataSource;
        private final long lockTimeoutMs;

        // ローカル側で把握しているロック管理リスト（binderId -> ロック情報）
        private final Map<String, FirebaseDataSource.RemoteLockInfo> activeLocks = new ConcurrentHashMap<>();

        // 端末の接続ステータス（端末のオンライン・オフライン状態を参照。
        // SyncManagerやFirebaseプレゼンス機能から更新する）
        private volatile boolean isConnected = true;

        public LockManager(FirebaseDataSource firebaseDataSource) {
            this(firebaseDataSource, DEFAULT_LOCK_TIMEOUT_MS);
        }

        public LockManager(FirebaseDataSource firebaseDataSource, long lockTimeoutMs) {
            this.firebaseDataSource = firebaseDataSource;
            this.lockTimeoutMs = lockTimeoutMs;
        }
        //コールバック用インタフェース
    public interface OnLockAcquireListener{
            void onAcquired();//編集権限の付与（編集モードへ）
            void onRejected(String lockedByUserId);//他者が編集中（閲覧専用モードへ）
            void onFailure(Exception e);//通信エラー・オフライン等
    }
    public interface OnLockReleaseListener {
        void onReleased();
        void onFailure(Exception e);
    }

    // 1. ロック状態の照会と取得要求（編集権限の付与・拒否）
    //対象バインダーの編集ロック取得を要求する
    public void acquireLock(String binderId, String currentUserId, OnLockAcquireListener listener) {
        if (binderId == null || binderId.isEmpty() || currentUserId == null || currentUserId.isEmpty()) {
            listener.onFailure(new IllegalArgumentException("binderIdまたはuserIdが空です"));
            return;
        }

        if (!isConnected) {
            listener.onFailure(new IllegalStateException("オフラインのため編集ロックを取得できません"));
            return;
        }

        // クラウド上の現在のロック状態を照会
        firebaseDataSource.fetchLockInfo(binderId, new FirebaseDataSource.OnLockInfoFetchedListener() {
            @Override
            public void onSuccess(RemoteLockInfo currentLock) {
                // 未ロック、自分自身のロック、またはタイムアウト済みならロック取得を許可
                boolean canAcquire = (currentLock == null)
                        || currentUserId.equals(currentLock.userId)
                        || isLockExpired(currentLock);

                if (!canAcquire) {
                    activeLocks.put(binderId, currentLock);
                    listener.onRejected(currentLock.userId);
                    return;
                }

                long now = System.currentTimeMillis();
                firebaseDataSource.saveLockInfo(binderId, currentUserId, now, new FirebaseDataSource.OnCompleteListener() {
                    @Override
                    public void onSuccess() {
                        activeLocks.put(binderId, new RemoteLockInfo(binderId, currentUserId, now));
                        listener.onAcquired();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        listener.onFailure(e);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    // 2. 明示的なロック解除
    //自身が保持している編集ロックを解除する
    public void releaseLock(String binderId, String currentUserId, OnLockReleaseListener listener) {
        if (binderId == null || binderId.isEmpty() || currentUserId == null || currentUserId.isEmpty()) {
            if (listener != null) {
                listener.onFailure(new IllegalArgumentException("binderIdまたはuserIdが空です"));
            }
            return;
        }

        // 他者のロックを誤って消さないよう、現在の保持者を確認してから解除する
        firebaseDataSource.fetchLockInfo(binderId, new FirebaseDataSource.OnLockInfoFetchedListener() {
            @Override
            public void onSuccess(RemoteLockInfo currentLock) {
                if (currentLock == null || !currentUserId.equals(currentLock.userId)) {
                    activeLocks.remove(binderId);
                    if (listener != null) {
                        listener.onReleased();
                    }
                    return;
                }

                firebaseDataSource.deleteLockInfo(binderId, new FirebaseDataSource.OnCompleteListener() {
                    @Override
                    public void onSuccess() {
                        activeLocks.remove(binderId);
                        if (listener != null) {
                            listener.onReleased();
                        }
                    }

                    @Override
                    public void onFailure(Exception e) {
                        if (listener != null) {
                            listener.onFailure(e);
                        }
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                if (listener != null) {
                    listener.onFailure(e);
                }
            }
        });
    }

    // 3. デッドロック防止（有効期限判定・ロック延長・接続状態管理）
    //長時間の編集時にロックのタイムスタンプを更新して有効期限を延長する
    public void refreshLock(String binderId, String currentUserId) {
        if (!isConnected) {
            return;
        }

        RemoteLockInfo localLock = activeLocks.get(binderId);
        if (localLock == null || !currentUserId.equals(localLock.userId)) {
            return;
        }

        long now = System.currentTimeMillis();
        firebaseDataSource.saveLockInfo(binderId, currentUserId, now, new FirebaseDataSource.OnCompleteListener() {
            @Override
            public void onSuccess() {
                activeLocks.put(binderId, new RemoteLockInfo(binderId, currentUserId, now));
            }

            @Override
            public void onFailure(Exception e) {
                // 更新失敗時は次回更新またはタイムアウト判定に委ねる
            }
        });
    }


     //ロックが有効期限切れ（タイムアウト）かどうかを判定する
    public boolean isLockExpired(RemoteLockInfo lockInfo) {
        if (lockInfo == null) {
            return true;
        }
        long elapsed = System.currentTimeMillis() - lockInfo.lockedAt;
        return elapsed > lockTimeoutMs;
    }

    //接続ステータスを更新する（SyncManagerやFirebaseのプレゼンス監視から呼び出す）
    public void updateConnectionStatus(boolean connected) {
        this.isConnected = connected;
        if (!connected) {
            // 切断時はローカルのロック保持状態をクリア
            // TODO: Firebase本実装時は Realtime Database の onDisconnect() でクラウド側も自動削除する
            activeLocks.clear();
        }
    }


     //現在の接続ステータスを取得する
    public boolean isConnected() {
        return isConnected;
    }


    // 指定したバインダーのロックを自分が保持しているか確認する
    public boolean hasLocalLock(String binderId, String currentUserId) {
        RemoteLockInfo info = activeLocks.get(binderId);
        return info != null && currentUserId.equals(info.userId) && !isLockExpired(info);
    }
}
