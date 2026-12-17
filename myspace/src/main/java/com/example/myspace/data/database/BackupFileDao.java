package com.example.myspace.data.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.myspace.data.entity.BackupFileEntity;

import java.util.List;

@Dao
public interface BackupFileDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertBackupFiles(List<BackupFileEntity> backupFiles);

    @Update
    void updateBackupFile(BackupFileEntity backupFile);

    @Delete
    void deleteBackupFile(BackupFileEntity backupFile);

    @Query("SELECT * FROM backup_files WHERE backupId = :backupId")
    LiveData<List<BackupFileEntity>> getFilesForBackup(long backupId);
}