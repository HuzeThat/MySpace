package com.example.myspace.service;

import android.content.Context;

import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StorageCleanerService {

    public static class CleanScanResult {
        public List<FileEntity> duplicates = new ArrayList<>();
        public List<FileEntity> largeFiles = new ArrayList<>();
        public long reclaimableBytes = 0;
    }

    public interface ScanCallback {
        void onScanComplete(CleanScanResult result);
    }

    public static void scanStorage(Context context, ScanCallback callback) {
        new Thread(() -> {
            CleanScanResult result = new CleanScanResult();
            try {
                String activeUserId = AuthManager.getInstance().getActiveUserEmail(context);
                List<FileEntity> allFiles = AppDatabase.getInstance(context).fileDao().getActiveFilesList(activeUserId);

                if (allFiles != null) {
                    Map<String, List<FileEntity>> sizeMap = new HashMap<>();

                    for (FileEntity file : allFiles) {
                        // Check for large files (> 50 MB)
                        if (file.getSize() > 50 * 1024 * 1024) {
                            result.largeFiles.add(file);
                        }

                        // Group by size and name to detect duplicates
                        String key = file.getName() + "_" + file.getSize();
                        if (!sizeMap.containsKey(key)) {
                            sizeMap.put(key, new ArrayList<>());
                        }
                        sizeMap.get(key).add(file);
                    }

                    // Find duplicate file groups
                    for (List<FileEntity> group : sizeMap.values()) {
                        if (group.size() > 1) {
                            // First file is original, remaining are duplicates
                            for (int i = 1; i < group.size(); i++) {
                                FileEntity dup = group.get(i);
                                result.duplicates.add(dup);
                                result.reclaimableBytes += dup.getSize();
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            if (callback != null) {
                callback.onScanComplete(result);
            }
        }).start();
    }

    public static void cleanDuplicates(Context context, List<FileEntity> duplicates) {
        if (context == null || duplicates == null || duplicates.isEmpty()) return;
        new Thread(() -> {
            try {
                for (FileEntity dup : duplicates) {
                    dup.setDeleted(true);
                    AppDatabase.getInstance(context).fileDao().updateFile(dup);
                }
            } catch (Exception ignored) {
            }
        }).start();
    }
}