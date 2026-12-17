package com.example.okonomi.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.okonomi.R;
import com.example.okonomi.adapter.BinderSelectAdapter;
import com.example.okonomi.adapter.UserAdapter;
import com.example.okonomi.data.entity.BinderEntity;
import com.example.okonomi.data.remote.FirebaseAuthManager;
import com.example.okonomi.data.remote.FirebaseDataSource;
import com.example.okonomi.data.repository.BinderRepository;
import com.example.okonomi.model.UserData;
import com.example.okonomi.model.UserModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ShareActivity extends AppCompatActivity {

    private EditText editUserId;
    private Button btnSearchUser;
    private RecyclerView recyclerUsers;

    private EditText editBinderSearch;
    private RecyclerView recyclerBinders;
    private Button btnShare;

    private UserAdapter userAdapter;
    private BinderSelectAdapter binderSelectAdapter;

    private FirebaseAuthManager authManager;
    private BinderRepository repository;

    private final List<BinderEntity> allBinders = new ArrayList<>();
    private String myUserId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_share);

        // 画面部品の取得
        editUserId = findViewById(R.id.editUserId);
        btnSearchUser = findViewById(R.id.btnSearchUser);
        recyclerUsers = findViewById(R.id.recyclerUsers);

        editBinderSearch = findViewById(R.id.editBinderSearch);
        recyclerBinders = findViewById(R.id.recyclerBinders);
        btnShare = findViewById(R.id.btnShare);

        // ユーザー一覧RecyclerViewの準備
        userAdapter = new UserAdapter(new ArrayList<>());
        recyclerUsers.setLayoutManager(new LinearLayoutManager(this));
        recyclerUsers.setAdapter(userAdapter);

        // バインダー一覧RecyclerViewの準備
        binderSelectAdapter = new BinderSelectAdapter(new ArrayList<>());
        recyclerBinders.setLayoutManager(new LinearLayoutManager(this));
        recyclerBinders.setAdapter(binderSelectAdapter);

        // 共有システム（Repository / Auth）の準備
        authManager = new FirebaseAuthManager();
        repository = new BinderRepository(this);

        // 自分のユーザーIDを取得
        authManager.getOrCreateUserId(new FirebaseAuthManager.OnUserIdReadyListener() {
            @Override
            public void onSuccess(String userId) {
                myUserId = userId;
            }

            @Override
            public void onFailure(Exception e) {
                runOnUiThread(() -> Toast.makeText(
                        ShareActivity.this,
                        "ユーザーIDの取得に失敗しました",
                        Toast.LENGTH_SHORT
                ).show());
            }
        });

        // Roomからバインダー一覧を読み込み
        loadBinders();

        // ユーザー検索ボタン
        btnSearchUser.setOnClickListener(v -> searchUsers());

        // バインダー名のリアルタイム絞り込み
        editBinderSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterBinders(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 共有ボタン
        btnShare.setOnClickListener(v -> shareSelectedBinders());
    }

    // Roomから全バインダーを読み込んで一覧に表示
    private void loadBinders() {
        repository.getAllBinders(binders -> runOnUiThread(() -> {
            allBinders.clear();
            if (binders != null) {
                allBinders.addAll(binders);
            }
            binderSelectAdapter.updateBinders(allBinders);
        }));
    }

    // バインダー名で一覧を絞り込み
    private void filterBinders(String keyword) {
        String trimmed = keyword.trim().toLowerCase();
        if (trimmed.isEmpty()) {
            binderSelectAdapter.updateBinders(allBinders);
            return;
        }

        List<BinderEntity> filtered = new ArrayList<>();
        for (BinderEntity binder : allBinders) {
            if (binder.title != null && binder.title.toLowerCase().contains(trimmed)) {
                filtered.add(binder);
            }
        }
        binderSelectAdapter.updateBinders(filtered);
    }

    // ユーザー検索
    private void searchUsers() {
        String keyword = editUserId.getText().toString().trim();

        if (keyword.isEmpty()) {
            Toast.makeText(this, "ユーザーIDを入力してください", Toast.LENGTH_SHORT).show();
            return;
        }

        if (myUserId.isEmpty()) {
            Toast.makeText(this, "ユーザーIDを取得中です", Toast.LENGTH_SHORT).show();
            return;
        }

        repository.searchUsers(
                keyword,
                myUserId,
                new FirebaseDataSource.OnUsersFetchedListener() {
                    @Override
                    public void onSuccess(List<UserModel> users) {
                        runOnUiThread(() -> {
                            List<UserData> result = new ArrayList<>();
                            for (UserModel user : users) {
                                result.add(new UserData(
                                        user.getUserId(),
                                        user.getUserName()
                                ));
                            }

                            userAdapter.addUsers(result);

                            if (result.isEmpty()) {
                                Toast.makeText(
                                        ShareActivity.this,
                                        "ユーザーが見つかりませんでした",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        runOnUiThread(() -> Toast.makeText(
                                ShareActivity.this,
                                "ユーザー検索に失敗しました: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show());
                    }
                }
        );
    }

    // 選択したユーザーへ選択したバインダーを共有送信
    private void shareSelectedBinders() {
        if (myUserId.isEmpty()) {
            Toast.makeText(this, "ユーザーIDを取得中です", Toast.LENGTH_SHORT).show();
            return;
        }

        Set<String> selectedUserIds = userAdapter.getSelectedUserIds();
        Set<String> selectedBinderIds = binderSelectAdapter.getSelectedBinderIds();

        if (selectedUserIds.isEmpty()) {
            Toast.makeText(this, "共有先ユーザーを選択してください", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedBinderIds.isEmpty()) {
            Toast.makeText(this, "共有するバインダーを選択してください", Toast.LENGTH_SHORT).show();
            return;
        }

        // 連打防止のため送信中はボタンを無効化
        btnShare.setEnabled(false);
        btnShare.setText("共有中...");

        repository.shareBinders(
                new ArrayList<>(selectedBinderIds),
                myUserId,
                new ArrayList<>(selectedUserIds),
                new FirebaseDataSource.OnCompleteListener() {
                    @Override
                    public void onSuccess() {
                        runOnUiThread(() -> {
                            Toast.makeText(
                                    ShareActivity.this,
                                    "バインダーを共有しました",
                                    Toast.LENGTH_SHORT
                            ).show();
                            finish(); // 送信完了後、ホーム画面へ戻る
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        runOnUiThread(() -> {
                            btnShare.setEnabled(true);
                            btnShare.setText("共有する");
                            Toast.makeText(
                                    ShareActivity.this,
                                    "共有に失敗しました: " + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }
                }
        );
    }
}