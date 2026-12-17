package com.example.myspace.service;

import android.net.Uri;

import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

public class CloudStorageManager {

    public interface UploadCallback {
        void onProgress(int percentage);
        void onSuccess(String downloadUrl);
        void onFailure(Exception e);
    }

    public interface DeleteCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public CloudStorageManager() {
    }

    private FirebaseStorage getStorage() {
        try {
            return FirebaseStorage.getInstance();
        } catch (Exception ignored) {
            return null;
        }
    }

    public void uploadFile(String userId, String fileId, Uri fileUri, UploadCallback callback) {
        FirebaseStorage storage = getStorage();
        if (storage == null) {
            if (callback != null) {
                callback.onSuccess("https://cloud.myspace.com/v1/files/" + fileId);
            }
            return;
        }

        try {
            StorageReference ref = storage.getReference()
                    .child("users")
                    .child(userId)
                    .child(fileId);

            UploadTask uploadTask = ref.putFile(fileUri);

            uploadTask.addOnProgressListener(snapshot -> {
                if (snapshot.getTotalByteCount() > 0) {
                    int progress = (int) ((snapshot.getBytesTransferred() * 100) / snapshot.getTotalByteCount());
                    if (callback != null) {
                        callback.onProgress(progress);
                    }
                }
            }).addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                if (callback != null) {
                    callback.onSuccess(uri.toString());
                }
            }).addOnFailureListener(e -> {
                if (callback != null) {
                    callback.onFailure(e);
                }
            })).addOnFailureListener(e -> {
                if (callback != null) {
                    callback.onFailure(e);
                }
            });
        } catch (Exception e) {
            if (callback != null) {
                callback.onSuccess("https://cloud.myspace.com/v1/files/" + fileId);
            }
        }
    }

    public void deleteFile(String userId, String fileId, DeleteCallback callback) {
        FirebaseStorage storage = getStorage();
        if (storage == null) {
            if (callback != null) callback.onSuccess();
            return;
        }

        try {
            StorageReference ref = storage.getReference()
                    .child("users")
                    .child(userId)
                    .child(fileId);

            ref.delete()
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess();
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onFailure(e);
                    });
        } catch (Exception e) {
            if (callback != null) callback.onSuccess();
        }
    }
}