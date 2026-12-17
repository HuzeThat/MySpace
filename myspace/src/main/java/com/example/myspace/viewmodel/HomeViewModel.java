package com.example.myspace.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.repository.FileRepository;

import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    private final FileRepository fileRepository;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        fileRepository = new FileRepository(application);
    }

    public LiveData<Long> getTotalCloudUsedSize() {
        return fileRepository.getCloudFilesSize();
    }

    public LiveData<Long> getCloudPhotosSize() {
        return fileRepository.getCloudPhotosSize();
    }

    public LiveData<Long> getCloudVideosSize() {
        return fileRepository.getCloudVideosSize();
    }

    public LiveData<Long> getCloudDocsSize() {
        return fileRepository.getCloudDocsSize();
    }

    public LiveData<Long> getCloudOtherSize() {
        return fileRepository.getCloudOtherSize();
    }

    public LiveData<List<FileEntity>> getActiveFiles() {
        return fileRepository.getAllActiveFiles();
    }

    public LiveData<List<FileEntity>> getRecentFiles(int limit) {
        return fileRepository.getRecentFiles(limit);
    }

    public LiveData<List<FileEntity>> searchFiles(String query) {
        return fileRepository.searchFiles(query);
    }

    public void deleteFile(FileEntity file) {
        file.setDeleted(true);
        fileRepository.updateFile(file);
    }

    public void toggleFavorite(FileEntity file) {
        file.setFavorite(!file.isFavorite());
        fileRepository.updateFile(file);
    }
}