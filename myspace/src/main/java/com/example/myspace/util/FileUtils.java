package com.example.myspace.util;

import android.webkit.MimeTypeMap;

import java.util.Locale;

public class FileUtils {

    public static String getFileCategory(String mimeType, String fileName) {
        if (mimeType != null) {
            if (mimeType.startsWith("image/")) {
                return Constants.CATEGORY_PHOTOS;
            } else if (mimeType.startsWith("video/")) {
                return Constants.CATEGORY_VIDEOS;
            } else if (mimeType.startsWith("audio/")) {
                return Constants.CATEGORY_AUDIO;
            } else if (mimeType.contains("pdf") || mimeType.contains("document") || mimeType.contains("text") || mimeType.contains("msword") || mimeType.contains("sheet") || mimeType.contains("presentation")) {
                return Constants.CATEGORY_DOCUMENTS;
            }
        }

        String extension = getFileExtension(fileName);
        if (extension != null) {
            extension = extension.toLowerCase(Locale.ROOT);
            if (extension.matches("jpg|jpeg|png|webp|gif|bmp|heic")) {
                return Constants.CATEGORY_PHOTOS;
            } else if (extension.matches("mp4|mkv|avi|mov|webm|3gp")) {
                return Constants.CATEGORY_VIDEOS;
            } else if (extension.matches("mp3|wav|ogg|aac|flac|m4a")) {
                return Constants.CATEGORY_AUDIO;
            } else if (extension.matches("pdf|doc|docx|xls|xlsx|ppt|pptx|txt|csv")) {
                return Constants.CATEGORY_DOCUMENTS;
            }
        }

        return Constants.CATEGORY_OTHER;
    }

    public static String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }

    public static String getMimeType(String url) {
        String type = null;
        String extension = MimeTypeMap.getFileExtensionFromUrl(url);
        if (extension != null) {
            type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.toLowerCase(Locale.ROOT));
        }
        return type;
    }
}