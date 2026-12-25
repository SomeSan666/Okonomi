
package com.example.okonomi.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.okonomi.R;

public class PageEditorActivity extends AppCompatActivity {

    private ImageView imagePreview;

    private ActivityResultLauncher<PickVisualMediaRequest>
            pickMediaLauncher;

    private Uri selectedImageUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_page_editor);

        EditText editTitle = findViewById(R.id.editTitle);
        EditText editContent = findViewById(R.id.editContent);

        Button btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);
        Button btnImage = findViewById(R.id.btnImage);

        imagePreview = findViewById(R.id.imagePreview);

        // BinderActivityからページ種類を受け取る
        final int layoutType =
                getIntent().getIntExtra("page_layout_type", 0);

        // ページ種類に応じて画像関連のUIを設定
        if (layoutType == 0) {
            // 文字だけ
            btnImage.setVisibility(View.GONE);
            imagePreview.setVisibility(View.GONE);
        } else {
            // 文字と写真
            btnImage.setVisibility(View.VISIBLE);
        }

        // 写真選択画面の結果を受け取る
        pickMediaLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.PickVisualMedia(),
                        uri -> {
                            if (uri != null) {
                                selectedImageUri = uri;

                                try {
                                    getContentResolver()
                                            .takePersistableUriPermission(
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

        // 画像追加ボタン
        btnImage.setOnClickListener(v -> {
            pickMediaLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(
                                    ActivityResultContracts
                                            .PickVisualMedia
                                            .ImageOnly.INSTANCE
                            )
                            .build()
            );
        });

        // キャンセルボタン
        btnCancel.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        // 保存ボタン
        btnSave.setOnClickListener(v -> {

            String title = editTitle.getText().toString();
            String content = editContent.getText().toString();

            // 選択した写真をバイトデータとして読み込む
            byte[] imageData = null;

            if (selectedImageUri != null) {
                try (InputStream inputStream =
                             getContentResolver().openInputStream(selectedImageUri);
                     ByteArrayOutputStream outputStream =
                             new ByteArrayOutputStream()) {

                    if (inputStream != null) {
                        byte[] buffer = new byte[4096];
                        int length;

                        while ((length = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, length);
                        }

                        imageData = outputStream.toByteArray();
                    }

                } catch (Exception e) {
                    e.printStackTrace();

                    Toast.makeText(
                            this,
                            "写真の読み込みに失敗しました",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }
            }

            // 保存するページ情報を作成
            Intent resultIntent = new Intent();

            resultIntent.putExtra("page_title", title);
            resultIntent.putExtra("page_content", content);
            resultIntent.putExtra("page_layout_type", layoutType);

            resultIntent.putExtra(
                    "page_image",
                    selectedImageUri != null
                            ? selectedImageUri.toString()
                            : ""
            );

            resultIntent.putExtra("page_image_data", imageData);

            setResult(RESULT_OK, resultIntent);
            finish();
        });
    }
}
