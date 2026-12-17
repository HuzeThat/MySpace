package com.example.myspace.data.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.myspace.data.entity.BackupEntity;

import java.util.List;

@Dao
public interface BackupDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertBackup(BackupEntity backup);

    @Delete
    void deleteBackup(BackupEntity backup);

    @Query("SELECT * FROM backups WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<BackupEntity>> getBackupsByUser(String userId);

    @Query("SELECT * FROM backups WHERE userId = :userId ORDER BY createdAt DESC")
    LiveData<List<BackupEntity>> getAllBackups(String userId);
}