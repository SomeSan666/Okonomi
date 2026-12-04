package com.example.okonomi.ui;
import com.example.okonomi.data.entity.BinderEntity;
import com.example.okonomi.data.remote.FirebaseAuthManager;
import com.example.okonomi.data.repository.BinderRepository;
import com.example.okonomi.R;
import com.example.okonomi.adapter.BinderAdapter;
import android.os.Bundle;
import com.example.okonomi.util.DeleteDialogHelper;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.Button;
import android.content.Intent;
import android.widget.TextView;
import android.widget.Toast;
import com.example.okonomi.ui.ShareActivity;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.UUID;
public class MainActivity extends AppCompatActivity {
    private BinderAdapter adapter;
    private ActivityResultLauncher<Intent> editorLauncher;
    private BinderRepository repository;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // FirebaseのユーザーID管理
        FirebaseAuthManager authManager = new FirebaseAuthManager();

        // UID表示用TextView
        TextView txtUserId = findViewById(R.id.txtUserId);

        // FirebaseからユーザーIDを取得
        authManager.getOrCreateUserId(new FirebaseAuthManager.OnUserIdReadyListener() {

            @Override
            public void onSuccess(String userId) {
                runOnUiThread(() -> {
                    txtUserId.setText(userId);
                });
            }

            @Override
            public void onFailure(Exception e) {
                runOnUiThread(() -> {
                    txtUserId.setText("ユーザーIDを取得できませんでした");

                    Toast.makeText(
                            MainActivity.this,
                            "Firebase認証エラー: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });



        repository = new BinderRepository(this);
        RecyclerView recyclerView =
                findViewById(R.id.recyclerView);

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
                                                now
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



    }
