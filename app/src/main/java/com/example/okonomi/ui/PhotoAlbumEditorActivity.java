package com.example.okonomi.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.okonomi.R;

import java.util.ArrayList;



    public class PhotoAlbumEditorActivity extends AppCompatActivity {

        private ImageView imagePreview;
        private EditText editTag;
        private LinearLayout tagContainer;

        private Uri selectedImageUri;

        // 追加されたタグを保存するリスト
        private final ArrayList<String> tags = new ArrayList<>();

        private ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_photo_album_editor);

            // 画面部品を取得
            imagePreview = findViewById(R.id.imagePreview);
            editTag = findViewById(R.id.editTag);
            tagContainer = findViewById(R.id.tagContainer);

            Button btnImage = findViewById(R.id.btnImage);
            Button btnAddTag = findViewById(R.id.btnAddTag);
            Button btnSave = findViewById(R.id.btnSave);
            Button btnCancel = findViewById(R.id.btnCancel);

            // 写真選択機能
            pickMediaLauncher = registerForActivityResult(
                    new ActivityResultContracts.PickVisualMedia(),
                    uri -> {
                        if (uri != null) {
                            selectedImageUri = uri;

                            try {
                                getContentResolver().takePersistableUriPermission(
                                        uri,
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                );
                            } catch (SecurityException e) {
                                e.printStackTrace();
                            }

                            imagePreview.setImageURI(uri);
                            imagePreview.setVisibility(View.VISIBLE);
                        }
                    }
            );

            // キャンセルボタン
            btnCancel.setOnClickListener(v -> {
                setResult(RESULT_CANCELED);
                finish();
            });

            // 写真選択ボタン
            btnImage.setOnClickListener(v -> {
                pickMediaLauncher.launch(
                        new PickVisualMediaRequest.Builder()
                                .setMediaType(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE
                                )
                                .build()
                );
            });

            // タグ追加ボタン
            btnAddTag.setOnClickListener(v -> addTag());

            // 保存ボタン
            btnSave.setOnClickListener(v -> saveAlbum());
        }

        // タグを追加する
        private void addTag() {

            String tag = editTag.getText().toString().trim();

            if (tag.isEmpty()) {
                Toast.makeText(this, "タグを入力してください", Toast.LENGTH_SHORT).show();
                return;
            }

            if (tags.contains(tag)) {
                Toast.makeText(this, "そのタグは追加済みです", Toast.LENGTH_SHORT).show();
                return;
            }

            tags.add(tag);

            // タグを画面に表示
            TextView tagView = new TextView(this);
            tagView.setText(tag + "  ×");
            tagView.setTextSize(16);
            tagView.setPadding(16, 12, 16, 12);

            // タップするとタグを削除
            tagView.setOnClickListener(v -> {
                tags.remove(tag);
                tagContainer.removeView(tagView);
            });

            tagContainer.addView(tagView);

            editTag.setText("");
        }

        // 写真とタグを保存する
        private void saveAlbum() {

            if (selectedImageUri == null) {
                Toast.makeText(this, "写真を選択してください", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent resultIntent = new Intent();

            resultIntent.putExtra(
                    "page_image",
                    selectedImageUri.toString()
            );

            resultIntent.putStringArrayListExtra(
                    "page_tags",
                    tags
            );

            resultIntent.putExtra("page_layout_type", 2);

            setResult(RESULT_OK, resultIntent);
            finish();
        }
    }




