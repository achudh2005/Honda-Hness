package com.achudh.hnesscompanion.export;

import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.data.entity.TripPlan;
import com.achudh.hnesscompanion.data.entity.TripStop;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Generates valid CSV and GPX 1.1 exports for rides and trips.
 */
public final class RideExportHelper {

    private RideExportHelper() {
    }

    public static String buildPointsCsv(List<RideLocation> points) {
        StringBuilder sb = new StringBuilder();
        sb.append("timestamp_iso,latitude,longitude,altitude_m,speed_mps,accuracy_m,segment_index\n");
        SimpleDateFormat iso = isoFormat();
        if (points != null) {
            for (RideLocation p : points) {
                sb.append(escapeCsv(iso.format(new Date(p.timestampMillis)))).append(',')
                        .append(String.format(Locale.US, "%.6f", p.latitude)).append(',')
                        .append(String.format(Locale.US, "%.6f", p.longitude)).append(',')
                        .append(p.hasAltitude ? String.format(Locale.US, "%.1f", p.altitude) : "").append(',')
                        .append(String.format(Locale.US, "%.2f", p.speedMps)).append(',')
                        .append(String.format(Locale.US, "%.1f", p.accuracyMetres)).append(',')
                        .append(p.segmentIndex).append('\n');
            }
        }
        return sb.toString();
    }

    public static String buildRideGpx(RideHistory ride, List<RideLocation> points) {
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat iso = isoFormat();
        String title = (ride != null && !ride.name.isEmpty()) ? ride.name : "Honda H'ness Ride";

        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<gpx version=\"1.1\" creator=\"Honda Hness Companion\" ")
                .append("xmlns=\"http://www.topografix.com/GPX/1/1\">\n");
        sb.append("  <trk>\n");
        sb.append("    <name>").append(escapeXml(title)).append("</name>\n");

        if (points != null && !points.isEmpty()) {
            int currentSeg = -1;
            for (RideLocation p : points) {
                if (p.segmentIndex != currentSeg) {
                    if (currentSeg != -1) {
                        sb.append("    </trkseg>\n");
                    }
                    sb.append("    <trkseg>\n");
                    currentSeg = p.segmentIndex;
                }
                sb.append("      <trkpt lat=\"").append(String.format(Locale.US, "%.6f", p.latitude))
                        .append("\" lon=\"").append(String.format(Locale.US, "%.6f", p.longitude)).append("\">\n");
                if (p.hasAltitude) {
                    sb.append("        <ele>").append(String.format(Locale.US, "%.1f", p.altitude)).append("</ele>\n");
                }
                sb.append("        <time>").append(iso.format(new Date(p.timestampMillis))).append("</time>\n");
                sb.append("      </trkpt>\n");
            }
            sb.append("    </trkseg>\n");
        }
        sb.append("  </trk>\n");
        sb.append("</gpx>\n");
        return sb.toString();
    }

    public static String buildTripGpx(TripPlan trip, List<TripStop> stops) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<gpx version=\"1.1\" creator=\"Honda Hness Companion\" ")
                .append("xmlns=\"http://www.topografix.com/GPX/1/1\">\n");
        if (trip != null) {
            appendWpt(sb, trip.startLat, trip.startLng, trip.startName.isEmpty() ? "Start" : trip.startName);
            if (stops != null) {
                for (TripStop stop : stops) {
                    appendWpt(sb, stop.latitude, stop.longitude, stop.name);
                }
            }
            appendWpt(sb, trip.destLat, trip.destLng, trip.destName.isEmpty() ? "Destination" : trip.destName);
        }
        sb.append("</gpx>\n");
        return sb.toString();
    }

    private static void appendWpt(StringBuilder sb, double lat, double lng, String name) {
        if (lat == 0.0 && lng == 0.0) return;
        sb.append("  <wpt lat=\"").append(String.format(Locale.US, "%.6f", lat))
                .append("\" lon=\"").append(String.format(Locale.US, "%.6f", lng)).append("\">\n");
        sb.append("    <name>").append(escapeXml(name)).append("</name>\n");
        sb.append("  </wpt>\n");
    }

    public static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public static String escapeXml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static SimpleDateFormat isoFormat() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf;
    }
}
