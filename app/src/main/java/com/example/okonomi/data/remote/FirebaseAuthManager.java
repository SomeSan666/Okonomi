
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

            android.util.Log.d(
                    "AUTH_DEBUG",
                    "認証開始。currentUser = " + currentUser
            );

            if (currentUser != null) {

                android.util.Log.d(
                        "AUTH_DEBUG",
                        "既存UID = " + currentUser.getUid()
                );

                listener.onSuccess(currentUser.getUid());
                return;
            }

            auth.signInAnonymously()
                    .addOnCompleteListener(task -> {

                        if (task.isSuccessful()) {

                            FirebaseUser user = auth.getCurrentUser();

                            if (user != null) {

                                android.util.Log.d(
                                        "AUTH_DEBUG",
                                        "新規UID = " + user.getUid()
                                );

                                listener.onSuccess(user.getUid());

                            } else {
                                listener.onFailure(
                                        new Exception("ユーザー情報を取得できませんでした")
                                );
                            }

                        } else {

                            android.util.Log.e(
                                    "AUTH_DEBUG",
                                    "匿名認証失敗",
                                    task.getException()
                            );

                            listener.onFailure(task.getException());
                        }
                    });
        }



}
