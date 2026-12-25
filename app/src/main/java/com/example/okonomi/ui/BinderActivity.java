package com.example.okonomi.ui;

import android.content.Intent;
import android.os.Bundle;
import com.example.okonomi.data.repository.BinderRepository;
import androidx.activity.EdgeToEdge;
import com.example.okonomi.data.entity.PageEntity;
import com.example.okonomi.ui.PageEditorActivity;
import com.example.okonomi.R;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import java.util.UUID;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.PopupMenu;
import com.example.okonomi.util.DeleteDialogHelper;
import java.util.ArrayList;
import android.net.Uri;
import android.widget.ImageView;
import android.view.View;
import android.app.AlertDialog;
import java.util.List;

public class BinderActivity extends AppCompatActivity {
    private ActivityResultLauncher<Intent> pageLauncher;
    // ページを複数保存しておくリスト
    private final ArrayList<PageData> pages = new ArrayList<>();
    // 現在表示しているページの番号
    private int currentPageIndex = 0;

    private TextView txtPageContent;

    private TextView txtPageNumber;

    private TextView txtPageTitle;

    private BinderRepository repository;
    private String binderId;

    // 編集中のページID
    private String editingPageId = null;

    private ImageView imgPage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_binder);
        repository = new BinderRepository(this);

        binderId = getIntent().getStringExtra("binder_id");

        Button btnAddPage =
                findViewById(R.id.btnAddPage);
        txtPageContent =
                findViewById(R.id.txtPageContent);

        txtPageTitle = findViewById(R.id.txtPageTitle);

        txtPageNumber = findViewById(R.id.txtPageNumber);

        imgPage = findViewById(R.id.imgPage);

        Button btnPageMenu = findViewById(R.id.btnPageMenu);

        btnPageMenu.setOnClickListener(v -> {

            PopupMenu popup = new PopupMenu(BinderActivity.this, btnPageMenu);

            popup.getMenu().add("編集");
            popup.getMenu().add("ページ削除");

            popup.setOnMenuItemClickListener(item -> {

                if (item.getTitle().equals("編集")) {

                    // 編集処理は次に実装するよ

                    // 現在表示しているページを取得
                    PageData page = pages.get(currentPageIndex);

                    // 編集対象のページIDを保存
                    editingPageId = page.id;

                    // ページの種類を取得するため、Roomからページ情報を取得
                    repository.getPagesByBinderId(binderId, loadedPages -> {

                        for (PageEntity entity : loadedPages) {

                            if (entity.id.equals(editingPageId)) {

                                runOnUiThread(() -> {

                                    Intent intent;

                                    if (entity.layoutType == 2) {
                                        // 写真アルバムの場合
                                        intent = new Intent(
                                                BinderActivity.this,
                                                PhotoAlbumEditorActivity.class
                                        );
                                    } else {
                                        // 文字ページ・文字＋写真ページの場合
                                        intent = new Intent(
                                                BinderActivity.this,
                                                PageEditorActivity.class
                                        );

                                        intent.putExtra("page_layout_type", entity.layoutType);
                                    }

                                    // 現在のページ情報を編集画面へ渡す
                                    intent.putExtra("edit_mode", true);
                                    intent.putExtra("page_id", entity.id);
                                    intent.putExtra("page_title", entity.title);
                                    intent.putExtra("page_content", entity.content);
                                    intent.putExtra("page_image", entity.imagePaths);

                                    pageLauncher.launch(intent);
                                });

                                break;
                            }
                        }
                    });


                } else if (item.getTitle().equals("ページ削除")) {

                    // 削除処理は次に実装するよ
                    // 現在表示しているページを取得
                    PageData page = pages.get(currentPageIndex);

                    // 削除確認ダイアログ
                    DeleteDialogHelper.show(
                            BinderActivity.this,
                            "ページ削除",
                            "このページを削除しますか？",

                            () -> {

                                // Roomからページを削除
                                repository.deletePageById(page.id, () -> {

                                    runOnUiThread(() -> {

                                        // 画面のリストからも削除
                                        pages.remove(currentPageIndex);

                                        // 現在のページ番号を調整
                                        if (currentPageIndex >= pages.size()) {
                                            currentPageIndex = pages.size() - 1;
                                        }

                                        // 削除後のページを表示
                                        showCurrentPage();

                                    });

                                });

                            }
                    );

                }

                return true;
            });

            popup.show();
        });





        pageLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {

                            if(result.getResultCode() == RESULT_OK){

                                Intent data = result.getData();

                                if(data != null){

                                    String title =
                                            data.getStringExtra(
                                                    "page_title"
                                            );

                                    String content =
                                            data.getStringExtra(
                                                    "page_content"
                                            );

                                    String receivedImagePath = data.getStringExtra("page_image");

                                    final String imagePath =
                                            receivedImagePath != null ? receivedImagePath : "";


                                    // 新しいページをリストに追加
                                    /*pages.add(new PageData(title, content));

                                    // 追加したページを表示する
                                    currentPageIndex = pages.size() - 1;
                                    showCurrentPage();


                                    if (title != null && content != null) {

                                     */
                                    // ページの種類を取得
                                    int layoutType = data.getIntExtra("page_layout_type", 0);

// 写真アルバムのタグを取得
                                    ArrayList<String> receivedTags =
                                            data.getStringArrayListExtra("page_tags");

// タイトルと本文を整理
                                    String savedTitle = title != null ? title : "";
                                    String savedContent = content != null ? content : "";

// 写真アルバムの場合
                                    if (layoutType == 2) {

                                        savedTitle = "写真アルバム";

                                        if (receivedTags != null && !receivedTags.isEmpty()) {
                                            savedContent = "タグ：" +
                                                    android.text.TextUtils.join("、", receivedTags);
                                        }
                                    }

// IDとページ番号を作成
                                    final String pageTitleToSave = savedTitle;
                                    final String pageContentToSave = savedContent;
                                    String pageId = UUID.randomUUID().toString();
                                    int order = pages.size();

// 保存するデータを作成
                                    PageEntity page = new PageEntity(
                                            pageId,
                                            binderId,
                                            layoutType,
                                            pageTitleToSave,
                                            pageContentToSave,
                                            imagePath,
                                            order
                                    );

// Roomに保存
                                    repository.insertPage(page, () -> {

                                        runOnUiThread(() -> {

                                            pages.add(new PageData(
                                                    pageId,
                                                    pageTitleToSave,
                                                    pageContentToSave,
                                                    imagePath
                                            ));

                                            currentPageIndex = pages.size() - 1;

                                            showCurrentPage();

                                        });

                                    });



                                    }

                                }

                            }

                );
        loadPages();

        btnAddPage.setOnClickListener(v -> {

            String[] layouts = {
                    "文字ページ",
                    "文字＋写真ページ",
                    "写真アルバム"
            };

            new AlertDialog.Builder(BinderActivity.this)
                    .setTitle("ページの種類を選択")
                    .setItems(layouts, (dialog, which) -> {

                        Intent intent;

                        if (which == 2) {
                            // 写真アルバム専用画面
                            intent = new Intent(
                                    BinderActivity.this,
                                    PhotoAlbumEditorActivity.class
                            );
                        } else {
                            // 通常のページ編集画面
                            intent = new Intent(
                                    BinderActivity.this,
                                    PageEditorActivity.class
                            );

                            intent.putExtra("page_layout_type", which);
                        }

                        pageLauncher.launch(intent);
                    })
                    .show();

        });

        // スワイプ操作を検知する
        GestureDetector gestureDetector =
                new GestureDetector(this,
                        new GestureDetector.SimpleOnGestureListener() {

                            @Override
                            public boolean onDown(MotionEvent e) {
                                return true;
                            }

                            @Override
                            public boolean onFling(
                                    MotionEvent e1,
                                    MotionEvent e2,
                                    float velocityX,
                                    float velocityY
                            ) {

                                float distanceX = e2.getX() - e1.getX();
                                float distanceY = e2.getY() - e1.getY();

                                // 横方向のスワイプだけを判定
                                if (Math.abs(distanceX) > Math.abs(distanceY)
                                        && Math.abs(distanceX) > 100
                                        && Math.abs(velocityX) > 100) {

                                    if (distanceX < 0) {
                                        // 左スワイプ：次のページ
                                        showNextPage();
                                    } else {
                                        // 右スワイプ：前のページ
                                        showPreviousPage();
                                    }

                                    return true;
                                }

                                return false;
                            }
                        });

        txtPageContent.setOnTouchListener((v, event) ->
                gestureDetector.onTouchEvent(event)
        );


    }

    // 現在のページを表示する
    private void showCurrentPage() {

        if (pages.isEmpty()) {
            txtPageTitle.setText("");
            txtPageContent.setText("ページがありません");
            txtPageNumber.setText("Page 0");

            // 表示中の画像をクリア
            imgPage.setImageDrawable(null);
            imgPage.setVisibility(View.GONE);

            return;
        }

        PageData page = pages.get(currentPageIndex);

        // タイトルを表示
        txtPageTitle.setText(page.title);

        // 本文を表示
        txtPageContent.setText(page.content);
        // ページ番号を更新
        txtPageNumber.setText(
                "Page" + (currentPageIndex + 1)
        );


        // 画像がある場合
        if (page.imagePath != null &&
                !page.imagePath.isEmpty()) {

            imgPage.setImageURI(
                    Uri.parse(page.imagePath)
            );

            imgPage.setVisibility(View.VISIBLE);

        } else {
            imgPage.setVisibility(View.GONE);
        }
    }

    // 次のページへ
    private void showNextPage() {

        if (currentPageIndex < pages.size() - 1) {
            currentPageIndex++;
            showCurrentPage();
        }
    }

    // 前のページへ
    private void showPreviousPage() {

        if (currentPageIndex > 0) {
            currentPageIndex--;
            showCurrentPage();
        }
    }

    // ページのデータをまとめるクラス
    private static class PageData {
        String id;

        String title;
        String content;
        String imagePath;


        PageData(
                String id,
                String title,
                String content,
                String imagePath
        ) {
            this.id = id;
            this.title = title;
            this.content = content;
            this.imagePath = imagePath;
        }

    }
    private void loadPages() {

        repository.getPagesByBinderId(binderId, loadedPages -> {

            android.util.Log.d(
                    "PAGE_DEBUG",
                    "取得したページ数 = " + loadedPages.size()
            );


            runOnUiThread(() -> {

                pages.clear();

                for (PageEntity page : loadedPages) {

                    pages.add(new PageData(
                            page.id,
                            page.title,
                            page.content,
                            page.imagePaths
                    ));

                }

                currentPageIndex = 0;
                showCurrentPage();

            });

        });

    }

}