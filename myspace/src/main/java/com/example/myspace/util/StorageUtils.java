package com.example.myspace.util;

import android.content.Context;
import android.os.Environment;
import android.os.StatFs;

import java.io.File;
import java.util.Locale;

public class StorageUtils {

    public static class StorageInfo {
        public long totalBytes;
        public long freeBytes;
        public long usedBytes;

        public StorageInfo(long totalBytes, long freeBytes) {
            this.totalBytes = totalBytes;
            this.freeBytes = freeBytes;
            this.usedBytes = totalBytes - freeBytes;
        }
    }

    public static StorageInfo getDeviceStorageInfo(Context context) {
        File path = Environment.getDataDirectory();
        StatFs stat = new StatFs(path.getPath());
        long blockSize = stat.getBlockSizeLong();
        long totalBlocks = stat.getBlockCountLong();
        long availableBlocks = stat.getAvailableBlocksLong();

        long totalBytes = totalBlocks * blockSize;
        long freeBytes = availableBlocks * blockSize;

        return new StorageInfo(totalBytes, freeBytes);
    }

    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format(Locale.getDefault(), "%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }
}