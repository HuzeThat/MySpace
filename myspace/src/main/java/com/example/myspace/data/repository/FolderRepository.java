package com.example.myspace.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.database.FileDao;
import com.example.myspace.data.database.FolderDao;
import com.example.myspace.data.entity.FolderEntity;
import com.example.myspace.service.AuthManager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FolderRepository {

    public interface OnFolderCreatedListener {
        void onFolderCreated(long folderId);
    }

    private final FolderDao folderDao;
    private final FileDao fileDao;
    private final Application application;
    private final ExecutorService executor;

    public FolderRepository(Application application) {
        this.application = application;
        AppDatabase db = AppDatabase.getInstance(application);
        folderDao = db.folderDao();
        fileDao = db.fileDao();
        executor = Executors.newFixedThreadPool(4);
    }

    public String getActiveUserId() {
        return AuthManager.getInstance().getUserId(application);
    }

    public LiveData<List<FolderEntity>> getFolders(Long parentId) {
        String userId = getActiveUserId();
        return parentId == null ? folderDao.getRootFolders(userId) : folderDao.getSubFolders(userId, parentId);
    }

    public LiveData<List<FolderEntity>> searchFolders(String query) {
        return folderDao.searchFolders(getActiveUserId(), query);
    }

    public void insertFolder(FolderEntity folder) {
        if (folder.getUserId() == null || folder.getUserId().isEmpty()) {
            folder.setUserId(getActiveUserId());
        }
        executor.execute(() -> folderDao.insertFolder(folder));
    }

    public void insertFolderAndGetId(FolderEntity folder, OnFolderCreatedListener listener) {
        if (folder.getUserId() == null || folder.getUserId().isEmpty()) {
            folder.setUserId(getActiveUserId());
        }
        executor.execute(() -> {
            long newFolderId = folderDao.insertFolder(folder);
            if (listener != null) {
                listener.onFolderCreated(newFolderId);
            }
        });
    }

    public void updateFolder(FolderEntity folder) {
        executor.execute(() -> folderDao.updateFolder(folder));
    }

    public void deleteFolder(FolderEntity folder) {
        executor.execute(() -> {
            fileDao.moveFilesToTrashByFolder(folder.getId(), System.currentTimeMillis());
            folderDao.deleteFolder(folder);
        });
    }
}