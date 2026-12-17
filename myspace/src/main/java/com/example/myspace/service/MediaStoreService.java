package com.example.myspace.service;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import com.example.myspace.data.entity.FileEntity;

import java.util.ArrayList;
import java.util.List;

public class MediaStoreService {

    public static List<FileEntity> loadDevicePhotos(Context context) {
        List<FileEntity> photos = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();
        String userId = AuthManager.getInstance().getActiveUserEmail(context);

        Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] projection = new String[]{
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.MIME_TYPE
        };

        try (Cursor cursor = resolver.query(uri, projection, null, null, MediaStore.Images.Media.DATE_MODIFIED + " DESC")) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);
                int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE);
                int dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED);
                int mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String name = cursor.getString(nameCol);
                    long size = cursor.getLong(sizeCol);
                    long dateModified = cursor.getLong(dateCol) * 1000;
                    String mimeType = cursor.getString(mimeCol);

                    Uri contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);

                    FileEntity entity = new FileEntity(
                            userId,
                            name != null ? name : "Photo_" + id,
                            contentUri.toString(),
                            contentUri.toString(),
                            mimeType != null ? mimeType : "image/jpeg",
                            "jpg",
                            size,
                            null,
                            dateModified,
                            dateModified,
                            false,
                            false,
                            "CLOUD",
                            true,
                            "https://cloud.myspace.com/v1/photos/" + id,
                            "SYNCED"
                    );
                    photos.add(entity);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return photos;
    }

    public static List<FileEntity> loadDeviceVideos(Context context) {
        List<FileEntity> videos = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();
        String userId = AuthManager.getInstance().getActiveUserEmail(context);

        Uri uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] projection = new String[]{
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.MIME_TYPE
        };

        try (Cursor cursor = resolver.query(uri, projection, null, null, MediaStore.Video.Media.DATE_MODIFIED + " DESC")) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
                int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
                int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE);
                int dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED);
                int mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String name = cursor.getString(nameCol);
                    long size = cursor.getLong(sizeCol);
                    long dateModified = cursor.getLong(dateCol) * 1000;
                    String mimeType = cursor.getString(mimeCol);

                    Uri contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id);

                    FileEntity entity = new FileEntity(
                            userId,
                            name != null ? name : "Video_" + id,
                            contentUri.toString(),
                            contentUri.toString(),
                            mimeType != null ? mimeType : "video/mp4",
                            "mp4",
                            size,
                            null,
                            dateModified,
                            dateModified,
                            false,
                            false,
                            "CLOUD",
                            true,
                            "https://cloud.myspace.com/v1/videos/" + id,
                            "SYNCED"
                    );
                    videos.add(entity);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return videos;
    }
}