
package com.example.okonomi.data.remote;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class FirebaseAuthManager {

    private final FirebaseAuth auth;

    public FirebaseAuthManager() {
        auth = FirebaseAuth.getInstance();
    }

    // ユーザーID取得結果を受け取るためのインターフェース
    public interface OnUserIdReadyListener {
        void onSuccess(String userId);
        void onFailure(Exception e);
    }

    // ユーザーIDを取得、なければ新規作成
    public void getOrCreateUserId(
            OnUserIdReadyListener listener) {

        FirebaseUser currentUser = auth.getCurrentUser();

        // すでにログイン済みなら既存のIDを返す
        if (currentUser != null) {
            listener.onSuccess(currentUser.getUid());
            return;
        }

        // 初回なら匿名アカウントを作成
        auth.signInAnonymously()
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        FirebaseUser user = auth.getCurrentUser();

                        if (user != null) {
                            listener.onSuccess(user.getUid());
                        } else {
                            listener.onFailure(
                                    new Exception("ユーザー情報を取得できませんでした")
                            );
                        }

                    } else {
                        listener.onFailure(task.getException());
                    }
                });
    }
}
