package com.example.myspace.ui.files;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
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
import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.entity.FolderEntity;
import com.example.myspace.databinding.FragmentFilesBinding;
import com.example.myspace.service.AuthManager;
import com.example.myspace.service.FileService;
import com.example.myspace.ui.viewer.DocumentViewerActivity;
import com.example.myspace.ui.viewer.MediaViewerActivity;
import com.example.myspace.util.QRCodeUtils;
import com.example.myspace.util.StorageUtils;
import com.example.myspace.viewmodel.FilesViewModel;
import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FilesFragment extends Fragment implements FileAdapter.OnItemClickListener, MediaAdapter.OnMediaClickListener {

    private FragmentFilesBinding binding;
    private FilesViewModel viewModel;
    private FileAdapter fileAdapter;
    private MediaAdapter mediaAdapter;

    private List<FolderEntity> currentFolders = new ArrayList<>();
    private List<FileEntity> currentFiles = new ArrayList<>();

    private int currentTab = 0; // 0: All Files, 1: Photos, 2: Videos, 3: Docs, 4: Audio, 5: Others

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentFilesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(FilesViewModel.class);
        fileAdapter = new FileAdapter(requireContext(), this);
        mediaAdapter = new MediaAdapter(requireContext(), this);

        setupTabs();

        viewModel.getCurrentFolderId().observe(getViewLifecycleOwner(), folderId -> {
            if (folderId != null) {
                binding.toolbarFiles.setNavigationIcon(R.drawable.ic_arrow_forward);
                binding.toolbarFiles.setNavigationOnClickListener(v -> viewModel.setCurrentFolderId(null));
            } else {
                binding.toolbarFiles.setNavigationIcon(null);
            }
            observeTabCategory(currentTab);
        });

        viewModel.getCurrentSortMode().observe(getViewLifecycleOwner(), sortMode -> observeTabCategory(currentTab));

        binding.btnSortFiles.setOnClickListener(v -> showSortDialog());
        binding.fabAddFolder.setOnClickListener(v -> showCreateFolderDialog());
    }

    private void showSortDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Sort Files & Folders");

        String[] sortOptions = new String[]{
                "Name (A to Z)",
                "Name (Z to A)",
                "Date (Newest First)",
                "Date (Oldest First)",
                "Size (Largest First)",
                "Size (Smallest First)"
        };

        builder.setItems(sortOptions, (dialog, which) -> {
            FilesViewModel.SortMode chosenMode = FilesViewModel.SortMode.DATE_NEWEST;
            if (which == 0) chosenMode = FilesViewModel.SortMode.NAME_ASC;
            else if (which == 1) chosenMode = FilesViewModel.SortMode.NAME_DESC;
            else if (which == 2) chosenMode = FilesViewModel.SortMode.DATE_NEWEST;
            else if (which == 3) chosenMode = FilesViewModel.SortMode.DATE_OLDEST;
            else if (which == 4) chosenMode = FilesViewModel.SortMode.SIZE_LARGEST;
            else if (which == 5) chosenMode = FilesViewModel.SortMode.SIZE_SMALLEST;

            viewModel.setSortMode(chosenMode);
            Toast.makeText(requireContext(), "Sorted by " + sortOptions[which], Toast.LENGTH_SHORT).show();
        });

        builder.show();
    }

    private void setupTabs() {
        binding.tabLayoutFiles.addTab(binding.tabLayoutFiles.newTab().setText("All Files"));
        binding.tabLayoutFiles.addTab(binding.tabLayoutFiles.newTab().setText("Photos"));
        binding.tabLayoutFiles.addTab(binding.tabLayoutFiles.newTab().setText("Videos"));
        binding.tabLayoutFiles.addTab(binding.tabLayoutFiles.newTab().setText("Docs"));
        binding.tabLayoutFiles.addTab(binding.tabLayoutFiles.newTab().setText("Audio"));
        binding.tabLayoutFiles.addTab(binding.tabLayoutFiles.newTab().setText("Others"));

        binding.tabLayoutFiles.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                observeTabCategory(currentTab);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void observeTabCategory(int position) {
        FilesViewModel.SortMode mode = viewModel.getCurrentSortMode().getValue();
        if (mode == null) mode = FilesViewModel.SortMode.DATE_NEWEST;

        final FilesViewModel.SortMode activeMode = mode;

        if (position == 0) {
            binding.rvFiles.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.rvFiles.setAdapter(fileAdapter);

            viewModel.getFolders().observe(getViewLifecycleOwner(), folders -> {
                currentFolders = folders;
                if (currentTab == 0) {
                    viewModel.sortFolders(currentFolders, activeMode);
                    viewModel.sortFiles(currentFiles, activeMode);
                    fileAdapter.setData(currentFolders, currentFiles);
                    updateEmptyState("No Files or Folders", "Tap the button below to create a folder or upload files.", R.drawable.ic_folder, R.color.primary);
                }
            });

            viewModel.getFiles().observe(getViewLifecycleOwner(), files -> {
                currentFiles = files;
                if (currentTab == 0) {
                    viewModel.sortFolders(currentFolders, activeMode);
                    viewModel.sortFiles(currentFiles, activeMode);
                    fileAdapter.setData(currentFolders, currentFiles);
                    updateEmptyState("No Files or Folders", "Tap the button below to create a folder or upload files.", R.drawable.ic_folder, R.color.primary);
                }
            });
        } else if (position == 1) {
            binding.rvFiles.setLayoutManager(new GridLayoutManager(requireContext(), 3));
            binding.rvFiles.setAdapter(mediaAdapter);

            viewModel.getCloudPhotos().observe(getViewLifecycleOwner(), photos -> {
                if (currentTab == 1) {
                    viewModel.sortFiles(photos, activeMode);
                    updateMediaUIList(photos, "No Uploaded Photos", "Uploaded cloud photos will appear here.", R.drawable.ic_photo, R.color.category_photos);
                }
            });
        } else if (position == 2) {
            binding.rvFiles.setLayoutManager(new GridLayoutManager(requireContext(), 3));
            binding.rvFiles.setAdapter(mediaAdapter);

            viewModel.getCloudVideos().observe(getViewLifecycleOwner(), videos -> {
                if (currentTab == 2) {
                    viewModel.sortFiles(videos, activeMode);
                    updateMediaUIList(videos, "No Uploaded Videos", "Uploaded cloud videos will appear here.", R.drawable.ic_video, R.color.category_videos);
                }
            });
        } else if (position == 3) {
            binding.rvFiles.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.rvFiles.setAdapter(fileAdapter);

            viewModel.getCloudDocuments().observe(getViewLifecycleOwner(), docs -> {
                if (currentTab == 3) {
                    viewModel.sortFiles(docs, activeMode);
                    updateFileUIList(docs, "No Uploaded Documents", "Uploaded cloud documents will appear here.", R.drawable.ic_file_doc, R.color.category_documents);
                }
            });
        } else if (position == 4) {
            binding.rvFiles.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.rvFiles.setAdapter(fileAdapter);

            viewModel.getCloudAudio().observe(getViewLifecycleOwner(), audio -> {
                if (currentTab == 4) {
                    viewModel.sortFiles(audio, activeMode);
                    updateFileUIList(audio, "No Uploaded Audio", "Uploaded cloud audio files will appear here.", R.drawable.ic_file_other, R.color.category_other);
                }
            });
        } else if (position == 5) {
            binding.rvFiles.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.rvFiles.setAdapter(fileAdapter);

            viewModel.getCloudOthers().observe(getViewLifecycleOwner(), others -> {
                if (currentTab == 5) {
                    viewModel.sortFiles(others, activeMode);
                    updateFileUIList(others, "No Uploaded Other Files", "Other uploaded cloud files will appear here.", R.drawable.ic_file_other, R.color.primary);
                }
            });
        }
    }

    private void updateEmptyState(String title, String desc, int iconRes, int iconColorRes) {
        boolean isEmpty = (currentFolders == null || currentFolders.isEmpty()) && (currentFiles == null || currentFiles.isEmpty());
        if (isEmpty) {
            showEmptyStateView(title, desc, iconRes, iconColorRes);
        } else {
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.rvFiles.setVisibility(View.VISIBLE);
        }
    }

    private void updateMediaUIList(List<FileEntity> files, String emptyTitle, String emptyDesc, int iconRes, int iconColorRes) {
        if (files != null && !files.isEmpty()) {
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.rvFiles.setVisibility(View.VISIBLE);
            mediaAdapter.setData(files);
        } else {
            showEmptyStateView(emptyTitle, emptyDesc, iconRes, iconColorRes);
        }
    }

    private void updateFileUIList(List<FileEntity> files, String emptyTitle, String emptyDesc, int iconRes, int iconColorRes) {
        if (files != null && !files.isEmpty()) {
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.rvFiles.setVisibility(View.VISIBLE);
            fileAdapter.setData(new ArrayList<>(), files);
        } else {
            showEmptyStateView(emptyTitle, emptyDesc, iconRes, iconColorRes);
        }
    }

    private void showEmptyStateView(String title, String desc, int iconRes, int iconColorRes) {
        binding.layoutEmpty.setVisibility(View.VISIBLE);
        binding.rvFiles.setVisibility(View.GONE);
        binding.tvEmptyTitle.setText(title);
        binding.tvEmptyDesc.setText(desc);
        binding.ivEmptyIcon.setImageResource(iconRes);
        binding.ivEmptyIcon.setColorFilter(requireContext().getColor(iconColorRes));
    }

    private void showCreateFolderDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle(R.string.action_create_folder);

        final EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("Folder Name");
        builder.setView(input);

        builder.setPositiveButton("Create", (dialog, which) -> {
            String folderName = input.getText().toString();
            if (!folderName.trim().isEmpty()) {
                viewModel.createFolder(folderName);
                Toast.makeText(requireContext(), "Folder created", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    @Override
    public void onFolderClick(FolderEntity folder) {
        viewModel.setCurrentFolderId(folder.getId());
    }

    @Override
    public void onFileClick(FileEntity file) {
        if (file.getMimeType() != null && (file.getMimeType().startsWith("image") || file.getMimeType().startsWith("video"))) {
            Intent intent = new Intent(requireContext(), MediaViewerActivity.class);
            intent.putExtra("file_id", file.getId());
            startActivity(intent);
        } else {
            Intent intent = new Intent(requireContext(), DocumentViewerActivity.class);
            intent.putExtra("file_id", file.getId());
            startActivity(intent);
        }
    }

    @Override
    public void onMediaClick(FileEntity file) {
        Intent intent = new Intent(requireContext(), MediaViewerActivity.class);
        intent.putExtra("file_id", file.getId());
        startActivity(intent);
    }

    @Override
    public void onOptionsClick(Object item, View view) {
        if (item instanceof FolderEntity) {
            showFolderOptionsDialog((FolderEntity) item);
        } else if (item instanceof FileEntity) {
            showFileOptionsDialog((FileEntity) item);
        }
    }

    private void showFolderOptionsDialog(FolderEntity folder) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        String[] options = new String[]{
                "Properties / Details",
                "Invite Collaborators (Family/Team)",
                "Share Folder (Link & QR)",
                "Download Folder",
                "Rename Folder",
                "Add to Favorites",
                "Delete Folder"
        };

        String title = folder.getName() + (folder.isShared() ? " 👥 [Shared]" : "");

        builder.setTitle(title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showFolderPropertiesDialog(folder);
                    } else if (which == 1) {
                        showInviteCollaboratorsDialog(folder);
                    } else if (which == 2) {
                        showShareLinkDialog(folder.getName(), "folder_" + folder.getId());
                    } else if (which == 3) {
                        downloadWholeFolder(folder);
                    } else if (which == 4) {
                        showRenameFolderDialog(folder);
                    } else if (which == 5) {
                        Toast.makeText(requireContext(), "Folder added to Favorites", Toast.LENGTH_SHORT).show();
                    } else if (which == 6) {
                        viewModel.deleteFolder(folder);
                        Toast.makeText(requireContext(), "Folder deleted", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showFolderPropertiesDialog(FolderEntity folder) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_properties, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        ImageView ivIcon = dialogView.findViewById(R.id.iv_prop_icon);
        TextView tvTitle = dialogView.findViewById(R.id.tv_prop_title);
        TextView tvNameVal = dialogView.findViewById(R.id.tv_prop_name_val);
        TextView tvTypeVal = dialogView.findViewById(R.id.tv_prop_type_val);
        TextView tvSizeVal = dialogView.findViewById(R.id.tv_prop_size_val);
        TextView tvLocationVal = dialogView.findViewById(R.id.tv_prop_location_val);
        TextView tvDateVal = dialogView.findViewById(R.id.tv_prop_date_val);
        View btnClose = dialogView.findViewById(R.id.btn_close_properties);

        if (ivIcon != null) ivIcon.setImageResource(R.drawable.ic_folder);
        if (tvTitle != null) tvTitle.setText("Folder Properties");
        if (tvNameVal != null) tvNameVal.setText(folder.getName());
        if (tvTypeVal != null) tvTypeVal.setText("Cloud Folder " + (folder.isShared() ? "(Shared)" : "(Private)"));
        if (tvLocationVal != null) tvLocationVal.setText("/MySpace/CloudVault/" + folder.getName());
        if (tvDateVal != null) tvDateVal.setText(new SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(new Date(folder.getCreatedAt())));

        if (tvSizeVal != null) tvSizeVal.setText("Calculating exact size...");

        // Calculate exact folder file size & file count from database in background
        new Thread(() -> {
            String activeUserId = AuthManager.getInstance().getActiveUserEmail(requireContext());
            List<FileEntity> folderFiles = AppDatabase.getInstance(requireContext().getApplicationContext())
                    .fileDao().getFilesByFolderSync(activeUserId, folder.getId());

            long exactBytes = 0;
            int exactCount = 0;
            if (folderFiles != null) {
                for (FileEntity f : folderFiles) {
                    exactBytes += f.getSize();
                    exactCount++;
                }
            }

            final long finalBytes = exactBytes;
            final int finalCount = exactCount;

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (tvSizeVal != null) {
                        tvSizeVal.setText(StorageUtils.formatFileSize(finalBytes) + " (" + finalCount + " Files)");
                    }
                });
            }
        }).start();

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.show();
    }

    private void showInviteCollaboratorsDialog(FolderEntity folder) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_invite_collaborator, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = dialogView.findViewById(R.id.tv_invite_folder_title);
        EditText etEmail = dialogView.findViewById(R.id.et_collaborator_email);
        View btnCancel = dialogView.findViewById(R.id.btn_cancel_invite);
        View btnSend = dialogView.findViewById(R.id.btn_send_invite);

        if (tvTitle != null) tvTitle.setText("Invite to '" + folder.getName() + "'");

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnSend != null) {
            btnSend.setOnClickListener(v -> {
                String email = etEmail != null ? etEmail.getText().toString().trim() : "";
                if (!email.isEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    folder.setShared(true);
                    folder.setCollaboratorsJson(folder.getCollaboratorsJson() + "," + email);
                    viewModel.updateFolder(folder);

                    Toast.makeText(requireContext(), "Invited " + email + " to shared folder!", Toast.LENGTH_LONG).show();
                    dialog.dismiss();
                } else {
                    Toast.makeText(requireContext(), "Please enter a valid email address", Toast.LENGTH_SHORT).show();
                }
            });
        }

        dialog.show();
    }

    private void showRenameFolderDialog(FolderEntity folder) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Rename Folder");

        final EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(folder.getName());
        input.setPadding(48, 24, 48, 24);
        builder.setView(input);

        builder.setPositiveButton("Rename", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                folder.setName(newName);
                viewModel.updateFolder(folder);
                Toast.makeText(requireContext(), "Folder renamed to " + newName, Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void downloadWholeFolder(FolderEntity folder) {
        Toast.makeText(requireContext(), "Downloading all files from " + folder.getName() + "...", Toast.LENGTH_SHORT).show();
        if (currentFiles != null && !currentFiles.isEmpty()) {
            for (FileEntity file : currentFiles) {
                FileService.downloadCloudFile(requireContext(), file, null);
            }
        }
    }

    private void showFileOptionsDialog(FileEntity file) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        String[] options = new String[]{
                "Properties / Details",
                "Open Viewer",
                "Share File (Link & QR)",
                getString(R.string.action_download),
                file.isOfflineAvailable() ? "Remove Offline Access" : "Mark Available Offline",
                file.isFavorite() ? "Remove Favorite" : "Add Favorite",
                "Delete File"
        };

        String title = file.getName() + (file.isEncrypted() ? " 🔐 [AES-256]" : "");

        builder.setTitle(title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showFilePropertiesDialog(file);
                    } else if (which == 1) {
                        onFileClick(file);
                    } else if (which == 2) {
                        showShareLinkDialog(file.getName(), "file_" + file.getId());
                    } else if (which == 3) {
                        downloadFile(file);
                    } else if (which == 4) {
                        file.setOfflineAvailable(!file.isOfflineAvailable());
                        viewModel.updateFile(file);
                        String msg = file.isOfflineAvailable() ? "Pinned for Offline Access!" : "Removed from Offline Cache";
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                    } else if (which == 5) {
                        viewModel.toggleFavorite(file);
                        Toast.makeText(requireContext(), "Favorite updated", Toast.LENGTH_SHORT).show();
                    } else if (which == 6) {
                        viewModel.deleteFile(file);
                        Toast.makeText(requireContext(), "Moved to Trash", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showFilePropertiesDialog(FileEntity file) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_properties, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        ImageView ivIcon = dialogView.findViewById(R.id.iv_prop_icon);
        TextView tvTitle = dialogView.findViewById(R.id.tv_prop_title);
        TextView tvNameVal = dialogView.findViewById(R.id.tv_prop_name_val);
        TextView tvTypeVal = dialogView.findViewById(R.id.tv_prop_type_val);
        TextView tvSizeVal = dialogView.findViewById(R.id.tv_prop_size_val);
        TextView tvLocationVal = dialogView.findViewById(R.id.tv_prop_location_val);
        TextView tvDateVal = dialogView.findViewById(R.id.tv_prop_date_val);
        View btnClose = dialogView.findViewById(R.id.btn_close_properties);

        if (ivIcon != null) {
            if (file.getMimeType() != null && file.getMimeType().startsWith("image")) {
                ivIcon.setImageResource(R.drawable.ic_photo);
            } else if (file.getMimeType() != null && file.getMimeType().startsWith("video")) {
                ivIcon.setImageResource(R.drawable.ic_video);
            } else {
                ivIcon.setImageResource(R.drawable.ic_file_doc);
            }
        }

        if (tvTitle != null) tvTitle.setText("File Properties");
        if (tvNameVal != null) tvNameVal.setText(file.getName());
        if (tvTypeVal != null) tvTypeVal.setText(file.getMimeType() != null ? file.getMimeType() : "application/octet-stream");
        if (tvSizeVal != null) tvSizeVal.setText(StorageUtils.formatFileSize(file.getSize()));

        String pathStr = file.getPath() != null && !file.getPath().isEmpty() ? file.getPath() : file.getUri();
        if (tvLocationVal != null) tvLocationVal.setText(pathStr);
        if (tvDateVal != null) tvDateVal.setText(new SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(new Date(file.getCreatedAt())));

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.show();
    }

    private void showShareLinkDialog(String name, String cleanKey) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_share_link, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = dialogView.findViewById(R.id.tv_share_file_title);
        ImageView ivQr = dialogView.findViewById(R.id.iv_share_qr_code);
        EditText etLink = dialogView.findViewById(R.id.et_generated_link);
        Spinner spinnerExp = dialogView.findViewById(R.id.spinner_expiration);
        View btnCopy = dialogView.findViewById(R.id.btn_copy_link);
        View btnShareApps = dialogView.findViewById(R.id.btn_share_via_apps);

        if (tvTitle != null) tvTitle.setText("Share " + name);

        String generatedUrl = "https://myspace.cloud/v1/share/" + Uri.encode(cleanKey);
        if (etLink != null) etLink.setText(generatedUrl);

        if (ivQr != null) {
            Bitmap qrBitmap = QRCodeUtils.generateQRCodeBitmap(generatedUrl, 400, 400);
            if (qrBitmap != null) {
                ivQr.setImageBitmap(qrBitmap);
            }
        }

        if (spinnerExp != null) {
            String[] expOptions = new String[]{"24 Hours (1 Day)", "1 Hour", "7 Days", "Never"};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, expOptions);
            spinnerExp.setAdapter(adapter);
        }

        if (btnCopy != null) {
            btnCopy.setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("MySpace Share Link", generatedUrl);
                if (clipboard != null) clipboard.setPrimaryClip(clip);
                Toast.makeText(requireContext(), "Share link copied to clipboard!", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnShareApps != null) {
            btnShareApps.setOnClickListener(v -> {
                Intent sendIntent = new Intent();
                sendIntent.setAction(Intent.ACTION_SEND);
                sendIntent.putExtra(Intent.EXTRA_TEXT, "Check out " + name + " on MySpace Cloud:\n" + generatedUrl);
                sendIntent.setType("text/plain");
                Intent shareIntent = Intent.createChooser(sendIntent, "Share " + name + " via");
                startActivity(shareIntent);
            });
        }

        dialog.show();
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