package com.example.myspace.ui.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myspace.MainActivity;
import com.example.myspace.R;
import com.example.myspace.adapter.FileAdapter;
import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.entity.FolderEntity;
import com.example.myspace.data.repository.FileRepository;
import com.example.myspace.data.repository.FolderRepository;
import com.example.myspace.databinding.FragmentHomeBinding;
import com.example.myspace.service.AuthManager;
import com.example.myspace.service.CloudStorageService;
import com.example.myspace.service.FileService;
import com.example.myspace.util.StorageUtils;
import com.example.myspace.viewmodel.HomeViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment implements FileAdapter.OnItemClickListener {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private FolderRepository folderRepository;
    private FileRepository fileRepository;

    private ActivityResultLauncher<Intent> filePickerLauncher;
    private ActivityResultLauncher<Intent> folderPickerLauncher;

    private final List<String> notificationList = new ArrayList<>();
    private int unreadNotifications = 0;

    private long currentPhotosBytes = 0;
    private long currentVideosBytes = 0;
    private long currentDocsBytes = 0;
    private long currentOtherBytes = 0;

    private AlertDialog uploadProgressDialog;
    private TextView tvUploadFileName;
    private ProgressBar progressUploadBar;
    private TextView tvUploadBytes;
    private TextView tvUploadPercentage;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        folderRepository = new FolderRepository(requireActivity().getApplication());
        fileRepository = new FileRepository(requireActivity().getApplication());

        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    MainActivity.isSystemPickerActive = false;
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        if (data.getClipData() != null) {
                            ClipData clipData = data.getClipData();
                            List<Uri> uris = new ArrayList<>();
                            for (int i = 0; i < clipData.getItemCount(); i++) {
                                uris.add(clipData.getItemAt(i).getUri());
                            }
                            promptBatchFolderNameAndImport(uris);
                        } else if (data.getData() != null) {
                            List<Uri> singleList = new ArrayList<>();
                            singleList.add(data.getData());
                            promptBatchFolderNameAndImport(singleList);
                        }
                    }
                }
        );

        folderPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    MainActivity.isSystemPickerActive = false;
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                        Uri treeUri = result.getData().getData();
                        importEntireFolderFromDevice(treeUri);
                    }
                }
        );
    }

    private void showUploadProgressDialog(String initialFileName) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                if (tvUploadFileName != null) tvUploadFileName.setText(initialFileName);
                return;
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_upload_progress, null);
            builder.setView(dialogView);
            builder.setCancelable(false);

            uploadProgressDialog = builder.create();
            if (uploadProgressDialog.getWindow() != null) {
                uploadProgressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }

            tvUploadFileName = dialogView.findViewById(R.id.tv_upload_filename);
            progressUploadBar = dialogView.findViewById(R.id.progress_upload_bar);
            tvUploadBytes = dialogView.findViewById(R.id.tv_upload_bytes);
            tvUploadPercentage = dialogView.findViewById(R.id.tv_upload_percentage);

            if (tvUploadFileName != null) tvUploadFileName.setText(initialFileName);

            uploadProgressDialog.show();
        });
    }

    private void updateUploadProgress(String fileName, int percentage, long bytesCopied, long totalBytes) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (tvUploadFileName != null) tvUploadFileName.setText(fileName);
            if (progressUploadBar != null) progressUploadBar.setProgress(percentage);
            if (tvUploadPercentage != null) tvUploadPercentage.setText(percentage + "%");
            if (tvUploadBytes != null) tvUploadBytes.setText(StorageUtils.formatFileSize(bytesCopied) + " / " + StorageUtils.formatFileSize(totalBytes));
        });
    }

    private void dismissUploadProgressAndShowSuccess(String message) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                uploadProgressDialog.dismiss();
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Upload Successful!")
                    .setMessage(message + " successfully uploaded & protected in MySpace Cloud Vault!")
                    .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                    .show();

            addNotification(message + " uploaded to MySpace Cloud");
        });
    }

    private void showUploadOptionsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        String[] options = new String[]{
                "📄 Upload Files (Select One or Select All)",
                "📁 Upload Device Folders / Storage Tree"
        };

        builder.setTitle("Upload to MySpace Cloud")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openFilePicker("*/*");
                    } else if (which == 1) {
                        openFolderTreePicker();
                    }
                })
                .show();
    }

    private void openFolderTreePicker() {
        MainActivity.isSystemPickerActive = true;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        folderPickerLauncher.launch(intent);
    }

    private void importEntireFolderFromDevice(Uri treeUri) {
        // Show progress dialog IMMEDIATELY on click without any delay
        showUploadProgressDialog("Scanning device folder...");

        Executors.newSingleThreadExecutor().execute(() -> {
            DocumentFile rootDir = DocumentFile.fromTreeUri(requireContext(), treeUri);
            if (rootDir == null || !rootDir.exists()) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                            uploadProgressDialog.dismiss();
                        }
                        Toast.makeText(requireContext(), "Could not read selected folder", Toast.LENGTH_SHORT).show();
                    });
                }
                return;
            }

            String folderName = rootDir.getName() != null ? rootDir.getName() : "Imported_Folder";
            String activeUserId = AuthManager.getInstance().getActiveUserEmail(requireContext());

            FolderEntity folder = new FolderEntity(
                    activeUserId,
                    folderName,
                    null,
                    "",
                    System.currentTimeMillis()
            );

            AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
            long folderId = db.folderDao().insertFolder(folder);

            List<Uri> uris = new ArrayList<>();
            scanChildFilesRecursive(rootDir, uris);

            if (!uris.isEmpty()) {
                startBatchUploadProcess(uris, folderId, "Folder '" + folderName + "'");
            } else {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                            uploadProgressDialog.dismiss();
                        }
                        Toast.makeText(requireContext(), "Folder '" + folderName + "' created", Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void scanChildFilesRecursive(DocumentFile dir, List<Uri> uris) {
        if (dir == null || !dir.exists()) return;
        DocumentFile[] files = dir.listFiles();
        if (files != null) {
            for (DocumentFile file : files) {
                if (file.isFile() && file.getUri() != null) {
                    uris.add(file.getUri());
                } else if (file.isDirectory()) {
                    scanChildFilesRecursive(file, uris);
                }
            }
        }
    }

    private void promptBatchFolderNameAndImport(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;

        if (uris.size() == 1) {
            startBatchUploadProcess(uris, null, "File");
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Import Batch (" + uris.size() + " files)");

        final EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("Enter Name for this file group");
        input.setPadding(48, 24, 48, 24);
        builder.setView(input);

        builder.setPositiveButton("Import Under Name", (dialog, which) -> {
            String folderName = input.getText().toString().trim();
            if (folderName.isEmpty()) {
                folderName = "Import_" + System.currentTimeMillis();
            }

            String activeUserId = AuthManager.getInstance().getActiveUserEmail(requireContext());
            FolderEntity folder = new FolderEntity(
                    activeUserId,
                    folderName,
                    null,
                    "",
                    System.currentTimeMillis()
            );

            final String finalFolderName = folderName;
            folderRepository.insertFolderAndGetId(folder, newFolderId -> {
                startBatchUploadProcess(uris, newFolderId, "Group '" + finalFolderName + "'");
            });
        });

        builder.setNegativeButton("Direct Import", (dialog, which) -> {
            startBatchUploadProcess(uris, null, "Selected Files");
        });

        builder.show();
    }

    private void startBatchUploadProcess(List<Uri> uris, Long targetFolderId, String labelName) {
        if (getActivity() == null || uris == null || uris.isEmpty()) return;

        getActivity().runOnUiThread(() -> showUploadProgressDialog("Uploading " + uris.size() + " files..."));

        FileService.importBatchFromUris(requireContext(), uris, targetFolderId, new FileService.BatchProgressListener() {
            @Override
            public void onBatchProgress(String currentFileName, int currentFileIndex, int totalFiles, int overallPercentage, long totalBytesCopied, long totalBatchBytes) {
                String statusTitle = "Uploading (" + currentFileIndex + " of " + totalFiles + " files)\n" + currentFileName;
                updateUploadProgress(statusTitle, overallPercentage, totalBytesCopied, totalBatchBytes);
            }

            @Override
            public void onBatchComplete(int totalFilesCount) {
                dismissUploadProgressAndShowSuccess("All " + totalFilesCount + " files in " + labelName);
            }

            @Override
            public void onError(Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (uploadProgressDialog != null && uploadProgressDialog.isShowing()) {
                            uploadProgressDialog.dismiss();
                        }
                        Toast.makeText(requireContext(), "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void addNotification(String message) {
        notificationList.add(0, message);
        unreadNotifications++;
        if (binding != null) {
            binding.tvNotificationBadge.setText(String.valueOf(unreadNotifications));
            binding.tvNotificationBadge.setVisibility(View.VISIBLE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setupObservers();

        updateHeaderUserInfo();

        setupSwipeToRefresh();

        binding.ivSearch.setOnClickListener(v -> showSearchDialog());
        binding.ivNotifications.setOnClickListener(v -> showNotificationsDialog());

        binding.cardActionUploadFile.setOnClickListener(v -> showUploadOptionsDialog());
        binding.cardActionCreateFolder.setOnClickListener(v -> showCreateFolderDialog());

        binding.cardActionBackupNow.setOnClickListener(this::navigateToBackupPage);
    }

    private void setupSwipeToRefresh() {
        if (binding != null && binding.swipeRefreshHome != null) {
            binding.swipeRefreshHome.setColorSchemeResources(R.color.primary);
            binding.swipeRefreshHome.setOnRefreshListener(() -> {
                if (fileRepository != null) {
                    fileRepository.syncCloudCatalog();
                }
                Toast.makeText(requireContext(), "Refreshing MySpace Cloud Vault...", Toast.LENGTH_SHORT).show();
                binding.swipeRefreshHome.postDelayed(() -> {
                    if (binding != null && binding.swipeRefreshHome != null) {
                        binding.swipeRefreshHome.setRefreshing(false);
                        Toast.makeText(requireContext(), "Vault Refreshed!", Toast.LENGTH_SHORT).show();
                    }
                }, 1200);
            });
        }
    }

    private void navigateToBackupPage(View view) {
        try {
            NavController navController = Navigation.findNavController(view);
            navController.navigate(R.id.backupFragment);

            if (getActivity() != null) {
                BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_navigation);
                if (bottomNav != null) {
                    bottomNav.setSelectedItemId(R.id.backupFragment);
                }
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Opening Backup Page...", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateHeaderUserInfo() {
        if (binding != null) {
            binding.tvUserName.setText("Huze .S");
        }
    }

    private void showSearchDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Search Cloud Files");

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        final EditText searchInput = new EditText(requireContext());
        searchInput.setHint("Search by file name or type...");
        searchInput.setPadding(32, 24, 32, 24);
        layout.addView(searchInput);

        RecyclerView rvSearch = new RecyclerView(requireContext());
        rvSearch.setLayoutManager(new LinearLayoutManager(requireContext()));
        FileAdapter searchAdapter = new FileAdapter(requireContext(), this);
        rvSearch.setAdapter(searchAdapter);
        layout.addView(rvSearch);

        builder.setView(layout);
        AlertDialog dialog = builder.create();

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (!query.isEmpty()) {
                    viewModel.searchFiles(query).observe(getViewLifecycleOwner(), results -> {
                        searchAdapter.setData(new ArrayList<>(), results);
                    });
                } else {
                    searchAdapter.setData(new ArrayList<>(), new ArrayList<>());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        builder.setNegativeButton("Close", (d, which) -> d.dismiss());
        dialog.show();
    }

    private void showNotificationsDialog() {
        unreadNotifications = 0;
        if (binding != null) {
            binding.tvNotificationBadge.setVisibility(View.GONE);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Cloud Activity & Notifications");

        if (notificationList.isEmpty()) {
            notificationList.add("Welcome to MySpace Cloud! Your 1.0 TB vault is active.");
        }

        String[] items = notificationList.toArray(new String[0]);
        builder.setItems(items, null);
        builder.setPositiveButton("OK", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void showCreateFolderDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Create Cloud Folder");

        final EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("Folder Name");
        input.setPadding(48, 24, 48, 24);
        builder.setView(input);

        builder.setPositiveButton("Create", (dialog, which) -> {
            String folderName = input.getText().toString().trim();
            if (!folderName.isEmpty()) {
                String activeUserId = AuthManager.getInstance().getActiveUserEmail(requireContext());
                FolderEntity folder = new FolderEntity(
                        activeUserId,
                        folderName,
                        null,
                        "",
                        System.currentTimeMillis()
                );
                folderRepository.insertFolder(folder);
                Toast.makeText(requireContext(), "Cloud folder '" + folderName + "' created", Toast.LENGTH_SHORT).show();
                addNotification("Created Cloud Folder '" + folderName + "'");
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void setupObservers() {
        viewModel.getTotalCloudUsedSize().observe(getViewLifecycleOwner(), usedBytes -> {
            long used = usedBytes != null ? usedBytes : 0L;
            long totalQuota = CloudStorageService.DEFAULT_CLOUD_QUOTA_BYTES;

            int percentage = (int) ((used * 100.0) / totalQuota);
            binding.progressStorage.setProgress(percentage);

            updateChartData();
        });

        viewModel.getCloudPhotosSize().observe(getViewLifecycleOwner(), photosBytes -> {
            currentPhotosBytes = photosBytes != null ? photosBytes : 0L;
            binding.tvPhotosSize.setText(StorageUtils.formatFileSize(currentPhotosBytes));
            updateChartData();
        });

        viewModel.getCloudVideosSize().observe(getViewLifecycleOwner(), videosBytes -> {
            currentVideosBytes = videosBytes != null ? videosBytes : 0L;
            binding.tvVideosSize.setText(StorageUtils.formatFileSize(currentVideosBytes));
            updateChartData();
        });

        viewModel.getCloudDocsSize().observe(getViewLifecycleOwner(), docsBytes -> {
            currentDocsBytes = docsBytes != null ? docsBytes : 0L;
            binding.tvDocsSize.setText(StorageUtils.formatFileSize(currentDocsBytes));
            updateChartData();
        });

        viewModel.getCloudOtherSize().observe(getViewLifecycleOwner(), otherBytes -> {
            currentOtherBytes = otherBytes != null ? otherBytes : 0L;
            binding.tvOtherSize.setText(StorageUtils.formatFileSize(currentOtherBytes));
            updateChartData();
        });
    }

    private void updateChartData() {
        if (binding != null) {
            if (binding.viewPieChart != null) {
                binding.viewPieChart.setStorageData(currentPhotosBytes, currentVideosBytes, currentDocsBytes, currentOtherBytes, CloudStorageService.DEFAULT_CLOUD_QUOTA_BYTES);
            }
            if (binding.viewBarChart != null) {
                binding.viewBarChart.setBarData(currentPhotosBytes, currentVideosBytes, currentDocsBytes, currentOtherBytes);
            }
        }
    }

    private void openFilePicker(String mimeType) {
        MainActivity.isSystemPickerActive = true;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType(mimeType);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        filePickerLauncher.launch(intent);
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