package com.achudh.hnesscompanion.service;

import com.achudh.hnesscompanion.util.GeoUtils;

/**
 * Filters GPS points to avoid jitter inflation and impossible speed spikes.
 */
public final class RidePointFilter {

    public static final float MAX_ACCURACY_METRES = 30.0f;
    public static final double MAX_PLAUSIBLE_SPEED_MPS = 55.6; // ~200 km/h
    public static final double MIN_MOVEMENT_METRES = 3.0;
    public static final float STATIONARY_SPEED_MPS = 0.5f;

    public static final class FilterResult {
        public final boolean accepted;
        public final long addedDistanceMetres;
        public final float sanitizedSpeedMps;

        public FilterResult(boolean accepted, long addedDistanceMetres, float sanitizedSpeedMps) {
            this.accepted = accepted;
            this.addedDistanceMetres = addedDistanceMetres;
            this.sanitizedSpeedMps = sanitizedSpeedMps;
        }
    }

    private RidePointFilter() {
    }

    public static FilterResult evaluate(double lat, double lng, float accuracyM, float reportedSpeedMps,
                                        boolean hasReportedSpeed, long timestampMs,
                                        boolean hasPreviousInSegment, double prevLat, double prevLng, long prevTsMs) {
        if (accuracyM > MAX_ACCURACY_METRES) {
            return new FilterResult(false, 0L, 0f);
        }
        if (!hasPreviousInSegment) {
            float speed = (hasReportedSpeed && reportedSpeedMps <= MAX_PLAUSIBLE_SPEED_MPS) ? reportedSpeedMps : 0f;
            return new FilterResult(true, 0L, speed);
        }

        double dist = GeoUtils.haversineMetres(prevLat, prevLng, lat, lng);
        long dtMs = Math.max(1L, timestampMs - prevTsMs);
        double impliedSpeed = dist / (dtMs / 1000.0);

        if (impliedSpeed > MAX_PLAUSIBLE_SPEED_MPS) {
            return new FilterResult(false, 0L, 0f);
        }
        if (dist < MIN_MOVEMENT_METRES && (!hasReportedSpeed || reportedSpeedMps < STATIONARY_SPEED_MPS)) {
            return new FilterResult(false, 0L, 0f);
        }

        float speed = hasReportedSpeed ? reportedSpeedMps : (float) impliedSpeed;
        if (speed > MAX_PLAUSIBLE_SPEED_MPS) {
            speed = (float) impliedSpeed;
        }
        return new FilterResult(true, Math.round(dist), Math.max(0f, speed));
    }
}
