package com.example.myspace.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.entity.FolderEntity;
import com.example.myspace.data.repository.FileRepository;
import com.example.myspace.data.repository.FolderRepository;
import com.example.myspace.service.AuthManager;

import java.util.Collections;
import java.util.List;

public class FilesViewModel extends AndroidViewModel {

    public enum SortMode {
        NAME_ASC,
        NAME_DESC,
        DATE_NEWEST,
        DATE_OLDEST,
        SIZE_LARGEST,
        SIZE_SMALLEST
    }

    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;

    private final MutableLiveData<Long> currentFolderId = new MutableLiveData<>(null);
    private final MutableLiveData<SortMode> currentSortMode = new MutableLiveData<>(SortMode.DATE_NEWEST);

    public FilesViewModel(@NonNull Application application) {
        super(application);
        fileRepository = new FileRepository(application);
        folderRepository = new FolderRepository(application);
    }

    public LiveData<Long> getCurrentFolderId() {
        return currentFolderId;
    }

    public void setCurrentFolderId(Long folderId) {
        currentFolderId.setValue(folderId);
    }

    public LiveData<SortMode> getCurrentSortMode() {
        return currentSortMode;
    }

    public void setSortMode(SortMode sortMode) {
        currentSortMode.setValue(sortMode);
    }

    public LiveData<List<FolderEntity>> getFolders() {
        return folderRepository.getFolders(currentFolderId.getValue());
    }

    public LiveData<List<FileEntity>> getFiles() {
        return fileRepository.getFilesByFolder(currentFolderId.getValue());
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

    public LiveData<List<FileEntity>> getCloudOthers() {
        return fileRepository.getCloudOthers();
    }

    public void sortFolders(List<FolderEntity> folders, SortMode mode) {
        if (folders == null || folders.isEmpty()) return;
        Collections.sort(folders, (f1, f2) -> {
            if (mode == SortMode.NAME_ASC) {
                return f1.getName().compareToIgnoreCase(f2.getName());
            } else if (mode == SortMode.NAME_DESC) {
                return f2.getName().compareToIgnoreCase(f1.getName());
            } else if (mode == SortMode.DATE_OLDEST) {
                return Long.compare(f1.getCreatedAt(), f2.getCreatedAt());
            } else {
                return Long.compare(f2.getCreatedAt(), f1.getCreatedAt());
            }
        });
    }

    public void sortFiles(List<FileEntity> files, SortMode mode) {
        if (files == null || files.isEmpty()) return;
        Collections.sort(files, (f1, f2) -> {
            if (mode == SortMode.NAME_ASC) {
                return f1.getName().compareToIgnoreCase(f2.getName());
            } else if (mode == SortMode.NAME_DESC) {
                return f2.getName().compareToIgnoreCase(f1.getName());
            } else if (mode == SortMode.DATE_OLDEST) {
                return Long.compare(f1.getCreatedAt(), f2.getCreatedAt());
            } else if (mode == SortMode.SIZE_LARGEST) {
                return Long.compare(f2.getSize(), f1.getSize());
            } else if (mode == SortMode.SIZE_SMALLEST) {
                return Long.compare(f1.getSize(), f2.getSize());
            } else {
                return Long.compare(f2.getCreatedAt(), f1.getCreatedAt());
            }
        });
    }

    public void createFolder(String folderName) {
        if (folderName == null || folderName.trim().isEmpty()) return;
        String activeUserId = AuthManager.getInstance().getActiveUserEmail(getApplication());
        FolderEntity folder = new FolderEntity(
                activeUserId,
                folderName.trim(),
                currentFolderId.getValue(),
                "",
                System.currentTimeMillis()
        );
        folderRepository.insertFolder(folder);
    }

    public void updateFolder(FolderEntity folder) {
        folderRepository.updateFolder(folder);
    }

    public void deleteFolder(FolderEntity folder) {
        folderRepository.deleteFolder(folder);
    }

    public void updateFile(FileEntity file) {
        fileRepository.updateFile(file);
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