package com.example.myspace.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class StoragePieChartView extends View {

    private Paint fillPaint;
    private Paint ringPaint;
    private RectF outerRect;
    private RectF innerRect;

    private long photosBytes = 0;
    private long videosBytes = 0;
    private long docsBytes = 0;
    private long otherBytes = 0;
    private long totalQuotaBytes = 1000L * 1024L * 1024L * 1024L; // 1.0 TB

    private final int COLOR_PHOTOS = Color.parseColor("#EC407A");  // Pink
    private final int COLOR_VIDEOS = Color.parseColor("#FFA726");  // Orange
    private final int COLOR_DOCS = Color.parseColor("#42A5F5");    // Blue
    private final int COLOR_OTHER = Color.parseColor("#66BB6A");   // Green
    private final int COLOR_FREE_RING = Color.parseColor("#33FFFFFF"); // Translucent Ring
    private final int COLOR_USED_RING = Color.parseColor("#64B5F6"); // Used Ring

    public StoragePieChartView(Context context) {
        super(context);
        init();
    }

    public StoragePieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setStyle(Paint.Style.FILL);

        ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringPaint.setStyle(Paint.Style.STROKE);

        outerRect = new RectF();
        innerRect = new RectF();
    }

    public void setStorageData(long photos, long videos, long docs, long other, long totalQuota) {
        this.photosBytes = photos;
        this.videosBytes = videos;
        this.docsBytes = docs;
        this.otherBytes = other;
        this.totalQuotaBytes = totalQuota > 0 ? totalQuota : 1L;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        int size = Math.min(width, height);
        int ringThickness = 12;
        int padding = ringThickness / 2 + 4;

        // 1. Outer Ring: Total 1.0 TB Quota (Used vs Free)
        outerRect.set(padding, padding, size - padding, size - padding);
        ringPaint.setStrokeWidth(ringThickness);

        long usedBytes = photosBytes + videosBytes + docsBytes + otherBytes;

        // Draw 1.0 TB Free Quota Ring (Background Track)
        ringPaint.setColor(COLOR_FREE_RING);
        canvas.drawArc(outerRect, 0, 360, false, ringPaint);

        // Draw Total Used Portion on 1.0 TB Quota Ring
        if (usedBytes > 0) {
            float quotaUsedAngle = (float) ((usedBytes * 360.0) / totalQuotaBytes);
            quotaUsedAngle = Math.max(quotaUsedAngle, 8f); // Minimum 8 degrees visible stroke
            ringPaint.setColor(COLOR_USED_RING);
            canvas.drawArc(outerRect, -90, quotaUsedAngle, false, ringPaint);
        }

        // 2. Inner Circle: Category Distribution (Photos vs Videos vs Docs vs Other)
        int innerPadding = padding + ringThickness + 6;
        innerRect.set(innerPadding, innerPadding, size - innerPadding, size - innerPadding);

        if (usedBytes <= 0) {
            fillPaint.setColor(COLOR_FREE_RING);
            canvas.drawArc(innerRect, 0, 360, true, fillPaint);
            return;
        }

        float photosAngle = (float) ((photosBytes * 360.0) / usedBytes);
        float videosAngle = (float) ((videosBytes * 360.0) / usedBytes);
        float docsAngle = (float) ((docsBytes * 360.0) / usedBytes);
        float otherAngle = (float) ((otherBytes * 360.0) / usedBytes);

        float currentAngle = -90f; // Start at top

        // Photos Slice (Pink)
        if (photosBytes > 0) {
            float sweep = Math.max(photosAngle, 10f);
            fillPaint.setColor(COLOR_PHOTOS);
            canvas.drawArc(innerRect, currentAngle, sweep, true, fillPaint);
            currentAngle += sweep;
        }

        // Videos Slice (Orange)
        if (videosBytes > 0) {
            float sweep = Math.max(videosAngle, 10f);
            fillPaint.setColor(COLOR_VIDEOS);
            canvas.drawArc(innerRect, currentAngle, sweep, true, fillPaint);
            currentAngle += sweep;
        }

        // Docs Slice (Blue)
        if (docsBytes > 0) {
            float sweep = Math.max(docsAngle, 10f);
            fillPaint.setColor(COLOR_DOCS);
            canvas.drawArc(innerRect, currentAngle, sweep, true, fillPaint);
            currentAngle += sweep;
        }

        // Other Slice (Green)
        if (otherBytes > 0) {
            float sweep = Math.max(otherAngle, 10f);
            fillPaint.setColor(COLOR_OTHER);
            canvas.drawArc(innerRect, currentAngle, sweep, true, fillPaint);
            currentAngle += sweep;
        }
    }
}