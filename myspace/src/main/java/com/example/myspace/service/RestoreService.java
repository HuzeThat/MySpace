package com.example.myspace.service;

import android.content.Context;
import android.net.Uri;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.BackupFileEntity;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.util.FileUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

public class RestoreService {

    public interface RestoreListener {
        void onProgress(int percentage, int currentFile, int totalFiles);
        void onComplete(int restoredCount);
        void onError(Exception e);
    }

    public static void restoreBackupFiles(Context context, List<BackupFileEntity> backupFiles, RestoreListener listener) {
        new Thread(() -> {
            try {
                File restoreDir = new File(context.getFilesDir(), "restored");
                if (!restoreDir.exists()) {
                    restoreDir.mkdirs();
                }

                int total = backupFiles != null ? backupFiles.size() : 0;
                int count = 0;
                int restoredSuccess = 0;
                String activeUserId = AuthManager.getInstance().getActiveUserEmail(context);

                if (backupFiles != null) {
                    for (BackupFileEntity bf : backupFiles) {
                        count++;
                        File backupFile = new File(bf.getBackupUri());

                        if (backupFile.exists()) {
                            File restoredFile = new File(restoreDir, backupFile.getName());
                            copyFile(backupFile, restoredFile);

                            FileEntity entity = new FileEntity(
                                    activeUserId,
                                    restoredFile.getName(),
                                    restoredFile.getAbsolutePath(),
                                    Uri.fromFile(restoredFile).toString(),
                                    FileUtils.getMimeType(restoredFile.getAbsolutePath()),
                                    FileUtils.getFileExtension(restoredFile.getName()),
                                    restoredFile.length(),
                                    null,
                                    System.currentTimeMillis(),
                                    System.currentTimeMillis(),
                                    false,
                                    false,
                                    "RESTORED",
                                    true,
                                    "https://cloud.myspace.com/v1/restored/" + restoredFile.getName(),
                                    "SYNCED"
                            );
                            AppDatabase.getInstance(context).fileDao().insertFile(entity);
                            restoredSuccess++;
                        }

                        if (listener != null && total > 0) {
                            int percentage = (count * 100) / total;
                            listener.onProgress(percentage, count, total);
                        }
                    }
                }

                if (listener != null) {
                    listener.onComplete(restoredSuccess);
                }

            } catch (Exception e) {
                if (listener != null) {
                    listener.onError(e);
                }
            }
        }).start();
    }

    private static void copyFile(File src, File dst) throws Exception {
        try (InputStream in = new FileInputStream(src);
             OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        }
    }
}