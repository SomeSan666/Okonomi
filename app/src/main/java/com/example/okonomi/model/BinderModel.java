package com.example.okonomi.model;

/**
 *バインダーの外枠設定。表紙情報及び構成page一覧を安全に保持する
 * ドメインモデルクラス
 * */
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class BinderModel {

    private final String id;
    private final String title;
    private final String coverColor;      // 例: "#FFFFFF"
    private final String coverImagePath;  // 表紙画像のURIまたはファイルパス
    private final List<PageModel> pages;  // 外部から直接変更できないリスト
    private final long createdAt;
    private final long updatedAt;

    private BinderModel(Builder builder) {
        this.id = builder.id;
        this.title = builder.title;
        this.coverColor = builder.coverColor;
        this.coverImagePath = builder.coverImagePath;
        this.pages = Collections.unmodifiableList(new ArrayList<>(builder.pages));
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }


    // 新規作成と初期化（空のページ配列で生成）

    //新規バインダーを作成する（ID自動生成・ページリストは空配列）
    public static BinderModel createNew(String title, String coverColor, String coverImagePath) {
        long now = System.currentTimeMillis();
        return new Builder(UUID.randomUUID().toString())
                .setTitle(title)
                .setCoverColor(coverColor)
                .setCoverImagePath(coverImagePath)
                .setPages(Collections.emptyList())
                .setCreatedAt(now)
                .setUpdatedAt(now)
                .build();
    }

    //表紙デザイン情報の更新（Page配列に影響を与えずに再生成）
    //表紙情報のみを更新した新しいBinderModelを再生成する
    public BinderModel updateCover(String newTitle, String newCoverColor, String newCoverImagePath) {
        return toBuilder()
                .setTitle(newTitle)
                .setCoverColor(newCoverColor)
                .setCoverImagePath(newCoverImagePath)
                .setUpdatedAt(System.currentTimeMillis())
                .build();
    }
    //Pageオブジェクトの追加・削除・並べ替え（レイアウトに非干渉）
    //末尾にPageModelを追加した新しいBinderModelを返す
    public BinderModel addPage(PageModel page) {
        if (page == null) {
            throw new IllegalArgumentException("追加するPageModelがnullです");
        }
        List<PageModel> newPages = new ArrayList<>(this.pages);
        newPages.add(page);
        return toBuilder()
                .setPages(newPages)
                .setUpdatedAt(System.currentTimeMillis())
                .build();
    }


     //指定位置のPageModelを差し替えた新しいBinderModelを返す（ページ編集完了時用）
    public BinderModel replacePageAt(int index, PageModel updatedPage) {
        if (updatedPage == null) {
            throw new IllegalArgumentException("更新するPageModelがnullです");
        }
        validateIndex(index);

        List<PageModel> newPages = new ArrayList<>(this.pages);
        newPages.set(index, updatedPage);
        return toBuilder()
                .setPages(newPages)
                .setUpdatedAt(System.currentTimeMillis())
                .build();
    }

    //指定位置のPageModelを削除した新しいBinderModelを返す
    public BinderModel removePageAt(int index) {
        validateIndex(index);

        List<PageModel> newPages = new ArrayList<>(this.pages);
        newPages.remove(index);
        return toBuilder()
                .setPages(newPages)
                .setUpdatedAt(System.currentTimeMillis())
                .build();
    }
    //ページ配列の並べ替えを行った新しいBinderModelを返す
    public BinderModel movePage(int fromIndex, int toIndex) {
        validateIndex(fromIndex);
        validateIndex(toIndex);

        if (fromIndex == toIndex) {
            return this;
        }

        List<PageModel> newPages = new ArrayList<>(this.pages);
        PageModel target = newPages.remove(fromIndex);
        newPages.add(toIndex, target);
        return toBuilder()
                .setPages(newPages)
                .setUpdatedAt(System.currentTimeMillis())
                .build();
    }

    private void validateIndex(int index) {
        if (index < 0 || index >= pages.size()) {
            throw new IndexOutOfBoundsException("無効なページ位置です: " + index);
        }
    }


    // Getter
    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCoverColor() {
        return coverColor;
    }

    public String getCoverImagePath() {
        return coverImagePath;
    }


    //変更不可のページリストを返す
    public List<PageModel> getPages() {
        return pages;
    }

    public int getPageCount() {
        return pages.size();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }


    //現在の値を引き継いだBuilderを生成する

    public Builder toBuilder() {
        return new Builder(this.id)
                .setTitle(this.title)
                .setCoverColor(this.coverColor)
                .setCoverImagePath(this.coverImagePath)
                .setPages(this.pages)
                .setCreatedAt(this.createdAt)
                .setUpdatedAt(this.updatedAt);
    }

    // Builderクラス
    public static class Builder {
        private final String id;
        private String title = "";
        private String coverColor = "#FFFFFF";
        private String coverImagePath = "";
        private List<PageModel> pages = new ArrayList<>();
        private long createdAt;
        private long updatedAt;

        public Builder(String id) {
            if (id == null || id.trim().isEmpty()) {
                throw new IllegalArgumentException("バインダーIDは必須です");
            }
            this.id = id;
            long now = System.currentTimeMillis();
            this.createdAt = now;
            this.updatedAt = now;
        }

        public Builder setTitle(String title) {
            this.title = (title != null) ? title.trim() : "";
            return this;
        }

        public Builder setCoverColor(String coverColor) {
            this.coverColor = (coverColor != null && !coverColor.trim().isEmpty())
                    ? coverColor : "#FFFFFF";
            return this;
        }

        public Builder setCoverImagePath(String coverImagePath) {
            this.coverImagePath = (coverImagePath != null) ? coverImagePath : "";
            return this;
        }

        public Builder setPages(List<PageModel> pages) {
            this.pages = (pages != null) ? new ArrayList<>(pages) : new ArrayList<>();
            return this;
        }

        public Builder setCreatedAt(long createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder setUpdatedAt(long updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public BinderModel build() {
            return new BinderModel(this);
        }
    }
}