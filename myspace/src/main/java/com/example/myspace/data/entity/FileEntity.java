package com.example.myspace.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "files")
public class FileEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @NonNull
    private String userId;

    private String name;
    private String path;
    private String uri;
    private String mimeType;
    private String extension;
    private long size;
    private Long folderId;
    private long createdAt;
    private long modifiedAt;
    private boolean isFavorite;
    private boolean isDeleted;
    private String storageType;
    private boolean isCloud;
    private String cloudUrl;
    private String cloudSyncStatus;
    private boolean isOfflineAvailable;
    private boolean isEncrypted;

    public FileEntity(@NonNull String userId, String name, String path, String uri, String mimeType, String extension, long size, Long folderId, long createdAt, long modifiedAt, boolean isFavorite, boolean isDeleted, String storageType, boolean isCloud, String cloudUrl, String cloudSyncStatus) {
        this.userId = userId;
        this.name = name;
        this.path = path;
        this.uri = uri;
        this.mimeType = mimeType;
        this.extension = extension;
        this.size = size;
        this.folderId = folderId;
        this.createdAt = createdAt;
        this.modifiedAt = modifiedAt;
        this.isFavorite = isFavorite;
        this.isDeleted = isDeleted;
        this.storageType = storageType;
        this.isCloud = isCloud;
        this.cloudUrl = cloudUrl;
        this.cloudSyncStatus = cloudSyncStatus;
        this.isOfflineAvailable = false;
        this.isEncrypted = true;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    @NonNull
    public String getUserId() {
        return userId;
    }

    public void setUserId(@NonNull String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public Long getFolderId() {
        return folderId;
    }

    public void setFolderId(Long folderId) {
        this.folderId = folderId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getModifiedAt() {
        return modifiedAt;
    }

    public void setModifiedAt(long modifiedAt) {
        this.modifiedAt = modifiedAt;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public boolean isDeleted() {
        return isDeleted;
    }

    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public boolean isCloud() {
        return isCloud;
    }

    public void setCloud(boolean cloud) {
        isCloud = cloud;
    }

    public String getCloudUrl() {
        return cloudUrl;
    }

    public void setCloudUrl(String cloudUrl) {
        this.cloudUrl = cloudUrl;
    }

    public String getCloudSyncStatus() {
        return cloudSyncStatus;
    }

    public void setCloudSyncStatus(String cloudSyncStatus) {
        this.cloudSyncStatus = cloudSyncStatus;
    }

    public boolean isOfflineAvailable() {
        return isOfflineAvailable;
    }

    public void setOfflineAvailable(boolean offlineAvailable) {
        isOfflineAvailable = offlineAvailable;
    }

    public boolean isEncrypted() {
        return isEncrypted;
    }

    public void setEncrypted(boolean encrypted) {
        isEncrypted = encrypted;
    }
}