
package com.example.okonomi.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.okonomi.R;

public class EditorActivity extends AppCompatActivity {

    private EditText editTitle;
    private LinearLayout layoutCoverPreview;
    private TextView txtCoverTitle;
    private TextView txtColorCode;

    // 初期カラー
    private int selectedColor = Color.parseColor("#155D7A");

    // おすすめカラー8色
    private final String[] presetColors = {
            "#155D7A",
            "#A77B53",
            "#71866A",
            "#B69A72",
            "#9A789B",
            "#C87972",
            "#657B9A",
            "#555555"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);

        editTitle = findViewById(R.id.editTitle);
        layoutCoverPreview = findViewById(R.id.layoutCoverPreview);
        txtCoverTitle = findViewById(R.id.txtCoverTitle);
        txtColorCode = findViewById(R.id.txtColorCode);

        GridLayout colorPalette =
                findViewById(R.id.colorPalette);

        Button btnCustomColor =
                findViewById(R.id.btnCustomColor);

        Button btnSave =
                findViewById(R.id.btnSave);

        // おすすめカラーを作成
        createColorPalette(colorPalette);

        // 名前を入力したらプレビューにも反映
        editTitle.addTextChangedListener(
                new android.text.TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {}

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {
                        String title = s.toString();

                        txtCoverTitle.setText(
                                title.isEmpty() ? "My Binder" : title
                        );
                    }

                    @Override
                    public void afterTextChanged(
                            android.text.Editable s
                    ) {}
                }
        );

        // 自由にカラーを選択
        btnCustomColor.setOnClickListener(v -> {
            android.widget.LinearLayout colorPickerLayout =
                    new android.widget.LinearLayout(this);

            colorPickerLayout.setOrientation(
                    android.widget.LinearLayout.VERTICAL
            );

            colorPickerLayout.setPadding(40, 20, 40, 10);

            // 色相
            android.widget.TextView hueLabel =
                    new android.widget.TextView(this);

            hueLabel.setText("色合い");

            colorPickerLayout.addView(hueLabel);

            android.widget.SeekBar hueSeekBar =
                    new android.widget.SeekBar(this);

            hueSeekBar.setMax(360);
            hueSeekBar.setProgress(195);

            colorPickerLayout.addView(hueSeekBar);

            // 明るさ
            android.widget.TextView brightnessLabel =
                    new android.widget.TextView(this);

            brightnessLabel.setText("明るさ");

            colorPickerLayout.addView(brightnessLabel);

            android.widget.SeekBar brightnessSeekBar =
                    new android.widget.SeekBar(this);

            brightnessSeekBar.setMax(100);
            brightnessSeekBar.setProgress(75);

            colorPickerLayout.addView(brightnessSeekBar);

            // 鮮やかさ
            android.widget.TextView saturationLabel =
                    new android.widget.TextView(this);

            saturationLabel.setText("鮮やかさ");

            colorPickerLayout.addView(saturationLabel);

            android.widget.SeekBar saturationSeekBar =
                    new android.widget.SeekBar(this);

            saturationSeekBar.setMax(100);
            saturationSeekBar.setProgress(65);

            colorPickerLayout.addView(saturationSeekBar);

            // 選択中のカラーを表示するプレビュー
            android.view.View colorPreview = new android.view.View(this);

            android.widget.LinearLayout.LayoutParams previewParams =
                    new android.widget.LinearLayout.LayoutParams(
                            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                            90
                    );

            previewParams.setMargins(0, 24, 0, 10);

            colorPreview.setLayoutParams(previewParams);
            colorPreview.setBackgroundColor(selectedColor);

            colorPickerLayout.addView(colorPreview);


            float[] hsv = {195, 0.65f, 0.75f};

            Runnable updateColor = () -> {
                hsv[0] = hueSeekBar.getProgress();
                hsv[1] = saturationSeekBar.getProgress() / 100f;
                hsv[2] = brightnessSeekBar.getProgress() / 100f;

                int color = Color.HSVToColor(hsv);

                // 表紙に反映
                updateCoverColor(color);

                // カラープレビューにも反映
                colorPreview.setBackgroundColor(color);
            };

            hueSeekBar.setOnSeekBarChangeListener(
                    createColorListener(updateColor)
            );

            saturationSeekBar.setOnSeekBarChangeListener(
                    createColorListener(updateColor)
            );

            brightnessSeekBar.setOnSeekBarChangeListener(
                    createColorListener(updateColor)
            );

            new android.app.AlertDialog.Builder(this)
                    .setTitle("好きなカラーを選択")
                    .setView(colorPickerLayout)
                    .setPositiveButton("決定", (dialog, which) -> {})
                    .setNegativeButton("キャンセル", (dialog, which) -> {})
                    .show();

        });

        // バインダーを保存
        btnSave.setOnClickListener(v -> {

            String title = editTitle.getText().toString().trim();

            if (title.isEmpty()) {
                editTitle.setError("バインダー名を入力してね");
                return;
            }

            Intent resultIntent = new Intent();

            resultIntent.putExtra("binder_title", title);

            resultIntent.putExtra(
                    "binder_color",
                    selectedColor
            );

            setResult(RESULT_OK, resultIntent);

            finish();
        });

        // 初期カラーを反映
        updateCoverColor(selectedColor);
    }

    // おすすめカラーを並べる
    private void createColorPalette(GridLayout palette) {

        for (String colorCode : presetColors) {

            int color = Color.parseColor(colorCode);

            TextView colorButton = new TextView(this);

            GridLayout.LayoutParams params =
                    new GridLayout.LayoutParams();

            params.width = 0;
            params.height = 65;

            params.columnSpec =
                    GridLayout.spec(GridLayout.UNDEFINED, 1f);

            params.setMargins(6, 6, 6, 6);

            colorButton.setLayoutParams(params);

            GradientDrawable background =
                    new GradientDrawable();

            background.setColor(color);
            background.setCornerRadius(16);

            colorButton.setBackground(background);

            colorButton.setOnClickListener(v -> {
                updateCoverColor(color);
            });

            palette.addView(colorButton);
        }
    }

    // 表紙カラーを更新
    private void updateCoverColor(int color) {

        selectedColor = color;

        layoutCoverPreview.setBackgroundColor(color);

        txtColorCode.setText(
                "選択中のカラー："
                        + String.format("#%06X", (0xFFFFFF & color))
        );
    }

    private android.widget.SeekBar.OnSeekBarChangeListener
    createColorListener(Runnable updateColor) {

        return new android.widget.SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onProgressChanged(
                    android.widget.SeekBar seekBar,
                    int progress,
                    boolean fromUser
            ) {
                updateColor.run();
            }

            @Override
            public void onStartTrackingTouch(
                    android.widget.SeekBar seekBar
            ) {}

            @Override
            public void onStopTrackingTouch(
                    android.widget.SeekBar seekBar
            ) {}
        };
    }


}
