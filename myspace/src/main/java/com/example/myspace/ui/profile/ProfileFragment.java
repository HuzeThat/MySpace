package com.example.myspace.ui.profile;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.myspace.R;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.data.repository.FileRepository;
import com.example.myspace.databinding.FragmentProfileBinding;
import com.example.myspace.service.AuthManager;
import com.example.myspace.service.StorageCleanerService;
import com.example.myspace.ui.auth.AuthActivity;
import com.example.myspace.ui.viewer.DocumentViewerActivity;
import com.example.myspace.ui.viewer.MediaViewerActivity;
import com.example.myspace.util.Constants;
import com.example.myspace.util.StorageUtils;

import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private FileRepository fileRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fileRepository = new FileRepository(requireActivity().getApplication());

        setupProfileHeaderInfo();
        checkStorageCleanerBadge();

        SharedPreferences prefs = requireContext().getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        String activeEmail = AuthManager.getInstance().getActiveUserEmail(requireContext());
        String appLockPreferenceKey = Constants.PREF_KEY_APP_LOCK_ENABLED + "_" + activeEmail;
        boolean isLockEnabled = prefs.getBoolean(appLockPreferenceKey, false);
        binding.switchAppLock.setChecked(isLockEnabled);

        binding.switchAppLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(appLockPreferenceKey, isChecked).apply();
            String msg = isChecked ? "App Lock Enabled" : "App Lock Disabled";
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
        });

        binding.optionAiCleaner.setOnClickListener(v -> showAiCleanerDialog());
        binding.optionOfflineVault.setOnClickListener(v -> showOfflineVaultDialog());
        binding.optionFavorites.setOnClickListener(v -> showFavoritesDialog());
        binding.optionTrash.setOnClickListener(v -> showTrashDialog());
        binding.optionAbout.setOnClickListener(v -> showAboutDialog());
        binding.optionChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        binding.optionSignOut.setOnClickListener(v -> signOutUser());
    }

    @Override
    public void onResume() {
        super.onResume();
        setupProfileHeaderInfo();
        checkStorageCleanerBadge();
    }

    private void showOfflineVaultDialog() {
        fileRepository.getAllActiveFiles().observe(getViewLifecycleOwner(), allFiles -> {
            List<FileEntity> offlineList = new ArrayList<>();
            if (allFiles != null) {
                for (FileEntity f : allFiles) {
                    if (f.isOfflineAvailable()) {
                        offlineList.add(f);
                    }
                }
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("📴 Offline Vault (" + offlineList.size() + " files)");

            if (!offlineList.isEmpty()) {
                String[] items = new String[offlineList.size()];
                for (int i = 0; i < offlineList.size(); i++) {
                    items[i] = offlineList.get(i).getName() + " (" + StorageUtils.formatFileSize(offlineList.get(i).getSize()) + ")";
                }

                builder.setItems(items, (dialog, which) -> {
                    FileEntity selected = offlineList.get(which);
                    if (selected.getMimeType() != null && (selected.getMimeType().startsWith("image") || selected.getMimeType().startsWith("video"))) {
                        Intent intent = new Intent(requireContext(), MediaViewerActivity.class);
                        intent.putExtra("file_id", selected.getId());
                        startActivity(intent);
                    } else {
                        Intent intent = new Intent(requireContext(), DocumentViewerActivity.class);
                        intent.putExtra("file_id", selected.getId());
                        startActivity(intent);
                    }
                });
            } else {
                builder.setMessage("No files pinned for Offline Access yet. Tap 3-dots (⋮) on any file and select 'Mark Available Offline'!");
            }

            builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
            builder.show();
        });
    }

    private void showFavoritesDialog() {
        fileRepository.getFavoriteFiles().observe(getViewLifecycleOwner(), favList -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("⭐ Cloud Favorites (" + (favList != null ? favList.size() : 0) + " files)");

            if (favList != null && !favList.isEmpty()) {
                String[] items = new String[favList.size()];
                for (int i = 0; i < favList.size(); i++) {
                    items[i] = favList.get(i).getName() + " (" + StorageUtils.formatFileSize(favList.get(i).getSize()) + ")";
                }

                builder.setItems(items, (dialog, which) -> {
                    FileEntity selected = favList.get(which);
                    if (selected.getMimeType() != null && (selected.getMimeType().startsWith("image") || selected.getMimeType().startsWith("video"))) {
                        Intent intent = new Intent(requireContext(), MediaViewerActivity.class);
                        intent.putExtra("file_id", selected.getId());
                        startActivity(intent);
                    } else {
                        Intent intent = new Intent(requireContext(), DocumentViewerActivity.class);
                        intent.putExtra("file_id", selected.getId());
                        startActivity(intent);
                    }
                });
            } else {
                builder.setMessage("No favorite files yet. Tap 3-dots (⋮) on any file and select 'Add Favorite'!");
            }

            builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
            builder.show();
        });
    }

    private void checkStorageCleanerBadge() {
        StorageCleanerService.scanStorage(requireContext(), result -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (binding != null && binding.tvCleanerBadge != null) {
                        if (result.reclaimableBytes > 0) {
                            binding.tvCleanerBadge.setText("Reclaim " + StorageUtils.formatFileSize(result.reclaimableBytes) + " wasted space (" + result.duplicates.size() + " files)");
                            binding.tvCleanerBadge.setTextColor(requireContext().getColor(R.color.category_photos));
                        } else {
                            binding.tvCleanerBadge.setText("Cloud storage is clean & optimized");
                            binding.tvCleanerBadge.setTextColor(requireContext().getColor(R.color.text_secondary));
                        }
                    }
                });
            }
        });
    }

    private void showAiCleanerDialog() {
        Toast.makeText(requireContext(), "Scanning for duplicate files...", Toast.LENGTH_SHORT).show();

        StorageCleanerService.scanStorage(requireContext(), result -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
                    View dialogView = getLayoutInflater().inflate(R.layout.dialog_ai_cleaner, null);
                    builder.setView(dialogView);

                    AlertDialog dialog = builder.create();
                    if (dialog.getWindow() != null) {
                        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                    }

                    TextView tvReclaim = dialogView.findViewById(R.id.tv_reclaimable_space);
                    TextView tvSummary = dialogView.findViewById(R.id.tv_duplicate_summary);
                    View btnClean = dialogView.findViewById(R.id.btn_clean_duplicates_now);
                    View btnClose = dialogView.findViewById(R.id.btn_cancel_cleaner);

                    if (tvReclaim != null) tvReclaim.setText(StorageUtils.formatFileSize(result.reclaimableBytes) + " Reclaimable");
                    if (tvSummary != null) tvSummary.setText(result.duplicates.size() + " Duplicate Files Detected");

                    if (btnClose != null) {
                        btnClose.setOnClickListener(v -> dialog.dismiss());
                    }

                    if (btnClean != null) {
                        if (result.duplicates.isEmpty()) {
                            btnClean.setEnabled(false);
                        } else {
                            btnClean.setOnClickListener(v -> {
                                StorageCleanerService.cleanDuplicates(requireContext(), result.duplicates);
                                Toast.makeText(requireContext(), "Reclaimed " + StorageUtils.formatFileSize(result.reclaimableBytes) + " storage space!", Toast.LENGTH_LONG).show();
                                checkStorageCleanerBadge();
                                dialog.dismiss();
                            });
                        }
                    }

                    dialog.show();
                });
            }
        });
    }

    private void setupProfileHeaderInfo() {
        String activeEmail = AuthManager.getInstance().getActiveUserEmail(requireContext());
        if (binding != null && activeEmail != null && !activeEmail.isEmpty()) {
            binding.tvProfileEmail.setText(activeEmail);
            String name = activeEmail.contains("@") ? activeEmail.split("@")[0] : activeEmail;
            if (!name.isEmpty()) {
                name = name.substring(0, 1).toUpperCase() + name.substring(1);
            }
            binding.tvProfileName.setText(name);

            boolean hasCustomPassword = AuthManager.getInstance().hasCustomPassword(requireContext(), activeEmail);
            if (hasCustomPassword) {
                binding.tvCloudStatusBadge.setText("Unlimited Cloud Active");
                binding.tvCloudStatusBadge.setOnClickListener(null);
            } else {
                binding.tvCloudStatusBadge.setText("Create MySpace Account");
                binding.tvCloudStatusBadge.setOnClickListener(v -> showCreateAccountDialog(activeEmail));
            }
        }
    }

    private void showCreateAccountDialog(String email) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Create MySpace Account");
        builder.setMessage("Set a MySpace App Password for " + email);

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 24);

        final EditText etNewPassword = new EditText(requireContext());
        etNewPassword.setHint("Create Password (min 6 chars)");
        etNewPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etNewPassword);

        final EditText etConfirmPassword = new EditText(requireContext());
        etConfirmPassword.setHint("Confirm Password");
        etConfirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etConfirmPassword);

        builder.setView(layout);

        builder.setPositiveButton("Create Account", (dialog, which) -> {
            String pass = etNewPassword.getText().toString().trim();
            String confirm = etConfirmPassword.getText().toString().trim();

            if (pass.length() < 6) {
                Toast.makeText(requireContext(), "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!pass.equals(confirm)) {
                Toast.makeText(requireContext(), "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            AuthManager.getInstance().registerAccount(requireContext(), email, pass);
            Toast.makeText(requireContext(), "MySpace Account Created Successfully!", Toast.LENGTH_LONG).show();
            setupProfileHeaderInfo();
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Change Password");

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 24);

        final EditText etOldPassword = new EditText(requireContext());
        etOldPassword.setHint("Current Password");
        etOldPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etOldPassword);

        final EditText etNewPassword = new EditText(requireContext());
        etNewPassword.setHint("New Password (min 6 chars)");
        etNewPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etNewPassword);

        final EditText etConfirmPassword = new EditText(requireContext());
        etConfirmPassword.setHint("Confirm New Password");
        etConfirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(etConfirmPassword);

        builder.setView(layout);

        builder.setPositiveButton("Update", (dialog, which) -> {
            String oldPass = etOldPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();
            String confirmPass = etConfirmPassword.getText().toString().trim();

            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(requireContext(), "All fields are required", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPass.equals(confirmPass)) {
                Toast.makeText(requireContext(), "New passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            String result = AuthManager.getInstance().changePassword(requireContext(), oldPass, newPass);
            if (result == null) {
                Toast.makeText(requireContext(), "Password changed successfully!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(requireContext(), result, Toast.LENGTH_LONG).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void signOutUser() {
        AuthManager.getInstance().signOut(requireContext());
        Toast.makeText(requireContext(), "Signed Out", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    private void showTrashDialog() {
        fileRepository.getTrashFiles().observe(getViewLifecycleOwner(), trashList -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("30-Day Cloud Trash");

            if (trashList != null && !trashList.isEmpty()) {
                String[] items = new String[trashList.size()];
                for (int i = 0; i < trashList.size(); i++) {
                    items[i] = trashList.get(i).getName();
                }

                builder.setItems(items, (dialog, which) -> {
                    FileEntity selected = trashList.get(which);
                    showTrashItemOptions(selected);
                });

                builder.setPositiveButton("Empty Trash", (dialog, which) -> {
                    fileRepository.emptyTrash();
                    Toast.makeText(requireContext(), "Cloud Trash Emptied", Toast.LENGTH_SHORT).show();
                });
            } else {
                builder.setMessage("Cloud Trash is empty.");
            }

            builder.setNegativeButton("Close", (dialog, which) -> dialog.dismiss());
            builder.show();
        });
    }

    private void showTrashItemOptions(FileEntity file) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        String[] options = new String[]{"Restore File", "Delete Permanently"};

        builder.setTitle(file.getName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        file.setDeleted(false);
                        fileRepository.updateFile(file);
                        Toast.makeText(requireContext(), "Restored " + file.getName() + " from Trash!", Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        fileRepository.deleteFile(file);
                        Toast.makeText(requireContext(), "Permanently deleted " + file.getName(), Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showAboutDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("MySpace v1.0")
                .setMessage("Professional Android Cloud Storage & Backup App\n\nFeatures:\n• Unlimited Cloud Storage\n• AES-256 File Encryption\n• Offline Access\n• 30-Day Cloud Trash\n• WorkManager Auto-Backup\n• AI Duplicate Cleaner")
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}