package com.achudh.hnesscompanion.analytics;

import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.data.entity.FuelRecord;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.fuel.FuelMileageCalculator;

import java.util.Calendar;
import java.util.List;

/**
 * Pure Java analytics aggregator for Module N (N1-N14).
 */
public final class AnalyticsCalculator {

    public static final class Report {
        public int totalRides;
        public long totalGpsDistanceMetres;
        public long avgRideDistanceMetres;
        public long longestRideMetres;
        public long avgRideDurationMillis;

        public long fuelExpensesPaise;
        public long maintenanceExpensesPaise;
        public long totalExpensesPaise;
        public double avgMileageKmPerLitre;

        public long thisMonthDistanceMetres;
        public long lastMonthDistanceMetres;
        public long thisMonthSpendPaise;
        public long lastMonthSpendPaise;
    }

    private AnalyticsCalculator() {
    }

    public static Report compute(List<RideHistory> completedRides,
                                 List<FuelRecord> ascFuel,
                                 List<ExpenseRecord> expenses,
                                 long nowMillis) {
        Report r = new Report();

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMillis);
        int currYear = cal.get(Calendar.YEAR);
        int currMonth = cal.get(Calendar.MONTH);
        cal.add(Calendar.MONTH, -1);
        int prevYear = cal.get(Calendar.YEAR);
        int prevMonth = cal.get(Calendar.MONTH);

        if (completedRides != null && !completedRides.isEmpty()) {
            long totalDur = 0L;
            for (RideHistory ride : completedRides) {
                if (!RideHistory.STATUS_COMPLETED.equals(ride.status)) continue;
                r.totalRides++;
                r.totalGpsDistanceMetres += ride.distanceMetres;
                totalDur += ride.durationMillis;
                if (ride.distanceMetres > r.longestRideMetres) {
                    r.longestRideMetres = ride.distanceMetres;
                }
                cal.setTimeInMillis(ride.startTimeMillis);
                int y = cal.get(Calendar.YEAR);
                int m = cal.get(Calendar.MONTH);
                if (y == currYear && m == currMonth) {
                    r.thisMonthDistanceMetres += ride.distanceMetres;
                } else if (y == prevYear && m == prevMonth) {
                    r.lastMonthDistanceMetres += ride.distanceMetres;
                }
            }
            if (r.totalRides > 0) {
                r.avgRideDistanceMetres = r.totalGpsDistanceMetres / r.totalRides;
                r.avgRideDurationMillis = totalDur / r.totalRides;
            }
        }

        if (expenses != null) {
            for (ExpenseRecord e : expenses) {
                r.totalExpensesPaise += e.amountPaise;
                if (ExpenseRecord.SOURCE_FUEL.equals(e.sourceType) || "Petrol".equals(e.category)) {
                    r.fuelExpensesPaise += e.amountPaise;
                } else if (ExpenseRecord.SOURCE_MAINTENANCE.equals(e.sourceType)
                        || "Service".equals(e.category) || "Engine oil".equals(e.category)) {
                    r.maintenanceExpensesPaise += e.amountPaise;
                }
                cal.setTimeInMillis(e.dateMillis);
                int y = cal.get(Calendar.YEAR);
                int m = cal.get(Calendar.MONTH);
                if (y == currYear && m == currMonth) {
                    r.thisMonthSpendPaise += e.amountPaise;
                } else if (y == prevYear && m == prevMonth) {
                    r.lastMonthSpendPaise += e.amountPaise;
                }
            }
        }

        FuelMileageCalculator.Summary fuelSum = FuelMileageCalculator.calculate(ascFuel);
        r.avgMileageKmPerLitre = fuelSum.weightedKmPerLitre;
        return r;
    }

    public static String formatPercentChange(long current, long previous) {
        if (previous <= 0L) {
            return current > 0L ? "+100% vs last month" : "0% vs last month";
        }
        double pct = ((current - previous) * 100.0) / previous;
        return String.format(java.util.Locale.getDefault(), "%+.1f%% vs last month", pct);
    }
}
