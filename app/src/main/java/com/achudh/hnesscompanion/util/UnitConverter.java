package com.achudh.hnesscompanion.util;

import java.util.Locale;

/**
 * Converts base stored units (paise, metres, milliseconds, tenths of km) for display.
 */
public final class UnitConverter {

    public static final String DIST_KM = "km";
    public static final String DIST_MILES = "mi";

    private static final double METRES_PER_KM = 1000.0;
    private static final double METRES_PER_MILE = 1609.344;

    private UnitConverter() {
    }

    public static String formatCurrency(long paise, String symbol) {
        String safeSymbol = (symbol == null || symbol.isEmpty()) ? "₹" : symbol;
        boolean negative = paise < 0;
        long absPaise = Math.abs(paise);
        long major = absPaise / 100;
        long minor = absPaise % 100;
        String formatted = String.format(Locale.getDefault(), "%s%d.%02d", safeSymbol, major, minor);
        return negative ? "-" + formatted : formatted;
    }

    public static long rupeesToPaise(double rupees) {
        return Math.round(rupees * 100.0);
    }

    public static double metresToDisplayDistance(long metres, String distanceUnit) {
        if (DIST_MILES.equals(distanceUnit)) {
            return metres / METRES_PER_MILE;
        }
        return metres / METRES_PER_KM;
    }

    public static String formatDistance(long metres, String distanceUnit) {
        double value = metresToDisplayDistance(metres, distanceUnit);
        String label = DIST_MILES.equals(distanceUnit) ? "mi" : "km";
        return String.format(Locale.getDefault(), "%.2f %s", value, label);
    }

    public static String formatOdometerTenths(long tenthsKm, String distanceUnit) {
        double km = tenthsKm / 10.0;
        if (DIST_MILES.equals(distanceUnit)) {
            double miles = km * 0.621371;
            return String.format(Locale.getDefault(), "%.1f mi", miles);
        }
        return String.format(Locale.getDefault(), "%.1f km", km);
    }

    public static String formatDuration(long durationMillis) {
        long totalSeconds = Math.max(0L, durationMillis / 1000L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }
}
