package com.example.myspace.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.myspace.data.entity.BackupEntity;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.entity.FolderEntity;

@Database(entities = {FileEntity.class, FolderEntity.class, BackupEntity.class}, version = 5, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "myspace_database.db";
    private static volatile AppDatabase instance;

    public abstract FileDao fileDao();
    public abstract FolderDao folderDao();
    public abstract BackupDao backupDao();

    public static AppDatabase getInstance(final Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}