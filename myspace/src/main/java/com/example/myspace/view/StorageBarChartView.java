package com.example.myspace.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class StorageBarChartView extends View {

    private Paint barPaint;
    private Paint bgBarPaint;
    private RectF rectF;

    private long photosBytes = 0;
    private long videosBytes = 0;
    private long docsBytes = 0;
    private long otherBytes = 0;

    private final int[] BAR_COLORS = new int[]{
            Color.parseColor("#EC407A"), // Pink (Photos)
            Color.parseColor("#FFA726"), // Orange (Videos)
            Color.parseColor("#42A5F5"), // Blue (Docs)
            Color.parseColor("#66BB6A")  // Green (Other)
    };

    public StorageBarChartView(Context context) {
        super(context);
        init();
    }

    public StorageBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setStyle(Paint.Style.FILL);

        bgBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgBarPaint.setStyle(Paint.Style.FILL);
        bgBarPaint.setColor(Color.parseColor("#40FFFFFF"));

        rectF = new RectF();
    }

    public void setBarData(long photos, long videos, long docs, long other) {
        this.photosBytes = photos;
        this.videosBytes = videos;
        this.docsBytes = docs;
        this.otherBytes = other;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        long[] values = new long[]{photosBytes, videosBytes, docsBytes, otherBytes};
        long maxVal = 0;
        for (long v : values) {
            if (v > maxVal) maxVal = v;
        }
        if (maxVal == 0) maxVal = 1;

        int barCount = 4;
        float spacing = 6f;
        float totalSpacing = spacing * (barCount + 1);
        float barWidth = (width - totalSpacing) / barCount;

        for (int i = 0; i < barCount; i++) {
            float left = spacing + i * (barWidth + spacing);
            float right = left + barWidth;
            float topBg = 0;
            float bottom = height;

            // Draw Background Track Bar
            rectF.set(left, topBg, right, bottom);
            canvas.drawRoundRect(rectF, 16, 16, bgBarPaint);

            // Calculate Fill Bar Height
            float fillRatio = values[i] > 0 ? (float) values[i] / (float) maxVal : 0f;
            if (values[i] > 0 && fillRatio < 0.25f) fillRatio = 0.25f; // Ensure minimum visible bar height for non-zero data
            float barHeight = height * fillRatio;
            float topBar = height - barHeight;

            if (values[i] > 0) {
                rectF.set(left, topBar, right, bottom);
                barPaint.setColor(BAR_COLORS[i]);
                canvas.drawRoundRect(rectF, 16, 16, barPaint);
            }
        }
    }
}