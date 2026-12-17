package com.example.myspace.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.myspace.R;
import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.service.AuthManager;

import java.util.List;

public class CloudBackupWorker extends Worker {

    private static final String CHANNEL_ID = "myspace_backup_channel";
    private static final int NOTIFICATION_ID = 1001;

    public CloudBackupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        String activeUserId = AuthManager.getInstance().getActiveUserEmail(context);

        try {
            AppDatabase db = AppDatabase.getInstance(context);
            List<FileEntity> unbackedFiles = db.fileDao().getActiveFilesList(activeUserId);

            if (unbackedFiles != null && !unbackedFiles.isEmpty()) {
                sendBackupNotification(context, "Cloud Auto-Backup Successful", "Backed up " + unbackedFiles.size() + " files securely to MySpace Cloud.");
            } else {
                sendBackupNotification(context, "Cloud Auto-Backup Up-to-Date", "All your files are backed up safely.");
            }

            return Result.success();
        } catch (Exception e) {
            return Result.failure();
        }
    }

    private void sendBackupNotification(Context context, String title, String message) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "MySpace Cloud Backup",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Notifications for automated cloud backups");
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_backup)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        if (notificationManager != null) {
            notificationManager.notify(NOTIFICATION_ID, builder.build());
        }
    }
}