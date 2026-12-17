package com.example.myspace.data.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.myspace.data.entity.FileEntity;

import java.util.List;

@Dao
public interface FileDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertFile(FileEntity file);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertFiles(List<FileEntity> files);

    @Update
    void updateFile(FileEntity file);

    @Delete
    void deleteFile(FileEntity file);

    @Query("UPDATE files SET userId = LOWER(:actualUserId) WHERE userId = 'user@myspace.com' OR userId IS NULL OR userId = ''")
    void fixLegacyUnassignedFiles(String actualUserId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND name = :fileName AND size = :fileSize LIMIT 1")
    FileEntity findFileByNameAndSize(String userId, String fileName, long fileSize);

    @Query("SELECT * FROM files WHERE id = :fileId LIMIT 1")
    FileEntity getFileById(long fileId);

    @Query("SELECT * FROM files WHERE id = :fileId LIMIT 1")
    LiveData<FileEntity> getFileByIdLiveData(long fileId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND folderId = :folderId AND isDeleted = 0")
    List<FileEntity> getFilesByFolderSync(String userId, long folderId);

    @Query("UPDATE files SET isDeleted = 1, modifiedAt = :timestamp WHERE folderId = :folderId")
    void moveFilesToTrashByFolder(long folderId, long timestamp);

    @Query("DELETE FROM files WHERE LOWER(userId) = LOWER(:userId)")
    void deleteAllFilesByUser(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getAllActiveFiles(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 ORDER BY createdAt DESC")
    List<FileEntity> getActiveFilesList(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND folderId IS NULL ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getRootFiles(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND (folderId = :folderId OR (:folderId IS NULL AND folderId IS NULL)) ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getFilesByFolder(String userId, Long folderId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType LIKE 'image/%' ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getCloudPhotos(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType LIKE 'video/%' ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getCloudVideos(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND (mimeType LIKE 'application/pdf%' OR mimeType LIKE 'application/msword%' OR mimeType LIKE 'text/%') ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getCloudDocuments(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType LIKE 'audio/%' ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getCloudAudio(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType NOT LIKE 'image/%' AND mimeType NOT LIKE 'video/%' AND mimeType NOT LIKE 'audio/%' AND mimeType NOT LIKE 'application/pdf%' ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getCloudOthers(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND isFavorite = 1 ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> getFavoriteFiles(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 1 ORDER BY modifiedAt DESC")
    LiveData<List<FileEntity>> getTrashFiles(String userId);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 ORDER BY createdAt DESC LIMIT :limit")
    LiveData<List<FileEntity>> getRecentFiles(String userId, int limit);

    @Query("SELECT * FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND name LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    LiveData<List<FileEntity>> searchFiles(String userId, String query);

    @Query("SELECT SUM(size) FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0")
    LiveData<Long> getTotalCloudUsedSize(String userId);

    @Query("SELECT SUM(size) FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0")
    LiveData<Long> getCloudFilesSize(String userId);

    @Query("SELECT SUM(size) FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType LIKE 'image/%'")
    LiveData<Long> getCloudPhotosSize(String userId);

    @Query("SELECT SUM(size) FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType LIKE 'video/%'")
    LiveData<Long> getCloudVideosSize(String userId);

    @Query("SELECT SUM(size) FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND (mimeType LIKE 'application/pdf%' OR mimeType LIKE 'application/msword%' OR mimeType LIKE 'text/%')")
    LiveData<Long> getCloudDocsSize(String userId);

    @Query("SELECT SUM(size) FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 0 AND mimeType NOT LIKE 'image/%' AND mimeType NOT LIKE 'video/%' AND mimeType NOT LIKE 'audio/%' AND mimeType NOT LIKE 'application/pdf%'")
    LiveData<Long> getCloudOtherSize(String userId);

    @Query("DELETE FROM files WHERE LOWER(userId) = LOWER(:userId) AND isDeleted = 1")
    void emptyTrash(String userId);
}