package com.example.myspace.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "folders")
public class FolderEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @NonNull
    private String userId;

    private String name;
    private Long parentId;
    private String path;
    private long createdAt;
    private boolean isShared;
    private String ownerEmail;
    private String collaboratorsJson;

    public FolderEntity(@NonNull String userId, String name, Long parentId, String path, long createdAt) {
        this.userId = userId;
        this.name = name;
        this.parentId = parentId;
        this.path = path;
        this.createdAt = createdAt;
        this.isShared = false;
        this.ownerEmail = userId;
        this.collaboratorsJson = "";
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

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isShared() {
        return isShared;
    }

    public void setShared(boolean shared) {
        isShared = shared;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public void setOwnerEmail(String ownerEmail) {
        this.ownerEmail = ownerEmail;
    }

    public String getCollaboratorsJson() {
        return collaboratorsJson;
    }

    public void setCollaboratorsJson(String collaboratorsJson) {
        this.collaboratorsJson = collaboratorsJson;
    }
}