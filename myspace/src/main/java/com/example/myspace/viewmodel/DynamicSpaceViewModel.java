package com.example.myspace.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.repository.DynamicSpaceRepository;

import java.util.List;

public class DynamicSpaceViewModel extends AndroidViewModel {

    private final DynamicSpaceRepository repository;

    private final MutableLiveData<Integer> uploadProgressLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> isSyncingLiveData = new MutableLiveData<>(false);

    public DynamicSpaceViewModel(@NonNull Application application) {
        super(application);
        repository = new DynamicSpaceRepository(application);
        syncCloudData();
    }

    public LiveData<List<FileEntity>> getActiveFiles() {
        return repository.getActiveFiles();
    }

    public LiveData<Integer> getUploadProgress() {
        return uploadProgressLiveData;
    }

    public LiveData<Boolean> getIsSyncing() {
        return isSyncingLiveData;
    }

    public void syncCloudData() {
        isSyncingLiveData.postValue(true);
        repository.syncUserCloudMetadata();
        isSyncingLiveData.postValue(false);
    }

    public void uploadFile(FileEntity fileEntity, android.net.Uri uri) {
        repository.uploadAndSyncFile(fileEntity, uri, new DynamicSpaceRepository.SyncStatusCallback() {
            @Override
            public void onSyncStarted() {
                isSyncingLiveData.postValue(true);
            }

            @Override
            public void onSyncProgress(int percentage) {
                uploadProgressLiveData.postValue(percentage);
            }

            @Override
            public void onSyncComplete(FileEntity entity) {
                isSyncingLiveData.postValue(false);
                uploadProgressLiveData.postValue(100);
            }

            @Override
            public void onError(Exception e) {
                isSyncingLiveData.postValue(false);
            }
        });
    }
}