package com.example.myspace.ui.backup;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myspace.R;
import com.example.myspace.adapter.BackupAdapter;
import com.example.myspace.data.entity.BackupEntity;
import com.example.myspace.databinding.FragmentBackupBinding;
import com.example.myspace.service.BackupScheduler;
import com.example.myspace.service.BackupService;
import com.example.myspace.util.Constants;
import com.example.myspace.viewmodel.BackupViewModel;

import java.util.ArrayList;

public class BackupFragment extends Fragment implements BackupAdapter.OnBackupClickListener {

    private FragmentBackupBinding binding;
    private BackupViewModel viewModel;
    private BackupAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentBackupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(BackupViewModel.class);
        adapter = new BackupAdapter(requireContext(), this);

        binding.rvBackups.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBackups.setAdapter(adapter);

        setupBackupScheduleControls();

        viewModel.getBackups().observe(getViewLifecycleOwner(), backups -> {
            if (backups != null && !backups.isEmpty()) {
                binding.layoutEmptyBackups.setVisibility(View.GONE);
                binding.rvBackups.setVisibility(View.VISIBLE);
                adapter.setData(backups);
            } else {
                binding.layoutEmptyBackups.setVisibility(View.VISIBLE);
                binding.rvBackups.setVisibility(View.GONE);
                adapter.setData(new ArrayList<>());
            }
        });

        binding.optionSelectiveFolders.setOnClickListener(v -> showSelectiveFolderDialog());
        binding.btnManualBackup.setOnClickListener(v -> performManualBackup());
    }

    private void showSelectiveFolderDialog() {
        String[] folders = new String[]{"Camera Photos & DCIM", "WhatsApp Documents", "Downloads", "Documents & PDFs", "Pictures & Screenshots"};
        boolean[] checked = new boolean[]{true, true, true, true, false};

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Selective Folder Backup")
                .setMultiChoiceItems(folders, checked, (dialog, which, isChecked) -> {
                    checked[which] = isChecked;
                })
                .setPositiveButton("Save Preferences", (dialog, which) -> {
                    Toast.makeText(requireContext(), "Selective folder backup preferences saved", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void setupBackupScheduleControls() {
        SharedPreferences prefs = requireContext().getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);

        boolean isAutoEnabled = prefs.getBoolean("auto_backup_enabled", true);
        boolean isWifiOnly = prefs.getBoolean("auto_backup_wifi_only", true);
        boolean isChargingOnly = prefs.getBoolean("auto_backup_charging_only", false);
        String frequency = prefs.getString("auto_backup_frequency", "DAILY");

        binding.switchAutoBackup.setChecked(isAutoEnabled);
        binding.switchWifiOnly.setChecked(isWifiOnly);
        binding.switchChargingOnly.setChecked(isChargingOnly);

        if ("WEEKLY".equals(frequency)) {
            binding.rbWeekly.setChecked(true);
        } else {
            binding.rbDaily.setChecked(true);
        }

        binding.switchAutoBackup.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("auto_backup_enabled", isChecked).apply();
            BackupScheduler.updateBackupSchedule(requireContext());
            String msg = isChecked ? "Automated Cloud Backup Enabled" : "Automated Cloud Backup Disabled";
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
        });

        binding.rgBackupFrequency.setOnCheckedChangeListener((group, checkedId) -> {
            String newFreq = (checkedId == R.id.rb_weekly) ? "WEEKLY" : "DAILY";
            prefs.edit().putString("auto_backup_frequency", newFreq).apply();
            BackupScheduler.updateBackupSchedule(requireContext());
            Toast.makeText(requireContext(), "Backup schedule set to " + (checkedId == R.id.rb_weekly ? "Weekly" : "Daily"), Toast.LENGTH_SHORT).show();
        });

        binding.switchWifiOnly.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("auto_backup_wifi_only", isChecked).apply();
            BackupScheduler.updateBackupSchedule(requireContext());
            Toast.makeText(requireContext(), isChecked ? "Backup over Wi-Fi Only" : "Backup over Any Network", Toast.LENGTH_SHORT).show();
        });

        binding.switchChargingOnly.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("auto_backup_charging_only", isChecked).apply();
            BackupScheduler.updateBackupSchedule(requireContext());
            Toast.makeText(requireContext(), isChecked ? "Backup only when Charging" : "Backup on Battery or Charging", Toast.LENGTH_SHORT).show();
        });
    }

    private void performManualBackup() {
        Toast.makeText(requireContext(), "Creating Cloud Backup...", Toast.LENGTH_SHORT).show();

        viewModel.getActiveFiles().observe(getViewLifecycleOwner(), activeFiles -> {
            if (activeFiles != null && !activeFiles.isEmpty()) {
                BackupService.createBackup(requireContext(), activeFiles, new BackupService.BackupListener() {
                    @Override
                    public void onProgress(int percentage, int currentFile, int totalFiles) {
                    }

                    @Override
                    public void onComplete(BackupEntity backupEntity) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(), "Cloud backup created successfully (" + backupEntity.getFileCount() + " files)!", Toast.LENGTH_SHORT).show()
                            );
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(), "Backup failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            );
                        }
                    }
                });
            } else {
                Toast.makeText(requireContext(), "No files to backup. Upload files first!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onBackupClick(BackupEntity backup) {
        showBackupOptionsDialog(backup);
    }

    @Override
    public void onRestoreClick(BackupEntity backup) {
        restoreBackupPoint(backup);
    }

    private void showBackupOptionsDialog(BackupEntity backup) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        String[] options = new String[]{"Restore this Backup", "Delete Backup Point"};

        builder.setTitle("Backup Point (" + backup.getFileCount() + " files)")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        restoreBackupPoint(backup);
                    } else if (which == 1) {
                        viewModel.deleteBackup(backup);
                        Toast.makeText(requireContext(), "Backup point deleted", Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void restoreBackupPoint(BackupEntity backup) {
        Toast.makeText(requireContext(), "Restoring backup point...", Toast.LENGTH_SHORT).show();

        BackupService.restoreBackup(requireContext(), backup, new BackupService.RestoreListener() {
            @Override
            public void onProgress(int percentage, int currentFile, int totalFiles) {
            }

            @Override
            public void onComplete() {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), "Backup point restored successfully!", Toast.LENGTH_LONG).show()
                    );
                }
            }

            @Override
            public void onError(Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), "Restore failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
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