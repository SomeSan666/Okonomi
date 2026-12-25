package com.example.okonomi.data.repository;

import com.example.okonomi.BinderDataProto;
import com.example.okonomi.BinderDataProto.Binder;
import com.example.okonomi.data.AppDatabase;
import com.example.okonomi.data.entity.BinderEntity;
import com.example.okonomi.data.entity.PageEntity;
import com.example.okonomi.data.remote.FirebaseDataSource;
import com.example.okonomi.util.ShareSyncPrefs;
import com.google.firebase.firestore.ListenerRegistration;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import android.content.Context;

import androidx.room.Room;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import android.net.Uri;
import java.io.InputStream;


public class BinderRepository {

    public List<Binder> getDummyBinders(){
        List<Binder> list = new ArrayList<>();

        Binder dummy1 = Binder.newBuilder()
                .setId("binder_01")
                .setTitle("ねこちゃん")
                .build();

        Binder dummy2 = Binder.newBuilder()
                .setId("binder_02")
                .setTitle("カードゲーム")
                .build();

        list.add(dummy1);
        list.add(dummy2);
        return list;
    }
    public Binder getBinderById(String id){
        return Binder.newBuilder()
                .setId(id)
                .setTitle("選択したバインダー：" + id)
                .build();
    }


    // データベースを保持
    private static AppDatabase database;

    // データベース処理用のスレッド
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Context appContext;
    private final FirebaseDataSource firebaseDataSource = new FirebaseDataSource();
    private ListenerRegistration shareListenerRegistration;

    // コンストラクタ
    public BinderRepository(Context context) {
        this.appContext = context.getApplicationContext();

        if (database == null) {
            synchronized (BinderRepository.class) {
                if (database == null) {
                    database = Room.databaseBuilder(
                            this.appContext,
                            AppDatabase.class,
                            "binder_database"
                    )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
    }

    // バインダーを新規登録
    public void insertBinder(BinderEntity binder) {
        executor.execute(() -> {
            database.binderDao().insert(binder);
        });
    }

    // バインダーの情報を更新
    public void updateBinder(BinderEntity binder) {
        executor.execute(() -> {
            database.binderDao().update(binder);
        });
    }

    // バインダーを削除
    public void deleteBinder(BinderEntity binder ,Runnable onComplete) {
        executor.execute(() -> {
            database.binderDao().delete(binder);
            onComplete.run();
        });
    }

    // バインダー一覧を取得
    public void getAllBinders(OnBindersLoadedListener listener) {
        executor.execute(() -> {
            List<BinderEntity> binders =
                    database.binderDao().getAll();

            listener.onLoaded(binders);
        });
    }

    // 読み込み完了時に呼び出す処理
    public interface OnBindersLoadedListener {
        void onLoaded(List<BinderEntity> binders);
    }

    // IDを指定してバインダーを取得
    public void getBinderById(
            String binderId,
            OnBinderLoadedListener listener) {

        executor.execute(() -> {

            // Roomからバインダーを取得
            BinderEntity entity =
                    database.binderDao().getById(binderId);

            // 見つからなかった場合
            if (entity == null) {
                listener.onLoaded(null);
                return;
            }

            // BinderEntityからProtoのBinderに変換
            Binder binder = Binder.newBuilder()
                    .setId(entity.id)
                    .setTitle(entity.title)
                    .build();

            // 取得したデータを呼び出し元に渡す
            listener.onLoaded(binder);
        });
    }

    // バインダー取得完了時に呼び出す処理
    public interface OnBinderLoadedListener {
        void onLoaded(Binder binder);
    }

    public void insertBinder(BinderEntity binder, Runnable onComplete) {
        executor.execute(() -> {
            database.binderDao().insert(binder);
            onComplete.run();
        });
    }

    // ページをRoomに保存する
    public void insertPage(PageEntity page, Runnable onComplete) {

        executor.execute(() -> {
            android.util.Log.d(
                    "PAGE_DEBUG",
                    "保存するbinderId = " + page.binderId
            );

            database.pageDao().insert(page);
            android.util.Log.d("PAGE_DEBUG", "保存完了");
            onComplete.run();

        });
    }

    // ページの内容を更新する
    public void updatePage(PageEntity page, Runnable onComplete) {

        executor.execute(() -> {

            // Roomのページ情報を更新
            database.pageDao().update(page);

            // 更新完了
            onComplete.run();
        });
    }

    // ページIDを指定して削除する
    public void deletePageById(String pageId, Runnable onComplete) {

        executor.execute(() -> {

            // IDから削除対象のページを取得
            PageEntity page = database.pageDao().getById(pageId);

            // ページが存在する場合だけ削除
            if (page != null) {
                database.pageDao().delete(page);
            }

            // 削除完了
            onComplete.run();
        });
    }



    // 指定したバインダーのページを取得する
    public void getPagesByBinderId(
            String binderId,
            OnPagesLoadedListener listener) {

        executor.execute(() -> {

            List<PageEntity> pages =
                    database.pageDao().getPagesByBinderId(binderId);

            listener.onLoaded(pages);

        });
    }

    // ページ取得完了時に呼び出すインターフェース
    public interface OnPagesLoadedListener {
        void onLoaded(List<PageEntity> pages);

    }

    // ==========================================
    // 共有機能：0. ユーザー登録
    // ==========================================
    public void registerUser(
            String userId,
            String userName,
            FirebaseDataSource.OnCompleteListener listener) {

        firebaseDataSource.registerUser(
                userId,
                userName,
                listener
        );
    }


    // ==========================================
    // 共有機能：1. ユーザー検索（ペアの画面から呼ぶ）
    // ==========================================
    public void searchUsers(
            String keyword,
            String myUserId,
            FirebaseDataSource.OnUsersFetchedListener listener
    ) {
        firebaseDataSource.searchUsers(keyword, myUserId, listener);
    }

    // ==========================================
    // 共有機能：2. 複数バインダー × 複数ユーザー送信
    // ==========================================
    public void shareBinders(
            List<String> binderIds,
            String senderId,
            List<String> recipientIds,
            FirebaseDataSource.OnCompleteListener listener
    ) {
        if (binderIds == null || binderIds.isEmpty() || recipientIds == null || recipientIds.isEmpty()) {
            listener.onFailure(new IllegalArgumentException("バインダーまたは共有先が未選択です"));
            return;
        }

        executor.execute(() -> {
            final int total = binderIds.size();
            final AtomicInteger completedCount = new AtomicInteger(0);
            final AtomicBoolean hasFailed = new AtomicBoolean(false);

            for (String binderId : binderIds) {
                // 既存のDAOメソッドで取得
                BinderEntity binderEntity = database.binderDao().getById(binderId);
                List<PageEntity> pageEntities = database.pageDao().getPagesByBinderId(binderId);

                if (binderEntity == null) {
                    if (hasFailed.compareAndSet(false, true)) {
                        listener.onFailure(new IllegalStateException("バインダーが見つかりません: " + binderId));
                    }
                    return;
                }

                // Roomデータ → Proto変換
                Binder protoBinder = convertToProto(binderEntity, pageEntities);

                // Firebase（Storage + Firestore）へ送信
                firebaseDataSource.shareBinder(
                        protoBinder,
                        senderId,
                        recipientIds,
                        new FirebaseDataSource.OnCompleteListener() {
                            @Override
                            public void onSuccess() {
                                if (!hasFailed.get() && completedCount.incrementAndGet() == total) {
                                    listener.onSuccess();
                                }
                            }

                            @Override
                            public void onFailure(Exception e) {
                                if (hasFailed.compareAndSet(false, true)) {
                                    listener.onFailure(e);
                                }
                            }
                        }
                );
            }
        });
    }
    // 共有機能：3. 自分宛てデータの自動受信（監視開始・停止）
     public void startListeningIncomingShares(String myUserId, Runnable onImported) {
        stopListeningIncomingShares();

        shareListenerRegistration = firebaseDataSource.listenIncomingShares(
                myUserId,
                new FirebaseDataSource.OnIncomingShareListener() {
                    @Override
                    public void onNewShare(String shareId, String storagePath) {
                        if (ShareSyncPrefs.isImported(appContext, shareId)) {
                            return;
                        }

                        firebaseDataSource.downloadSharedBinder(
                                storagePath,
                                new FirebaseDataSource.OnBinderDownloadedListener() {
                                    @Override
                                    public void onSuccess(Binder protoBinder) {
                                        executor.execute(() -> {
                                            try {
                                                saveReceivedProtoToRoom(protoBinder);
                                                ShareSyncPrefs.markAsImported(appContext, shareId);
                                                if (onImported != null) {
                                                    onImported.run();
                                                }
                                            } catch (Exception e) {
                                                android.util.Log.e("SHARE_DEBUG", "受信データのRoom保存に失敗", e);
                                            }
                                        });
                                    }

                                    @Override
                                    public void onFailure(Exception e) {
                                        android.util.Log.e("SHARE_DEBUG", "Storageダウンロード失敗", e);
                                    }
                                }
                        );
                    }

                    @Override
                    public void onFailure(Exception e) {
                        android.util.Log.e("SHARE_DEBUG", "Firestore監視エラー", e);
                    }
                }
        );
    }

    public void stopListeningIncomingShares() {
        if (shareListenerRegistration != null) {
            shareListenerRegistration.remove();
            shareListenerRegistration = null;
        }
    }

    // ==========================================
    // 共有機能：4. Entity ⇔ Proto 変換（詳細フィールドは後続で差し込み）
    // ==========================================

    private Binder convertToProto(
            BinderEntity binderEntity,
            List<PageEntity> pageEntities
    ) {
        // バインダーの基本情報を設定
        Binder.Builder builder = Binder.newBuilder()
                .setId(binderEntity.id)
                .setTitle(binderEntity.title)
                .setCreatedAt(binderEntity.createdAt)
                .setUpdatedAt(binderEntity.updatedAt)
                .setColor(binderEntity.color);;



        // ページを1つずつProtobufに変換
        for (PageEntity page : pageEntities) {

            BinderDataProto.Page.Builder pageBuilder =
                    BinderDataProto.Page.newBuilder()
                            .setId(page.id)
                            .setOrderIndex(page.pageOrder)
                            .setLayoutType(String.valueOf(page.layoutType))
                            .setTitle(page.title != null ? page.title : "")
                            .setTextContent(page.content != null ? page.content : "");

            // 画像パスが空でなければProtobufに追加
            //if (page.imagePaths != null && !page.imagePaths.isEmpty()) {
              //  pageBuilder.addImagePaths(page.imagePaths);
            // 写真がある場合、URIから画像データを読み込む
            if (page.imagePaths != null && !page.imagePaths.isEmpty()) {

                try (InputStream inputStream =
                             appContext.getContentResolver().openInputStream(
                                     Uri.parse(page.imagePaths)
                             )) {

                    if (inputStream != null) {
                        byte[] imageData = new byte[8192];
                        java.io.ByteArrayOutputStream outputStream =
                                new java.io.ByteArrayOutputStream();

                        int length;

                        while ((length = inputStream.read(imageData)) != -1) {
                            outputStream.write(imageData, 0, length);
                        }

                        pageBuilder.setImageData(
                                com.google.protobuf.ByteString.copyFrom(
                                        outputStream.toByteArray()
                                )
                        );
                    }

                } catch (Exception e) {
                    android.util.Log.e(
                            "SHARE_DEBUG",
                            "写真の読み込みに失敗しました",
                            e
                    );
                }
            }




            // バインダーにページを追加
            builder.addPages(pageBuilder);
        }

        return builder.build();
    }


    private void saveReceivedProtoToRoom(Binder protoBinder) {
        // コピーとして保存するため、新しいIDを発行
        String newBinderId = UUID.randomUUID().toString();

        // バインダー情報をRoom用に変換
        BinderEntity newBinder = new BinderEntity(
                newBinderId,
                protoBinder.getTitle(),
                protoBinder.getCreatedAt(),
                protoBinder.getUpdatedAt(),
                protoBinder.getColor()
        );

        // バインダーを保存
        database.binderDao().insert(newBinder);

        // 受信した写真を保存するフォルダ
        File imageDir = new File(
                appContext.getFilesDir(),
                "shared_images"
        );

        if (!imageDir.exists()) {
            imageDir.mkdirs();
        }

        // ページを1つずつRoomに保存
        for (BinderDataProto.Page protoPage : protoBinder.getPagesList()) {
            String imagePath = "";
            // 写真データがある場合
            if (!protoPage.getImageData().isEmpty()) {

                File imageFile = new File(
                        imageDir,
                        UUID.randomUUID().toString() + ".img"
                );

                try (FileOutputStream outputStream =
                             new FileOutputStream(imageFile)) {

                    outputStream.write(
                            protoPage.getImageData().toByteArray()
                    );

                    imagePath = Uri.fromFile(imageFile).toString();

                } catch (IOException e) {

                    android.util.Log.e(
                            "SHARE_DEBUG",
                            "受信した写真の保存に失敗しました",
                            e
                    );
                }
            }



            PageEntity newPage = new PageEntity(
                    UUID.randomUUID().toString(),
                    newBinderId,
                    Integer.parseInt(protoPage.getLayoutType()),
                    protoPage.getTitle(),
                    protoPage.getTextContent(),
                    imagePath,
                    protoPage.getOrderIndex()
            );

            database.pageDao().insert(newPage);
        }
    }

}
