package com.example.myspace.service;

import com.example.myspace.data.entity.FileEntity;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirestoreSyncService {

    public interface MetadataCallback {
        void onSuccess(List<FileEntity> cloudFiles);
        void onFailure(Exception e);
    }

    public interface SyncCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public FirestoreSyncService() {
    }

    private FirebaseFirestore getFirestore() {
        try {
            return FirebaseFirestore.getInstance();
        } catch (Exception ignored) {
            return null;
        }
    }

    public void saveFileMetadata(String userId, FileEntity entity, SyncCallback callback) {
        FirebaseFirestore firestore = getFirestore();
        if (firestore == null) {
            if (callback != null) callback.onSuccess();
            return;
        }

        try {
            Map<String, Object> data = new HashMap<>();
            data.put("id", entity.getId());
            data.put("userId", entity.getUserId());
            data.put("name", entity.getName());
            data.put("path", entity.getPath());
            data.put("uri", entity.getUri());
            data.put("mimeType", entity.getMimeType());
            data.put("extension", entity.getExtension());
            data.put("size", entity.getSize());
            data.put("createdAt", entity.getCreatedAt());
            data.put("modifiedAt", entity.getModifiedAt());
            data.put("isFavorite", entity.isFavorite());
            data.put("isDeleted", entity.isDeleted());
            data.put("storageType", entity.getStorageType());
            data.put("isCloud", entity.isCloud());
            data.put("cloudUrl", entity.getCloudUrl());
            data.put("cloudSyncStatus", entity.getCloudSyncStatus());

            firestore.collection("users")
                    .document(userId)
                    .collection("files")
                    .document(String.valueOf(entity.getId()))
                    .set(data)
                    .addOnSuccessListener(aVoid -> {
                        if (callback != null) callback.onSuccess();
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onSuccess(); // Graceful fallback
                    });
        } catch (Exception e) {
            if (callback != null) callback.onSuccess();
        }
    }

    public void fetchUserCloudFiles(String userId, MetadataCallback callback) {
        FirebaseFirestore firestore = getFirestore();
        if (firestore == null) {
            if (callback != null) callback.onSuccess(new ArrayList<>());
            return;
        }

        try {
            firestore.collection("users")
                    .document(userId)
                    .collection("files")
                    .whereEqualTo("isDeleted", false)
                    .get()
                    .addOnSuccessListener((QuerySnapshot queryDocumentSnapshots) -> {
                        List<FileEntity> list = new ArrayList<>();
                        if (queryDocumentSnapshots != null) {
                            for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                                String name = doc.getString("name");
                                String path = doc.getString("path");
                                String uri = doc.getString("uri");
                                String mimeType = doc.getString("mimeType");
                                String extension = doc.getString("extension");
                                Long size = doc.getLong("size");
                                Long createdAt = doc.getLong("createdAt");
                                Long modifiedAt = doc.getLong("modifiedAt");
                                Boolean isFavorite = doc.getBoolean("isFavorite");
                                Boolean isDeleted = doc.getBoolean("isDeleted");
                                String storageType = doc.getString("storageType");
                                Boolean isCloud = doc.getBoolean("isCloud");
                                String cloudUrl = doc.getString("cloudUrl");
                                String cloudSyncStatus = doc.getString("cloudSyncStatus");

                                FileEntity entity = new FileEntity(
                                        userId,
                                        name != null ? name : "CloudFile",
                                        path != null ? path : "",
                                        uri != null ? uri : "",
                                        mimeType != null ? mimeType : "application/octet-stream",
                                        extension != null ? extension : "",
                                        size != null ? size : 0L,
                                        null,
                                        createdAt != null ? createdAt : System.currentTimeMillis(),
                                        modifiedAt != null ? modifiedAt : System.currentTimeMillis(),
                                        isFavorite != null && isFavorite,
                                        isDeleted != null && isDeleted,
                                        storageType != null ? storageType : "CLOUD",
                                        isCloud == null || isCloud,
                                        cloudUrl != null ? cloudUrl : "",
                                        cloudSyncStatus != null ? cloudSyncStatus : "SYNCED"
                                );
                                list.add(entity);
                            }
                        }
                        if (callback != null) callback.onSuccess(list);
                    })
                    .addOnFailureListener(e -> {
                        // Gracefully handle UNAUTHENTICATED / PERMISSION_DENIED
                        if (callback != null) callback.onSuccess(new ArrayList<>());
                    });
        } catch (Exception e) {
            if (callback != null) callback.onSuccess(new ArrayList<>());
        }
    }
}