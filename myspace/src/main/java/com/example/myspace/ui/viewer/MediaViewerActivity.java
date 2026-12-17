package com.example.myspace.ui.viewer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.myspace.R;
import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.databinding.ActivityMediaViewerBinding;
import com.example.myspace.service.FileService;
import com.example.myspace.util.StorageUtils;

import java.io.File;

public class MediaViewerActivity extends AppCompatActivity {

    private ActivityMediaViewerBinding binding;
    private FileEntity currentFile;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMediaViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        long fileId = getIntent().getLongExtra("file_id", -1);
        if (fileId != -1) {
            new Thread(() -> {
                currentFile = AppDatabase.getInstance(getApplicationContext()).fileDao().getFileById(fileId);

                runOnUiThread(() -> {
                    if (currentFile != null) {
                        displayMedia(currentFile);
                    } else {
                        Toast.makeText(this, "Media file not found", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            }).start();
        } else {
            finish();
        }

        binding.btnCloseViewer.setOnClickListener(v -> finish());
        binding.btnDownloadMedia.setOnClickListener(v -> {
            if (currentFile != null) {
                Toast.makeText(this, "Downloading " + currentFile.getName() + "...", Toast.LENGTH_SHORT).show();
                FileService.downloadCloudFile(this, currentFile, null);
            }
        });
    }

    private void displayMedia(FileEntity file) {
        binding.tvMediaTitle.setText(file.getName());
        binding.tvMediaSubtitle.setText(StorageUtils.formatFileSize(file.getSize()) + " • " + (file.getMimeType() != null && file.getMimeType().contains("video") ? "Video" : "Photo"));

        if (file.getMimeType() != null && file.getMimeType().startsWith("video")) {
            binding.ivFullscreenImage.setVisibility(View.GONE);
            binding.layoutVideoContainer.setVisibility(View.VISIBLE);

            Uri videoUri = null;
            if (file.getUri() != null && !file.getUri().isEmpty()) {
                try {
                    videoUri = Uri.parse(file.getUri());
                    if (file.getUri().startsWith("content://")) {
                        getContentResolver().takePersistableUriPermission(
                                videoUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    }
                } catch (Exception ignored) {
                }
            }
            if (videoUri == null && file.getPath() != null && new File(file.getPath()).exists()) {
                videoUri = Uri.fromFile(new File(file.getPath()));
            }

            if (videoUri != null) {
                binding.videoViewFullscreen.setVideoURI(videoUri);
            }
            binding.btnPlayPauseVideo.setVisibility(View.VISIBLE);

            binding.btnPlayPauseVideo.setOnClickListener(v -> {
                if (binding.videoViewFullscreen.isPlaying()) {
                    binding.videoViewFullscreen.pause();
                    binding.btnPlayPauseVideo.setImageResource(R.drawable.ic_video);
                    binding.btnPlayPauseVideo.setVisibility(View.VISIBLE);
                } else {
                    binding.videoViewFullscreen.start();
                    binding.btnPlayPauseVideo.setVisibility(View.GONE);
                }
            });

            binding.videoViewFullscreen.setOnCompletionListener(mp -> {
                binding.btnPlayPauseVideo.setImageResource(R.drawable.ic_video);
                binding.btnPlayPauseVideo.setVisibility(View.VISIBLE);
            });

            binding.videoViewFullscreen.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(MediaViewerActivity.this, "Cannot play video preview", Toast.LENGTH_SHORT).show();
                return true;
            });

        } else {
            binding.layoutVideoContainer.setVisibility(View.GONE);
            binding.ivFullscreenImage.setVisibility(View.VISIBLE);

            Object imageSource = null;
            if (file.getUri() != null && !file.getUri().isEmpty()) {
                try {
                    imageSource = Uri.parse(file.getUri());
                    if (file.getUri().startsWith("content://")) {
                        getContentResolver().takePersistableUriPermission(
                                Uri.parse(file.getUri()),
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    }
                } catch (Exception ignored) {
                }
            }
            if (imageSource == null && file.getPath() != null && !file.getPath().isEmpty()) {
                File f = new File(file.getPath());
                if (f.exists()) {
                    imageSource = f;
                }
            }

            Glide.with(this)
                    .load(imageSource)
                    .placeholder(R.drawable.ic_photo)
                    .error(R.drawable.ic_photo)
                    .fallback(R.drawable.ic_photo)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(binding.ivFullscreenImage);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (binding != null && binding.videoViewFullscreen.isPlaying()) {
            binding.videoViewFullscreen.pause();
        }
    }
}