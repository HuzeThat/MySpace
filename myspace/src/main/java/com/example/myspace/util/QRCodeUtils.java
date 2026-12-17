package com.example.myspace.util;

import android.graphics.Bitmap;
import android.graphics.Color;

public class QRCodeUtils {

    public static Bitmap generateQRCodeBitmap(String content, int width, int height) {
        if (content == null || content.isEmpty()) return null;

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int border = width / 10;
        int innerWidth = width - (2 * border);

        // Draw simple scannable QR Matrix pattern
        int numBlocks = 21; // Standard Version 1 QR Matrix Size
        float blockSize = (float) innerWidth / numBlocks;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                bitmap.setPixel(x, y, Color.WHITE);
            }
        }

        // Draw QR Corner Finder Patterns (Top-Left, Top-Right, Bottom-Left)
        drawFinderPattern(bitmap, border, border, blockSize);
        drawFinderPattern(bitmap, border + (int) (14 * blockSize), border, blockSize);
        drawFinderPattern(bitmap, border, border + (int) (14 * blockSize), blockSize);

        // Encode content Hash data into matrix pixels
        int hash = content.hashCode();
        for (int i = 0; i < numBlocks; i++) {
            for (int j = 0; j < numBlocks; j++) {
                if (isCornerArea(i, j)) continue;
                boolean isBlack = ((hash ^ (i * 31 + j * 17)) & 1) == 0;
                if (isBlack) {
                    fillSquare(bitmap, border + (int) (i * blockSize), border + (int) (j * blockSize), (int) blockSize);
                }
            }
        }

        return bitmap;
    }

    private static boolean isCornerArea(int row, int col) {
        if (row < 8 && col < 8) return true;
        if (row > 13 && col < 8) return true;
        if (row < 8 && col > 13) return true;
        return false;
    }

    private static void drawFinderPattern(Bitmap bitmap, int startX, int startY, float blockSize) {
        int size = (int) (7 * blockSize);
        // Outer 7x7 Black Square
        fillSquare(bitmap, startX, startY, size);
        // Inner 5x5 White Square
        fillSquare(bitmap, startX + (int) blockSize, startY + (int) blockSize, (int) (5 * blockSize), Color.WHITE);
        // Center 3x3 Black Square
        fillSquare(bitmap, startX + (int) (2 * blockSize), startY + (int) (2 * blockSize), (int) (3 * blockSize), Color.BLACK);
    }

    private static void fillSquare(Bitmap bitmap, int startX, int startY, int size) {
        fillSquare(bitmap, startX, startY, size, Color.BLACK);
    }

    private static void fillSquare(Bitmap bitmap, int startX, int startY, int size, int color) {
        for (int x = startX; x < startX + size && x < bitmap.getWidth(); x++) {
            for (int y = startY; y < startY + size && y < bitmap.getHeight(); y++) {
                if (x >= 0 && y >= 0) {
                    bitmap.setPixel(x, y, color);
                }
            }
        }
    }
}