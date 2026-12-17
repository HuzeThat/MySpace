package com.example.myspace.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "backups")
public class BackupEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    @NonNull
    private String userId;

    private String name;
    private long size;
    private int fileCount;
    private long createdAt;
    private String backupPath;

    public BackupEntity(@NonNull String userId, String name, long size, int fileCount, long createdAt, String backupPath) {
        this.userId = userId;
        this.name = name;
        this.size = size;
        this.fileCount = fileCount;
        this.createdAt = createdAt;
        this.backupPath = backupPath;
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

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public int getFileCount() {
        return fileCount;
    }

    public void setFileCount(int fileCount) {
        this.fileCount = fileCount;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getBackupPath() {
        return backupPath;
    }

    public void setBackupPath(String backupPath) {
        this.backupPath = backupPath;
    }
}