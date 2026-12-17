package com.example.myspace.data.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.database.BackupDao;
import com.example.myspace.data.entity.BackupEntity;
import com.example.myspace.service.AuthManager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BackupRepository {

    private final BackupDao backupDao;
    private final Application application;
    private final ExecutorService executor;

    public BackupRepository(Application application) {
        this.application = application;
        AppDatabase db = AppDatabase.getInstance(application);
        backupDao = db.backupDao();
        executor = Executors.newFixedThreadPool(4);
    }

    public String getActiveUserId() {
        return AuthManager.getInstance().getUserId(application);
    }

    public LiveData<List<BackupEntity>> getBackups() {
        return backupDao.getBackupsByUser(getActiveUserId());
    }

    public void insertBackup(BackupEntity backup) {
        if (backup.getUserId() == null || backup.getUserId().isEmpty()) {
            backup.setUserId(getActiveUserId());
        }
        executor.execute(() -> backupDao.insertBackup(backup));
    }

    public void deleteBackup(BackupEntity backup) {
        executor.execute(() -> backupDao.deleteBackup(backup));
    }
}