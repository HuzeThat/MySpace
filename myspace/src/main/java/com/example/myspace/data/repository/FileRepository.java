package com.example.myspace.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.database.FileDao;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.service.AuthManager;
import com.example.myspace.service.FirestoreSyncService;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileRepository {

    private final FileDao fileDao;
    private final Application application;
    private final ExecutorService executor;
    private final FirestoreSyncService firestoreSyncService;

    public FileRepository(Application application) {
        this.application = application;
        AppDatabase db = AppDatabase.getInstance(application);
        fileDao = db.fileDao();
        executor = Executors.newFixedThreadPool(4);
        firestoreSyncService = new FirestoreSyncService();

        syncCloudCatalog();
    }

    public String getActiveUserId() {
        return AuthManager.getInstance().getUserId(application);
    }

    public void syncCloudCatalog() {
        String userId = getActiveUserId();
        if (!userId.isEmpty()) {
            executor.execute(() -> fileDao.fixLegacyUnassignedFiles(userId));

            firestoreSyncService.fetchUserCloudFiles(userId, new FirestoreSyncService.MetadataCallback() {
                @Override
                public void onSuccess(List<FileEntity> cloudFiles) {
                    if (cloudFiles != null && !cloudFiles.isEmpty()) {
                        for (FileEntity f : cloudFiles) {
                            f.setUserId(userId);
                        }
                        executor.execute(() -> fileDao.insertFiles(cloudFiles));
                    }
                }

                @Override
                public void onFailure(Exception e) {
                }
            });
        }
    }

    public void clearAllUserFiles() {
        String userId = getActiveUserId();
        executor.execute(() -> fileDao.deleteAllFilesByUser(userId));
    }

    public LiveData<List<FileEntity>> getAllActiveFiles() {
        return fileDao.getAllActiveFiles(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getFilesByFolder(Long folderId) {
        String userId = getActiveUserId();
        return folderId == null ? fileDao.getRootFiles(userId) : fileDao.getFilesByFolder(userId, folderId);
    }

    public LiveData<List<FileEntity>> getCloudPhotos() {
        return fileDao.getCloudPhotos(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getCloudVideos() {
        return fileDao.getCloudVideos(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getCloudDocuments() {
        return fileDao.getCloudDocuments(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getCloudAudio() {
        return fileDao.getCloudAudio(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getCloudOthers() {
        return fileDao.getCloudOthers(getActiveUserId());
    }

    public LiveData<Long> getCloudFilesSize() {
        return fileDao.getCloudFilesSize(getActiveUserId());
    }

    public LiveData<Long> getCloudPhotosSize() {
        return fileDao.getCloudPhotosSize(getActiveUserId());
    }

    public LiveData<Long> getCloudVideosSize() {
        return fileDao.getCloudVideosSize(getActiveUserId());
    }

    public LiveData<Long> getCloudDocsSize() {
        return fileDao.getCloudDocsSize(getActiveUserId());
    }

    public LiveData<Long> getCloudOtherSize() {
        return fileDao.getCloudOtherSize(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getFavoriteFiles() {
        return fileDao.getFavoriteFiles(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getTrashFiles() {
        return fileDao.getTrashFiles(getActiveUserId());
    }

    public LiveData<List<FileEntity>> getRecentFiles(int limit) {
        return fileDao.getRecentFiles(getActiveUserId(), limit);
    }

    public LiveData<List<FileEntity>> searchFiles(String query) {
        return fileDao.searchFiles(getActiveUserId(), query);
    }

    public void insertFile(FileEntity file) {
        file.setUserId(getActiveUserId());
        executor.execute(() -> {
            fileDao.insertFile(file);
            firestoreSyncService.saveFileMetadata(file.getUserId(), file, null);
        });
    }

    public void updateFile(FileEntity file) {
        file.setUserId(getActiveUserId());
        executor.execute(() -> {
            fileDao.updateFile(file);
            firestoreSyncService.saveFileMetadata(file.getUserId(), file, null);
        });
    }

    public void deleteFile(FileEntity file) {
        file.setUserId(getActiveUserId());
        executor.execute(() -> {
            fileDao.deleteFile(file);
            firestoreSyncService.saveFileMetadata(file.getUserId(), file, null);
        });
    }

    public void emptyTrash() {
        executor.execute(() -> fileDao.emptyTrash(getActiveUserId()));
    }
}