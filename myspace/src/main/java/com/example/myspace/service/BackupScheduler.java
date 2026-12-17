package com.example.myspace.service;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.myspace.util.Constants;
import com.example.myspace.worker.CloudBackupWorker;

import java.util.concurrent.TimeUnit;

public class BackupScheduler {

    public static final String WORK_NAME = "myspace_automated_cloud_backup";

    public static void updateBackupSchedule(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        boolean isEnabled = prefs.getBoolean("auto_backup_enabled", true);
        boolean wifiOnly = prefs.getBoolean("auto_backup_wifi_only", true);
        boolean chargingOnly = prefs.getBoolean("auto_backup_charging_only", false);
        String scheduleFrequency = prefs.getString("auto_backup_frequency", "DAILY"); // "DAILY" or "WEEKLY"

        WorkManager workManager = WorkManager.getInstance(context);

        if (!isEnabled) {
            workManager.cancelUniqueWork(WORK_NAME);
            return;
        }

        Constraints.Builder constraintsBuilder = new Constraints.Builder()
                .setRequiredNetworkType(wifiOnly ? NetworkType.UNMETERED : NetworkType.CONNECTED);

        if (chargingOnly) {
            constraintsBuilder.setRequiresCharging(true);
        }

        long intervalHours = scheduleFrequency.equals("WEEKLY") ? 168 : 24; // 24 hours for daily, 168 hours for weekly

        PeriodicWorkRequest backupRequest = new PeriodicWorkRequest.Builder(
                CloudBackupWorker.class,
                intervalHours,
                TimeUnit.HOURS
        )
                .setConstraints(constraintsBuilder.build())
                .build();

        workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                backupRequest
        );
    }
}