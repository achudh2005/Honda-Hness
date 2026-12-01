package com.achudh.hnesscompanion.navigation;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java decoder for Google Encoded Polyline Format.
 */
public final class PolylineDecoder {

    public static final class LatLngPoint {
        public final double lat;
        public final double lng;

        public LatLngPoint(double lat, double lng) {
            this.lat = lat;
            this.lng = lng;
        }
    }

    private PolylineDecoder() {
    }

    public static List<LatLngPoint> decode(String encoded) {
        List<LatLngPoint> poly = new ArrayList<>();
        if (encoded == null || encoded.isEmpty()) {
            return poly;
        }
        int index = 0;
        int len = encoded.length();
        int lat = 0;
        int lng = 0;

        while (index < len) {
            int b;
            int shift = 0;
            int result = 0;
            do {
                if (index >= len) return poly;
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            do {
                if (index >= len) return poly;
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            poly.add(new LatLngPoint(lat / 1E5, lng / 1E5));
        }
        return poly;
    }
}
