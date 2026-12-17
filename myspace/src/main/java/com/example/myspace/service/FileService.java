package com.example.myspace.service;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import com.example.myspace.MainActivity;
import com.example.myspace.data.database.AppDatabase;
import com.example.myspace.data.entity.FileEntity;
import com.example.myspace.util.FileUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileService {

    private static final ExecutorService importExecutor = Executors.newSingleThreadExecutor();

    public interface ProgressListener {
        void onProgress(String fileName, int percentage, long bytesCopied, long totalBytes);
        void onComplete(FileEntity fileEntity);
        void onError(Exception e);
    }

    public interface BatchProgressListener {
        void onBatchProgress(String currentFileName, int currentFileIndex, int totalFiles, int overallPercentage, long totalBytesCopied, long totalBatchBytes);
        void onBatchComplete(int totalFilesCount);
        void onError(Exception e);
    }

    public interface DownloadListener {
        void onProgress(int percentage, long bytesDownloaded, long totalBytes);
        void onComplete(File downloadedFile);
        void onError(Exception e);
    }

    public static void importBatchFromUris(Context context, List<Uri> sourceUris, Long targetFolderId, BatchProgressListener listener) {
        if (context == null || sourceUris == null || sourceUris.isEmpty()) return;
        final Context appContext = context.getApplicationContext();
        MainActivity.isUploadingActive = true;

        importExecutor.execute(() -> {
            try {
                ContentResolver resolver = appContext.getContentResolver();
                String activeUserId = AuthManager.getInstance().getActiveUserEmail(appContext);
                AppDatabase db = AppDatabase.getInstance(appContext);

                int totalFiles = sourceUris.size();
                long accumulatedBytes = 0;
                long lastNotifyTime = System.currentTimeMillis();

                List<FileEntity> batchEntities = new ArrayList<>();

                for (int i = 0; i < totalFiles; i++) {
                    Uri sourceUri = sourceUris.get(i);

                    try {
                        resolver.takePersistableUriPermission(sourceUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {
                    }

                    String fileName = getFileName(resolver, sourceUri);
                    long fileSize = getFileSize(resolver, sourceUri);
                    String mimeType = resolver.getType(sourceUri);

                    String localThumbPath = generateLocalThumbnail(appContext, resolver, sourceUri, fileName, mimeType);

                    accumulatedBytes += fileSize;

                    FileEntity entity = new FileEntity(
                            activeUserId,
                            fileName,
                            localThumbPath,
                            sourceUri.toString(),
                            mimeType != null ? mimeType : "application/octet-stream",
                            FileUtils.getFileExtension(fileName),
                            fileSize,
                            targetFolderId,
                            System.currentTimeMillis(),
                            System.currentTimeMillis(),
                            false,
                            false,
                            "CLOUD",
                            true,
                            "https://cloud.myspace.com/v1/files/" + fileName,
                            "SYNCED"
                    );
                    entity.setEncrypted(false);
                    batchEntities.add(entity);

                    if (batchEntities.size() >= 50) {
                        db.fileDao().insertFiles(new ArrayList<>(batchEntities));
                        batchEntities.clear();
                    }

                    long currentTime = System.currentTimeMillis();
                    if (currentTime - lastNotifyTime > 80 || i == totalFiles - 1) {
                        lastNotifyTime = currentTime;
                        int percentage = (int) (((i + 1) * 100.0) / totalFiles);
                        notifyBatchProgress(listener, fileName, i + 1, totalFiles, percentage, accumulatedBytes, accumulatedBytes);
                    }
                }

                if (!batchEntities.isEmpty()) {
                    db.fileDao().insertFiles(batchEntities);
                }

                MainActivity.isUploadingActive = false;
                if (listener != null) {
                    notifyBatchComplete(listener, totalFiles);
                }

            } catch (Throwable t) {
                MainActivity.isUploadingActive = false;
                if (listener != null) {
                    notifyBatchError(listener, new Exception(t.getMessage() != null ? t.getMessage() : "Batch upload failed"));
                }
            }
        });
    }

    private static String generateLocalThumbnail(Context context, ContentResolver resolver, Uri sourceUri, String fileName, String mimeType) {
        try {
            if (mimeType != null && (mimeType.startsWith("image") || mimeType.startsWith("video"))) {
                File thumbDir = new File(context.getFilesDir(), "thumbs");
                if (!thumbDir.exists()) thumbDir.mkdirs();

                File thumbFile = new File(thumbDir, "thumb_" + System.currentTimeMillis() + "_" + fileName + ".jpg");

                try (InputStream inputStream = resolver.openInputStream(sourceUri)) {
                    if (inputStream != null) {
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inJustDecodeBounds = true;
                        BitmapFactory.decodeStream(inputStream, null, opts);
                        inputStream.close();

                        InputStream inputStream2 = resolver.openInputStream(sourceUri);
                        opts.inJustDecodeBounds = false;
                        opts.inSampleSize = calculateInSampleSize(opts, 300, 300);
                        Bitmap bitmap = BitmapFactory.decodeStream(inputStream2, null, opts);
                        if (inputStream2 != null) inputStream2.close();

                        if (bitmap != null) {
                            try (FileOutputStream fos = new FileOutputStream(thumbFile)) {
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                                fos.flush();
                            }
                            return thumbFile.getAbsolutePath();
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    public static void importFileFromUri(Context context, Uri sourceUri, Long targetFolderId, ProgressListener listener) {
        if (context == null || sourceUri == null) return;
        final Context appContext = context.getApplicationContext();
        MainActivity.isUploadingActive = true;

        importExecutor.execute(() -> {
            try {
                ContentResolver resolver = appContext.getContentResolver();
                try {
                    resolver.takePersistableUriPermission(sourceUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }

                String fileName = getFileName(resolver, sourceUri);
                long fileSize = getFileSize(resolver, sourceUri);
                String mimeType = resolver.getType(sourceUri);
                String activeUserId = AuthManager.getInstance().getActiveUserEmail(appContext);

                String localThumbPath = generateLocalThumbnail(appContext, resolver, sourceUri, fileName, mimeType);

                long bytesCopied = 0;
                long lastNotifyTime = 0;

                try (InputStream in = resolver.openInputStream(sourceUri)) {
                    if (in != null) {
                        byte[] buffer = new byte[65536];
                        int bytesRead;

                        while ((bytesRead = in.read(buffer)) != -1) {
                            bytesCopied += bytesRead;

                            long currentTime = System.currentTimeMillis();
                            if (currentTime - lastNotifyTime > 200) {
                                lastNotifyTime = currentTime;
                                int percentage = fileSize > 0 ? (int) ((bytesCopied * 100) / fileSize) : 50;
                                notifyProgress(listener, fileName, percentage, bytesCopied, fileSize);
                            }
                        }
                    }
                }

                long actualSize = fileSize > 0 ? fileSize : bytesCopied;

                AppDatabase db = AppDatabase.getInstance(appContext);
                FileEntity existing = db.fileDao().findFileByNameAndSize(activeUserId, fileName, actualSize);

                FileEntity entity;
                if (existing != null) {
                    existing.setPath(localThumbPath);
                    existing.setUri(sourceUri.toString());
                    existing.setModifiedAt(System.currentTimeMillis());
                    existing.setDeleted(false);
                    existing.setFolderId(targetFolderId);
                    db.fileDao().updateFile(existing);
                    entity = existing;
                } else {
                    entity = new FileEntity(
                            activeUserId,
                            fileName,
                            localThumbPath,
                            sourceUri.toString(),
                            mimeType != null ? mimeType : "application/octet-stream",
                            FileUtils.getFileExtension(fileName),
                            actualSize,
                            targetFolderId,
                            System.currentTimeMillis(),
                            System.currentTimeMillis(),
                            false,
                            false,
                            "CLOUD",
                            true,
                            "https://cloud.myspace.com/v1/files/" + fileName,
                            "SYNCED"
                    );
                    entity.setEncrypted(false);
                    db.fileDao().insertFile(entity);
                }

                MainActivity.isUploadingActive = false;
                if (listener != null) {
                    notifyComplete(listener, entity);
                }

            } catch (Throwable t) {
                MainActivity.isUploadingActive = false;
                if (listener != null) {
                    notifyError(listener, new Exception(t.getMessage() != null ? t.getMessage() : "Upload failed"));
                }
            }
        });
    }

    private static void notifyBatchProgress(BatchProgressListener listener, String currentFileName, int currentFileIndex, int totalFiles, int overallPercentage, long totalBytesCopied, long totalBatchBytes) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onBatchProgress(currentFileName, currentFileIndex, totalFiles, overallPercentage, totalBytesCopied, totalBatchBytes));
    }

    private static void notifyBatchComplete(BatchProgressListener listener, int totalFilesCount) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onBatchComplete(totalFilesCount));
    }

    private static void notifyBatchError(BatchProgressListener listener, Exception e) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onError(e));
    }

    private static void notifyProgress(ProgressListener listener, String fileName, int percentage, long bytesCopied, long totalBytes) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onProgress(fileName, percentage, bytesCopied, totalBytes));
    }

    private static void notifyComplete(ProgressListener listener, FileEntity entity) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onComplete(entity));
    }

    private static void notifyError(ProgressListener listener, Exception e) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onError(e));
    }

    public static void downloadCloudFile(Context context, FileEntity fileEntity, DownloadListener listener) {
        if (context == null || fileEntity == null) return;
        final Context appContext = context.getApplicationContext();

        importExecutor.execute(() -> {
            try {
                File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (downloadsDir == null || !downloadsDir.exists()) {
                    downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                }

                if (downloadsDir != null && !downloadsDir.exists()) {
                    downloadsDir.mkdirs();
                }

                File targetFile = new File(downloadsDir, fileEntity.getName());
                if (targetFile.exists()) {
                    targetFile = new File(downloadsDir, System.currentTimeMillis() + "_" + fileEntity.getName());
                }

                InputStream in = null;
                File sourceFile = new File(fileEntity.getPath());

                if (sourceFile.exists()) {
                    in = new FileInputStream(sourceFile);
                } else {
                    Uri uri = Uri.parse(fileEntity.getUri());
                    if (uri != null && uri.getScheme() != null) {
                        in = appContext.getContentResolver().openInputStream(uri);
                    }
                }

                if (in == null) {
                    if (listener != null) listener.onError(new Exception("File source unavailable"));
                    return;
                }

                try (InputStream input = in;
                     OutputStream out = new FileOutputStream(targetFile)) {

                    byte[] buffer = new byte[65536];
                    long bytesCopied = 0;
                    long totalBytes = fileEntity.getSize();
                    int bytesRead;

                    while ((bytesRead = input.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        bytesCopied += bytesRead;

                        if (bytesCopied % (2 * 1024 * 1024) == 0) {
                            out.flush();
                            Thread.yield();
                        }

                        if (totalBytes > 0 && listener != null) {
                            int percentage = (int) ((bytesCopied * 100) / totalBytes);
                            notifyProgress(listener, percentage, bytesCopied, totalBytes);
                        }
                    }
                    out.flush();
                }

                final File finalTargetFile = targetFile;
                if (listener != null) {
                    new Handler(Looper.getMainLooper()).post(() -> listener.onComplete(finalTargetFile));
                }

            } catch (Throwable t) {
                if (listener != null) {
                    new Handler(Looper.getMainLooper()).post(() -> listener.onError(new Exception(t.getMessage())));
                }
            }
        });
    }

    private static void notifyProgress(DownloadListener listener, int percentage, long bytesCopied, long totalBytes) {
        new Handler(Looper.getMainLooper()).post(() -> listener.onProgress(percentage, bytesCopied, totalBytes));
    }

    public static String getFileName(ContentResolver resolver, Uri uri) {
        String name = "imported_file";
        if (resolver == null || uri == null) return name;
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1) {
                    name = cursor.getString(nameIndex);
                }
            }
        } catch (Throwable ignored) {
        }
        return name;
    }

    public static long getFileSize(ContentResolver resolver, Uri uri) {
        long size = 0;
        if (resolver == null || uri == null) return size;
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1) {
                    size = cursor.getLong(sizeIndex);
                }
            }
        } catch (Throwable ignored) {
        }
        return size;
    }
}