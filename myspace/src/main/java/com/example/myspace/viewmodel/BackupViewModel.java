package com.example.myspace.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.myspace.data.entity.BackupEntity;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.repository.BackupRepository;
import com.example.myspace.data.repository.FileRepository;

import java.util.List;

public class BackupViewModel extends AndroidViewModel {

    private final BackupRepository backupRepository;
    private final FileRepository fileRepository;

    public BackupViewModel(@NonNull Application application) {
        super(application);
        backupRepository = new BackupRepository(application);
        fileRepository = new FileRepository(application);
    }

    public LiveData<List<BackupEntity>> getBackups() {
        return backupRepository.getBackups();
    }

    public LiveData<List<FileEntity>> getActiveFiles() {
        return fileRepository.getAllActiveFiles();
    }

    public void insertBackup(BackupEntity backup) {
        backupRepository.insertBackup(backup);
    }

    public void deleteBackup(BackupEntity backup) {
        backupRepository.deleteBackup(backup);
    }
}