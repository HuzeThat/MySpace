package com.example.myspace.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.repository.FileRepository;

import java.util.List;

public class PhotosViewModel extends AndroidViewModel {

    private final FileRepository fileRepository;

    public PhotosViewModel(@NonNull Application application) {
        super(application);
        fileRepository = new FileRepository(application);
    }

    public LiveData<List<FileEntity>> getCloudPhotos() {
        return fileRepository.getCloudPhotos();
    }

    public LiveData<List<FileEntity>> getCloudVideos() {
        return fileRepository.getCloudVideos();
    }

    public LiveData<List<FileEntity>> getCloudDocuments() {
        return fileRepository.getCloudDocuments();
    }

    public LiveData<List<FileEntity>> getCloudAudio() {
        return fileRepository.getCloudAudio();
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