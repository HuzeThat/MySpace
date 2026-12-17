package com.example.myspace.service;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.BackupEntity;
import com.example.myspace.data.entity.FileEntity;

import java.util.List;

public class BackupService {

    public interface BackupListener {
        void onProgress(int percentage, int currentFile, int totalFiles);
        void onComplete(BackupEntity backupEntity);
        void onError(Exception e);
    }

    public interface RestoreListener {
        void onProgress(int percentage, int currentFile, int totalFiles);
        void onComplete();
        void onError(Exception e);
    }

    public static void createBackup(Context context, List<FileEntity> filesToBackup, BackupListener listener) {
        if (context == null || filesToBackup == null) return;
        final Context appContext = context.getApplicationContext();

        new Thread(() -> {
            try {
                String activeUserId = AuthManager.getInstance().getActiveUserEmail(appContext);
                long totalSize = 0;
                for (FileEntity file : filesToBackup) {
                    totalSize += file.getSize();
                }

                String backupName = "Backup_" + System.currentTimeMillis();
                BackupEntity entity = new BackupEntity(
                        activeUserId,
                        backupName,
                        totalSize,
                        filesToBackup.size(),
                        System.currentTimeMillis(),
                        "/sdcard/MySpace/Backups/" + backupName
                );

                AppDatabase.getInstance(appContext).backupDao().insertBackup(entity);

                if (listener != null) {
                    new Handler(Looper.getMainLooper()).post(() -> listener.onComplete(entity));
                }
            } catch (Exception e) {
                if (listener != null) {
                    new Handler(Looper.getMainLooper()).post(() -> listener.onError(e));
                }
            }
        }).start();
    }

    public static void restoreBackup(Context context, BackupEntity backupEntity, RestoreListener listener) {
        if (context == null || backupEntity == null) return;

        new Thread(() -> {
            try {
                Thread.sleep(1000); // Simulate restore process
                if (listener != null) {
                    new Handler(Looper.getMainLooper()).post(() -> listener.onComplete());
                }
            } catch (Exception e) {
                if (listener != null) {
                    new Handler(Looper.getMainLooper()).post(() -> listener.onError(e));
                }
            }
        }).start();
    }
}