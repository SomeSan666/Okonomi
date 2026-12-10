
package com.example.okonomi.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.okonomi.R;
import com.example.okonomi.adapter.UserAdapter;
import com.example.okonomi.data.remote.FirebaseAuthManager;
import com.example.okonomi.data.remote.FirebaseDataSource;
import com.example.okonomi.model.UserData;
import com.example.okonomi.model.UserModel;

import java.util.ArrayList;
import java.util.List;

public class ShareActivity extends AppCompatActivity {

    private EditText editUserId;
    private Button btnSearchUser;
    private RecyclerView recyclerUsers;

    private UserAdapter userAdapter;

    private FirebaseAuthManager authManager;
    private FirebaseDataSource firebaseDataSource;

    private String myUserId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_share);

        // 画面部品
        editUserId = findViewById(R.id.editUserId);
        btnSearchUser = findViewById(R.id.btnSearchUser);
        recyclerUsers = findViewById(R.id.recyclerUsers);

        // Adapterの準備
        userAdapter = new UserAdapter(new ArrayList<>());

        recyclerUsers.setLayoutManager(
                new LinearLayoutManager(this)
        );
        recyclerUsers.setAdapter(userAdapter);

        // Firebaseの準備
        authManager = new FirebaseAuthManager();
        firebaseDataSource = new FirebaseDataSource();

        // 自分のユーザーIDを取得
        authManager.getOrCreateUserId(new FirebaseAuthManager.OnUserIdReadyListener() {
            @Override
            public void onSuccess(String userId) {
                myUserId = userId;
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(
                        ShareActivity.this,
                        "ユーザーIDの取得に失敗しました",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        // 検索ボタン
        btnSearchUser.setOnClickListener(v -> searchUsers());
    }

    private void searchUsers() {

        String keyword = editUserId.getText().toString().trim();

        if (keyword.isEmpty()) {
            Toast.makeText(this, "ユーザーIDを入力してください",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (myUserId.isEmpty()) {
            Toast.makeText(this, "ユーザーIDを取得中です",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        firebaseDataSource.searchUsers(
                keyword,
                myUserId,
                new FirebaseDataSource.OnUsersFetchedListener() {

                    @Override
                    public void onSuccess(List<UserModel> users) {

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
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(
                                ShareActivity.this,
                                "ユーザー検索に失敗しました: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }
}
