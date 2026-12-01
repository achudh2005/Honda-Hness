package com.achudh.hnesscompanion.util;

import com.achudh.hnesscompanion.data.entity.RideLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry helpers: Haversine distance and Douglas-Peucker polyline simplification.
 */
public final class GeoUtils {

    private static final double EARTH_RADIUS_M = 6371000.0;

    private GeoUtils() {
    }

    public static double haversineMetres(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_M * c;
    }

    /**
     * Simplifies a list of RideLocations using Douglas-Peucker with tolerance in degrees (~0.0001 ≈ 11m).
     */
    public static List<RideLocation> simplifyDouglasPeucker(List<RideLocation> points, double epsilonDeg) {
        if (points == null || points.size() <= 2) {
            return points != null ? points : new ArrayList<>();
        }
        boolean[] keep = new boolean[points.size()];
        keep[0] = true;
        keep[points.size() - 1] = true;
        douglasPeuckerStep(points, 0, points.size() - 1, epsilonDeg, keep);

        List<RideLocation> result = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            if (keep[i]) result.add(points.get(i));
        }
        return result;
    }

    private static void douglasPeuckerStep(List<RideLocation> pts, int start, int end,
                                           double epsilon, boolean[] keep) {
        if (end <= start + 1) return;
        double maxDist = 0;
        int index = -1;
        RideLocation a = pts.get(start);
        RideLocation b = pts.get(end);
        for (int i = start + 1; i < end; i++) {
            double d = perpendicularDistanceDeg(pts.get(i), a, b);
            if (d > maxDist) {
                maxDist = d;
                index = i;
            }
        }
        if (maxDist > epsilon && index != -1) {
            keep[index] = true;
            douglasPeuckerStep(pts, start, index, epsilon, keep);
            douglasPeuckerStep(pts, index, end, epsilon, keep);
        }
    }

    private static double perpendicularDistanceDeg(RideLocation p, RideLocation a, RideLocation b) {
        double dx = b.longitude - a.longitude;
        double dy = b.latitude - a.latitude;
        if (dx == 0 && dy == 0) {
            return Math.hypot(p.latitude - a.latitude, p.longitude - a.longitude);
        }
        double num = Math.abs(dy * p.longitude - dx * p.latitude + b.longitude * a.latitude - b.latitude * a.longitude);
        double den = Math.hypot(dx, dy);
        return num / den;
    }
}
