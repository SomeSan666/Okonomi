package com.example.okonomi.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.net.Uri;
import android.widget.Toast;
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

            String content =
                    editContent.getText().toString();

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

            resultIntent.putExtra(
                    "page_image",
                    selectedImageUri != null
                            ? selectedImageUri.toString()
                            : ""
            );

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