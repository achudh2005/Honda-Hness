package com.achudh.hnesscompanion.fuel;

import com.achudh.hnesscompanion.data.entity.FuelRecord;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FuelMileageCalculatorTest {

    @Test
    public void calculate_fullToFullWithIntermediatePartial_computesCorrectly() {
        FuelRecord f1 = rec(1, 10000L, 10000L, true);  // 1000.0 km, full
        FuelRecord f2 = rec(2, 11500L, 4000L, false);  // 1150.0 km, 4.0 L partial
        FuelRecord f3 = rec(3, 13600L, 5000L, true);   // 1360.0 km, 5.0 L full -> 360 km / 9.0 L = 40.0 km/l

        FuelMileageCalculator.Summary sum = FuelMileageCalculator.calculate(Arrays.asList(f1, f2, f3));
        assertEquals(1, sum.validMileages.size());
        assertEquals(40.0, sum.weightedKmPerLitre, 0.01);
        assertEquals(40.0, sum.meanKmPerLitre, 0.01);
    }

    @Test
    public void calculate_flagsImplausibleMileageAsCheckEntries() {
        FuelRecord f1 = rec(1, 10000L, 10000L, true);
        FuelRecord f2 = rec(2, 20000L, 1000L, true); // 1000 km / 1 L = 1000 km/l -> implausible

        FuelMileageCalculator.Summary sum = FuelMileageCalculator.calculate(Arrays.asList(f1, f2));
        assertTrue(sum.validMileages.isEmpty());
        assertTrue(sum.perRecord.get(2L).checkEntries);
        assertFalse(sum.perRecord.get(2L).valid);
    }

    private static FuelRecord rec(long id, long odoTenths, long litresMilli, boolean full) {
        FuelRecord r = new FuelRecord();
        r.id = id;
        r.odometerTenthsKm = odoTenths;
        r.litresMilli = litresMilli;
        r.isFullTank = full;
        return r;
    }
}
