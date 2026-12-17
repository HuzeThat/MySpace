package com.example.myspace.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.database.FileDao;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.service.AuthManager;
import com.example.myspace.service.CloudStorageManager;
import com.example.myspace.service.FirestoreSyncService;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DynamicSpaceRepository {

    public interface SyncStatusCallback {
        void onSyncStarted();
        void onSyncProgress(int percentage);
        void onSyncComplete(FileEntity entity);
        void onError(Exception e);
    }

    private final FileDao fileDao;
    private final CloudStorageManager storageManager;
    private final FirestoreSyncService firestoreService;
    private final AuthManager authManager;
    private final Application application;
    private final ExecutorService executor;

    public DynamicSpaceRepository(Application application) {
        this.application = application;
        AppDatabase db = AppDatabase.getInstance(application);
        fileDao = db.fileDao();
        storageManager = new CloudStorageManager();
        firestoreService = new FirestoreSyncService();
        authManager = AuthManager.getInstance();
        executor = Executors.newFixedThreadPool(4);
    }

    public LiveData<List<FileEntity>> getActiveFiles() {
        return fileDao.getAllActiveFiles(authManager.getUserId(application));
    }

    public void syncUserCloudMetadata() {
        String userId = authManager.getUserId(application);
        if (userId.isEmpty()) return;
        firestoreService.fetchUserCloudFiles(userId, new FirestoreSyncService.MetadataCallback() {
            @Override
            public void onSuccess(List<FileEntity> cloudFiles) {
                if (cloudFiles != null && !cloudFiles.isEmpty()) {
                    executor.execute(() -> fileDao.insertFiles(cloudFiles));
                }
            }

            @Override
            public void onFailure(Exception e) {
            }
        });
    }

    public void uploadAndSyncFile(FileEntity fileEntity, android.net.Uri fileUri, SyncStatusCallback callback) {
        String userId = authManager.getUserId(application);
        if (userId.isEmpty()) {
            if (callback != null) callback.onError(new IllegalStateException("Sign in before uploading files"));
            return;
        }
        fileEntity.setUserId(userId);
        if (callback != null) callback.onSyncStarted();

        executor.execute(() -> {
            long localId = fileDao.insertFile(fileEntity);
            fileEntity.setId(localId);

            storageManager.uploadFile(userId, String.valueOf(localId), fileUri, new CloudStorageManager.UploadCallback() {
                @Override
                public void onProgress(int percentage) {
                    if (callback != null) callback.onSyncProgress(percentage);
                }

                @Override
                public void onSuccess(String downloadUrl) {
                    fileEntity.setCloud(true);
                    fileEntity.setCloudUrl(downloadUrl);
                    fileEntity.setCloudSyncStatus("SYNCED");

                    executor.execute(() -> fileDao.updateFile(fileEntity));

                    firestoreService.saveFileMetadata(userId, fileEntity, new FirestoreSyncService.SyncCallback() {
                        @Override
                        public void onSuccess() {
                            if (callback != null) callback.onSyncComplete(fileEntity);
                        }

                        @Override
                        public void onFailure(Exception e) {
                            if (callback != null) callback.onError(e);
                        }
                    });
                }

                @Override
                public void onFailure(Exception e) {
                    if (callback != null) callback.onError(e);
                }
            });
        });
    }
}