package com.example.myspace.data.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.myspace.data.entity.FolderEntity;

import java.util.List;

@Dao
public interface FolderDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertFolder(FolderEntity folder);

    @Update
    void updateFolder(FolderEntity folder);

    @Delete
    void deleteFolder(FolderEntity folder);

    @Query("DELETE FROM folders WHERE LOWER(userId) = LOWER(:userId)")
    void deleteAllFoldersByUser(String userId);

    @Query("SELECT * FROM folders WHERE (LOWER(userId) = LOWER(:userId) OR LOWER(collaboratorsJson) LIKE '%' || LOWER(:userId) || '%') AND parentId IS NULL ORDER BY createdAt DESC")
    LiveData<List<FolderEntity>> getRootFolders(String userId);

    @Query("SELECT * FROM folders WHERE (LOWER(userId) = LOWER(:userId) OR LOWER(collaboratorsJson) LIKE '%' || LOWER(:userId) || '%') AND parentId = :parentId ORDER BY createdAt DESC")
    LiveData<List<FolderEntity>> getSubFolders(String userId, long parentId);

    @Query("SELECT * FROM folders WHERE (LOWER(userId) = LOWER(:userId) OR LOWER(collaboratorsJson) LIKE '%' || LOWER(:userId) || '%') AND name LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    LiveData<List<FolderEntity>> searchFolders(String userId, String query);
}