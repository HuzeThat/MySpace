package com.example.myspace.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "backup_files")
public class BackupFileEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long backupId;
    private long fileId;
    private String originalUri;
    private String backupUri;
    private long backupDate;
    private String status; // "BACKED_UP", "RESTORED", "FAILED"

    public BackupFileEntity(long backupId, long fileId, String originalUri, String backupUri, long backupDate, String status) {
        this.backupId = backupId;
        this.fileId = fileId;
        this.originalUri = originalUri;
        this.backupUri = backupUri;
        this.backupDate = backupDate;
        this.status = status;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBackupId() {
        return backupId;
    }

    public void setBackupId(long backupId) {
        this.backupId = backupId;
    }

    public long getFileId() {
        return fileId;
    }

    public void setFileId(long fileId) {
        this.fileId = fileId;
    }

    public String getOriginalUri() {
        return originalUri;
    }

    public void setOriginalUri(String originalUri) {
        this.originalUri = originalUri;
    }

    public String getBackupUri() {
        return backupUri;
    }

    public void setBackupUri(String backupUri) {
        this.backupUri = backupUri;
    }

    public long getBackupDate() {
        return backupDate;
    }

    public void setBackupDate(long backupDate) {
        this.backupDate = backupDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}