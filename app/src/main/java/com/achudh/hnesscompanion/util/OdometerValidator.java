package com.achudh.hnesscompanion.util;

import java.util.Calendar;

/**
 * Pure validation helpers for Motorcycle Profile and Odometer readings.
 */
public final class OdometerValidator {

    private OdometerValidator() {
    }

    public static boolean isValidModelYear(int year) {
        int maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1;
        return year >= 1990 && year <= maxYear;
    }

    public static boolean isPurchaseDateValid(long purchaseDateMillis, long nowMillis) {
        if (purchaseDateMillis <= 0L) {
            return true; // Optional
        }
        return purchaseDateMillis <= nowMillis;
    }

    public static boolean isInsuranceDatesValid(long startMillis, long expiryMillis) {
        if (startMillis <= 0L || expiryMillis <= 0L) {
            return true;
        }
        return expiryMillis > startMillis;
    }

    public static long parseKmToTenths(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return -1L;
        }
        try {
            double km = Double.parseDouble(raw.trim());
            if (km < 0 || km > 999999.9) {
                return -1L;
            }
            return Math.round(km * 10.0);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    public static boolean requiresCorrectionConfirmation(long newTenths, long previousTenths) {
        return previousTenths > 0L && newTenths < previousTenths;
    }

    public static String maskRegistration(String reg, boolean mask) {
        if (reg == null || reg.trim().isEmpty()) {
            return "";
        }
        String trimmed = reg.trim();
        if (!mask || trimmed.length() <= 4) {
            return trimmed;
        }
        int keepTail = 4;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < trimmed.length() - keepTail; i++) {
            char c = trimmed.charAt(i);
            sb.append(Character.isWhitespace(c) ? c : '•');
        }
        sb.append(trimmed.substring(trimmed.length() - keepTail));
        return sb.toString();
    }
}
