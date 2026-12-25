package com.example.okonomi.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.net.Uri;
import android.widget.Spinner;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import android.widget.ImageView;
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

        setContentView(
                R.layout.activity_page_editor
        );
        /*
        Toast.makeText(
                this,
                "画像追加予定",
                Toast.LENGTH_SHORT
        ).show();

         */

        EditText editTitle =
                findViewById(R.id.editTitle);

        EditText editContent =
                findViewById(R.id.editContent);

        Button btnSave =
                findViewById(R.id.btnSave);

        Button btnImage =
                findViewById(R.id.btnImage);
        imagePreview =
                findViewById(R.id.imagePreview);

        // レイアウト選択
        Spinner spinnerLayout = findViewById(R.id.spinnerLayout);

        String[] layoutNames = {
                "文字だけ",
                "文字と写真",
                "写真（タグ付き）"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                layoutNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerLayout.setAdapter(adapter);


        /*
        btnImage.setOnClickListener(v -> {
            Toast.makeText(
                    this,
                    "画像追加予定",
                    Toast.LENGTH_SHORT
            ).show();
        });


         */
        // 写真選択画面の結果を受け取る
        pickMediaLauncher =
                registerForActivityResult(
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

                                imagePreview.setVisibility(
                                        ImageView.VISIBLE
                                );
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



        btnSave.setOnClickListener(v -> {

            String title =
                    editTitle.getText().toString();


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
            String content =
                    editContent.getText().toString();

            // 選択されたレイアウト番号
            int layoutType = spinnerLayout.getSelectedItemPosition();

            Intent resultIntent =
                    new Intent();

            resultIntent.putExtra(
                    "page_title",
                    title
            );

            resultIntent.putExtra(
                    "page_content",
                    content
            );
            resultIntent.putExtra("page_layout_type", layoutType);

            resultIntent.putExtra(
                    "page_image",
                    selectedImageUri != null
                            ? selectedImageUri.toString()
                            : ""

            );
            resultIntent.putExtra("page_image_data", imageData);

            if (selectedImageUri != null) {
                resultIntent.putExtra(
                        "page_image",
                        selectedImageUri.toString()
                );
            }

            setResult(
                    RESULT_OK,
                    resultIntent
            );

            finish();

        });

    }


}