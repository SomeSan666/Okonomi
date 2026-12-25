package com.example.okonomi.ui;
import com.example.okonomi.data.entity.BinderEntity;
import com.example.okonomi.data.remote.FirebaseAuthManager;
import com.example.okonomi.data.repository.BinderRepository;
import com.example.okonomi.R;
import com.example.okonomi.adapter.BinderAdapter;

import android.net.Uri;
import android.os.Bundle;
import com.example.okonomi.util.DeleteDialogHelper;

import androidx.activity.result.PickVisualMediaRequest;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.View;
import android.widget.Button;
import android.content.Intent;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.ArrayList;
import java.util.UUID;
public class MainActivity extends AppCompatActivity {
    private BinderAdapter adapter;
    private ActivityResultLauncher<Intent> editorLauncher;
    private BinderRepository repository;
    private String currentUserId;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        //先にrepositoryを初期化する（認証成功コールバック内で使うため）
        repository = new BinderRepository(this);
        // FirebaseのユーザーID管理
        FirebaseAuthManager authManager = new FirebaseAuthManager();
        // UID表示用TextView
        TextView txtUserId = findViewById(R.id.txtUserId);
        // FirebaseからユーザーIDを取得
        authManager.getOrCreateUserId(new FirebaseAuthManager.OnUserIdReadyListener() {

            @Override
            public void onSuccess(String userId) {

                // ① UIDを保存
                currentUserId = userId;

                // ② UIDを画面に表示
                txtUserId.setText(userId);

                android.util.Log.d(
                        "AUTH_DEBUG",
                        "UID表示成功: " + txtUserId.getText()
                );

                // ③ Firestoreにユーザー登録（1回だけ）
                repository.registerUser(
                        userId,
                        userId,
                        new com.example.okonomi.data.remote.FirebaseDataSource.OnCompleteListener() {

                            @Override
                            public void onSuccess() {

                                android.util.Log.d(
                                        "USER_DEBUG",
                                        "Firestore登録成功！"
                                );

                                // ④ 共有の受信監視を開始
                                startShareListening();
                            }

                            @Override
                            public void onFailure(Exception e) {

                                android.util.Log.e(
                                        "USER_DEBUG",
                                        "Firestore登録失敗",
                                        e
                                );

                                Toast.makeText(
                                        MainActivity.this,
                                        "ユーザー登録失敗: " + e.getMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        });
            }

            @Override
            public void onFailure(Exception e) {

                txtUserId.setText("ユーザーID取得失敗");

                android.util.Log.e(
                        "AUTH_DEBUG",
                        "Firebase認証失敗",
                        e
                );

                Toast.makeText(
                        MainActivity.this,
                        "認証エラー: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });



        RecyclerView recyclerView = findViewById(R.id.recyclerView);

        recyclerView.setLayoutManager(
                new GridLayoutManager(this, 2)
        );


        adapter = new BinderAdapter();
        recyclerView.setAdapter(adapter);
        //loadBinders();

        // バインダー長押し時の処理
        adapter.setOnBinderLongClickListener(binder -> {

                    DeleteDialogHelper.show(
                            MainActivity.this,
                            "バインダー削除",
                            "「" + binder.title + "」を削除しますか？",
                            () -> {
                                repository.deleteBinder(binder, () -> {
                                    runOnUiThread(() -> {
                                        adapter.removeBinder(binder);
                                    });
                                });
                            }
                    );
        });
        loadBinders();

        editorLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {

                            if(result.getResultCode() == RESULT_OK){

                                Intent data = result.getData();

                                if(data != null){

                                    String title =
                                            data.getStringExtra(
                                                    "binder_title");
                                    int color = data.getIntExtra(
                                            "binder_color",
                                            android.graphics.Color.parseColor("#155D7A")
                                    );
                                    /*
                                    Toast.makeText(
                                            this,
                                            "受信:"+title,
                                            Toast.LENGTH_SHORT
                                    ).show();
                                    adapter.addTitle(title);

                                     */

                                    if (title != null && !title.trim().isEmpty()) {

                                        // バインダー固有のIDを作る
                                        String id = UUID.randomUUID().toString();

                                        // 作成日時
                                        long now = System.currentTimeMillis();

                                        // 保存するデータを作る
                                        BinderEntity binder = new BinderEntity(
                                                id,
                                                title,
                                                now,
                                                now,
                                                color
                                        );

                                        // Roomに保存
                                        repository.insertBinder(binder, () -> {

                                            // 保存完了後、一覧に追加
                                            runOnUiThread(() -> {
                                                adapter.addBinder(binder);
                                            });

                                        });
                                    }


                                }
                            }
                        }
                );

        Button btnAdd = findViewById(R.id.btnAdd);

        btnAdd.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            MainActivity.this,
                            EditorActivity.class
                    );

            editorLauncher.launch(intent);

        });

        // 共有ボタン
        Button btnShare = findViewById(R.id.btnShare);

        btnShare.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    ShareActivity.class
            );
            startActivity(intent);
        });


    }

    // Roomからバインダー一覧を読み込む
    private void loadBinders() {

        repository.getAllBinders(binders -> {

            runOnUiThread(() -> {

                adapter.clearBinders();

                for (BinderEntity binder : binders) {
                    adapter.addBinder(binder);
                }

            });

        });
    }
    // 自分宛ての共有バインダーをリアルタイム監視
    private void startShareListening() {
        if (currentUserId == null || currentUserId.isEmpty()) {
            return;
        }
        repository.startListeningIncomingShares(currentUserId, () -> {
            runOnUiThread(() -> {
                Toast.makeText(
                        MainActivity.this,
                        "新しいバインダーを受信しました",
                        Toast.LENGTH_SHORT
                ).show();
                loadBinders(); // 既存の再読み込みメソッドで一覧を更新
            });
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // 他画面からホームに戻ってきたときに監視を再開
        startShareListening();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // バックグラウンド時や画面遷移時に監視を停止
        repository.stopListeningIncomingShares();
    }


}
