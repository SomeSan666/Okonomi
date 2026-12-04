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

                                     */
                                    if (title != null && content != null) {

                                        String pageId = UUID.randomUUID().toString();

                                        int order = pages.size();

                                        PageEntity page = new PageEntity(
                                                pageId,
                                                binderId,
                                                0,
                                                title,
                                                content,
                                                imagePath,
                                                order
                                        );

                                        repository.insertPage(page, () -> {

                                            runOnUiThread(() -> {

                                                pages.add(new PageData(pageId,title, content,imagePath));

                                                currentPageIndex = pages.size() - 1;

                                                showCurrentPage();

                                            });

                                        });

                                    }

                                }

                            }
                        }
                );
        loadPages();

        btnAddPage.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            BinderActivity.this,
                            PageEditorActivity.class
                    );

            pageLauncher.launch(intent);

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
            txtPageContent.setText("ページがありません");
            txtPageNumber.setText("Page 0");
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