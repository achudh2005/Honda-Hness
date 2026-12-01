package com.achudh.hnesscompanion.ui.rides;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.util.GeoUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight Canvas route polyline preview with start/end markers (works offline & without Maps key).
 */
public class RoutePreviewView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint startPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint endPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private List<RideLocation> simplified = new ArrayList<>();

    public RoutePreviewView(Context context) {
        this(context, null);
    }

    public RoutePreviewView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        linePaint.setColor(ContextCompat.getColor(context, R.color.honda_red_light));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(7f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        startPaint.setColor(ContextCompat.getColor(context, R.color.status_ok_light));
        startPaint.setStyle(Paint.Style.FILL);

        endPaint.setColor(ContextCompat.getColor(context, R.color.status_error_light));
        endPaint.setStyle(Paint.Style.FILL);
    }

    public void setPoints(List<RideLocation> rawPoints) {
        this.simplified = GeoUtils.simplifyDouglasPeucker(rawPoints, 0.00008);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (simplified == null || simplified.size() < 2) {
            return;
        }
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        for (RideLocation p : simplified) {
            if (p.latitude < minLat) minLat = p.latitude;
            if (p.latitude > maxLat) maxLat = p.latitude;
            if (p.longitude < minLng) minLng = p.longitude;
            if (p.longitude > maxLng) maxLng = p.longitude;
        }

        float pad = 32f;
        float w = Math.max(1f, getWidth() - 2 * pad);
        float h = Math.max(1f, getHeight() - 2 * pad);
        double dLat = Math.max(1e-5, maxLat - minLat);
        double dLng = Math.max(1e-5, maxLng - minLng);

        path.reset();
        float startX = 0, startY = 0, endX = 0, endY = 0;
        int prevSeg = simplified.get(0).segmentIndex;

        for (int i = 0; i < simplified.size(); i++) {
            RideLocation p = simplified.get(i);
            float x = pad + (float) ((p.longitude - minLng) / dLng) * w;
            float y = pad + h - (float) ((p.latitude - minLat) / dLat) * h;
            if (i == 0 || p.segmentIndex != prevSeg) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
            if (i == 0) {
                startX = x;
                startY = y;
            }
            endX = x;
            endY = y;
            prevSeg = p.segmentIndex;
        }

        canvas.drawPath(path, linePaint);
        canvas.drawCircle(startX, startY, 12f, startPaint);
        canvas.drawCircle(endX, endY, 12f, endPaint);
    }
}
