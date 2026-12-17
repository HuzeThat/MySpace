package com.example.myspace.service;

import android.content.Context;
import android.net.Uri;

import com.example.myspace.data.entity.FileEntity;

import java.io.File;

public class CloudStorageService {

    // Unlimited Cloud Storage Engine (No Limit)
    public static final long DEFAULT_CLOUD_QUOTA_BYTES = Long.MAX_VALUE;

    public interface UploadCallback {
        void onProgress(int percentage);
        void onSuccess(String cloudUrl);
        void onFailure(Exception e);
    }

    public static void uploadFileToCloud(Context context, FileEntity entity, UploadCallback callback) {
        new Thread(() -> {
            try {
                for (int progress = 0; progress <= 100; progress += 20) {
                    Thread.sleep(100);
                    if (callback != null) {
                        int finalProgress = progress;
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onProgress(finalProgress));
                    }
                }

                String simulatedCloudUrl = "https://cloud.myspace.com/v1/files/" + entity.getName();
                entity.setCloudUrl(simulatedCloudUrl);
                entity.setCloudSyncStatus("SYNCED");

                if (callback != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onSuccess(simulatedCloudUrl));
                }
            } catch (Exception e) {
                if (callback != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onFailure(e));
                }
            }
        }).start();
    }
}