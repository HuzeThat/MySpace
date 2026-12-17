package com.example.myspace.ui.photos;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myspace.R;
import com.example.myspace.adapter.FileAdapter;
import com.example.myspace.adapter.MediaAdapter;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.entity.FolderEntity;
import com.example.myspace.databinding.FragmentPhotosBinding;
import com.example.myspace.service.FileService;
import com.example.myspace.viewmodel.PhotosViewModel;
import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PhotosFragment extends Fragment implements MediaAdapter.OnMediaClickListener, FileAdapter.OnItemClickListener {

    private FragmentPhotosBinding binding;
    private PhotosViewModel viewModel;
    private MediaAdapter mediaAdapter;
    private FileAdapter fileAdapter;

    private int selectedTabPosition = 0; // 0: Photos, 1: Videos, 2: Documents, 3: Audio

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPhotosBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(PhotosViewModel.class);
        mediaAdapter = new MediaAdapter(requireContext(), this);
        fileAdapter = new FileAdapter(requireContext(), this);

        setupTabs();
        observeCategory(0);
    }

    private void setupTabs() {
        binding.tabLayoutCategories.addTab(binding.tabLayoutCategories.newTab().setText("Photos"));
        binding.tabLayoutCategories.addTab(binding.tabLayoutCategories.newTab().setText("Videos"));
        binding.tabLayoutCategories.addTab(binding.tabLayoutCategories.newTab().setText("Docs"));
        binding.tabLayoutCategories.addTab(binding.tabLayoutCategories.newTab().setText("Audio"));

        binding.tabLayoutCategories.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedTabPosition = tab.getPosition();
                observeCategory(selectedTabPosition);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void observeCategory(int position) {
        if (position == 0) {
            // Photos (Grid)
            binding.rvPhotos.setLayoutManager(new GridLayoutManager(requireContext(), 3));
            binding.rvPhotos.setAdapter(mediaAdapter);

            viewModel.getCloudPhotos().observe(getViewLifecycleOwner(), photos ->
                    updateUIList(photos, "No Uploaded Cloud Photos", "Uploaded cloud photos will appear here.", R.drawable.ic_photo, R.color.category_photos)
            );
        } else if (position == 1) {
            // Videos (Grid)
            binding.rvPhotos.setLayoutManager(new GridLayoutManager(requireContext(), 3));
            binding.rvPhotos.setAdapter(mediaAdapter);

            viewModel.getCloudVideos().observe(getViewLifecycleOwner(), videos ->
                    updateUIList(videos, "No Uploaded Cloud Videos", "Uploaded cloud videos will appear here.", R.drawable.ic_video, R.color.category_videos)
            );
        } else if (position == 2) {
            // Documents (List)
            binding.rvPhotos.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.rvPhotos.setAdapter(fileAdapter);

            viewModel.getCloudDocuments().observe(getViewLifecycleOwner(), docs ->
                    updateUIFileList(docs, "No Uploaded Cloud Documents", "Uploaded cloud documents will appear here.", R.drawable.ic_file_doc, R.color.category_documents)
            );
        } else if (position == 3) {
            // Audio (List)
            binding.rvPhotos.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.rvPhotos.setAdapter(fileAdapter);

            viewModel.getCloudAudio().observe(getViewLifecycleOwner(), audio ->
                    updateUIFileList(audio, "No Uploaded Cloud Audio", "Uploaded cloud audio files will appear here.", R.drawable.ic_file_other, R.color.category_other)
            );
        }
    }

    private void updateUIList(List<FileEntity> files, String emptyTitle, String emptyDesc, int iconRes, int iconColorRes) {
        if (files != null && !files.isEmpty()) {
            binding.layoutEmptyPhotos.setVisibility(View.GONE);
            binding.rvPhotos.setVisibility(View.VISIBLE);
            mediaAdapter.setData(files);
        } else {
            showEmptyState(emptyTitle, emptyDesc, iconRes, iconColorRes);
        }
    }

    private void updateUIFileList(List<FileEntity> files, String emptyTitle, String emptyDesc, int iconRes, int iconColorRes) {
        if (files != null && !files.isEmpty()) {
            binding.layoutEmptyPhotos.setVisibility(View.GONE);
            binding.rvPhotos.setVisibility(View.VISIBLE);
            fileAdapter.setData(new ArrayList<>(), files);
        } else {
            showEmptyState(emptyTitle, emptyDesc, iconRes, iconColorRes);
        }
    }

    private void showEmptyState(String title, String desc, int iconRes, int iconColorRes) {
        binding.layoutEmptyPhotos.setVisibility(View.VISIBLE);
        binding.rvPhotos.setVisibility(View.GONE);
        binding.tvEmptyTitle.setText(title);
        binding.tvEmptyDesc.setText(desc);
        binding.ivEmptyIcon.setImageResource(iconRes);
        binding.ivEmptyIcon.setColorFilter(requireContext().getColor(iconColorRes));
    }

    @Override
    public void onMediaClick(FileEntity file) {
        showFileOptionsDialog(file);
    }

    @Override
    public void onFolderClick(FolderEntity folder) {
    }

    @Override
    public void onFileClick(FileEntity file) {
        showFileOptionsDialog(file);
    }

    @Override
    public void onOptionsClick(Object item, View view) {
        if (item instanceof FileEntity) {
            showFileOptionsDialog((FileEntity) item);
        }
    }

    private void showFileOptionsDialog(FileEntity file) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        String[] options = new String[]{
                getString(R.string.action_download),
                file.isFavorite() ? "Remove Favorite" : "Add Favorite",
                "Delete File"
        };

        builder.setTitle(file.getName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        downloadFile(file);
                    } else if (which == 1) {
                        viewModel.toggleFavorite(file);
                        Toast.makeText(requireContext(), "Favorite updated", Toast.LENGTH_SHORT).show();
                    } else if (which == 2) {
                        viewModel.deleteFile(file);
                        Toast.makeText(requireContext(), "Moved to Trash", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void downloadFile(FileEntity file) {
        Toast.makeText(requireContext(), R.string.download_started, Toast.LENGTH_SHORT).show();

        FileService.downloadCloudFile(requireContext(), file, new FileService.DownloadListener() {
            @Override
            public void onProgress(int percentage, long bytesDownloaded, long totalBytes) {
            }

            @Override
            public void onComplete(File downloadedFile) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), getString(R.string.download_completed) + ": " + downloadedFile.getName(), Toast.LENGTH_LONG).show()
                    );
                }
            }

            @Override
            public void onError(Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), getString(R.string.download_failed) + ": " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}