package com.achudh.hnesscompanion.fuel;

import com.achudh.hnesscompanion.data.entity.FuelRecord;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reliable full-to-full fuel mileage calculator.
 * Input list must be sorted chronologically ascending (oldest first).
 */
public final class FuelMileageCalculator {

    public static final double MIN_PLAUSIBLE_KML = 10.0;
    public static final double MAX_PLAUSIBLE_KML = 80.0;

    public static final class SegmentResult {
        public final long fuelRecordId;
        public final double mileageKmPerLitre;
        public final boolean valid;
        public final boolean checkEntries;
        public final String reason;

        public SegmentResult(long fuelRecordId, double mileageKmPerLitre,
                             boolean valid, boolean checkEntries, String reason) {
            this.fuelRecordId = fuelRecordId;
            this.mileageKmPerLitre = mileageKmPerLitre;
            this.valid = valid;
            this.checkEntries = checkEntries;
            this.reason = reason;
        }
    }

    public static final class Summary {
        public final Map<Long, SegmentResult> perRecord = new HashMap<>();
        public final List<Double> validMileages = new ArrayList<>();
        public double meanKmPerLitre = 0.0;
        public double weightedKmPerLitre = 0.0;
        public double bestKmPerLitre = 0.0;
        public double worstKmPerLitre = 0.0;
        public long totalValidDistanceMetres = 0L;
        public long totalValidFuelMilli = 0L;
        public String unavailableReason = "Add 2 full-tank fills to see mileage";
    }

    private FuelMileageCalculator() {
    }

    public static Summary calculate(List<FuelRecord> ascRecords) {
        Summary summary = new Summary();
        if (ascRecords == null || ascRecords.isEmpty()) {
            return summary;
        }

        int lastFullIndex = -1;
        double sumKmL = 0.0;
        double best = 0.0;
        double worst = Double.MAX_VALUE;

        for (int i = 0; i < ascRecords.size(); i++) {
            FuelRecord curr = ascRecords.get(i);
            if (!curr.isFullTank) {
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, 0.0, false, false, "Partial fill (waiting for next full tank)"));
                continue;
            }
            if (curr.odometerTenthsKm <= 0L) {
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, 0.0, false, false, "Odometer missing"));
                summary.unavailableReason = "Odometer missing";
                continue;
            }
            if (lastFullIndex == -1) {
                lastFullIndex = i;
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, 0.0, false, false, "Need one more full-tank fill"));
                continue;
            }

            FuelRecord prevFull = ascRecords.get(lastFullIndex);
            if (prevFull.odometerTenthsKm <= 0L) {
                lastFullIndex = i;
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, 0.0, false, false, "Odometer missing on previous full fill"));
                continue;
            }

            // Sum all fuel strictly after prevFull up to and including curr
            long fuelMilliSum = 0L;
            boolean missingIntermediateOdo = false;
            for (int k = lastFullIndex + 1; k <= i; k++) {
                FuelRecord step = ascRecords.get(k);
                fuelMilliSum += Math.max(0L, step.litresMilli);
                if (step.odometerTenthsKm <= 0L) {
                    missingIntermediateOdo = true;
                }
            }

            if (missingIntermediateOdo) {
                lastFullIndex = i;
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, 0.0, false, false, "Odometer missing"));
                summary.unavailableReason = "Odometer missing";
                continue;
            }

            long distTenths = curr.odometerTenthsKm - prevFull.odometerTenthsKm;
            if (distTenths <= 0L || fuelMilliSum <= 0L) {
                lastFullIndex = i;
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, 0.0, false, true, "Check entries (odometer did not increase)"));
                continue;
            }

            double distKm = distTenths / 10.0;
            double litres = fuelMilliSum / 1000.0;
            double kml = distKm / litres;

            lastFullIndex = i;
            if (kml < MIN_PLAUSIBLE_KML || kml > MAX_PLAUSIBLE_KML) {
                summary.perRecord.put(curr.id, new SegmentResult(
                        curr.id, kml, false, true, "Check entries (mileage outside 10–80 km/l)"));
                continue;
            }

            summary.perRecord.put(curr.id, new SegmentResult(curr.id, kml, true, false, ""));
            summary.validMileages.add(kml);
            sumKmL += kml;
            if (kml > best) best = kml;
            if (kml < worst) worst = kml;
            summary.totalValidDistanceMetres += Math.round(distKm * 1000.0);
            summary.totalValidFuelMilli += fuelMilliSum;
        }

        if (!summary.validMileages.isEmpty()) {
            summary.meanKmPerLitre = sumKmL / summary.validMileages.size();
            summary.weightedKmPerLitre = (summary.totalValidDistanceMetres / 1000.0)
                    / (summary.totalValidFuelMilli / 1000.0);
            summary.bestKmPerLitre = best;
            summary.worstKmPerLitre = worst;
            summary.unavailableReason = "";
        }
        return summary;
    }
}
