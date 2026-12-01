package com.achudh.hnesscompanion.analytics;

import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.data.entity.RideHistory;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class AnalyticsCalculatorTest {

    @Test
    public void compute_aggregatesCompletedRidesAndDeduplicatedExpenses() {
        long now = 1_700_000_000_000L;

        RideHistory r1 = new RideHistory();
        r1.status = RideHistory.STATUS_COMPLETED;
        r1.distanceMetres = 10_000L;
        r1.durationMillis = 600_000L;
        r1.startTimeMillis = now;

        RideHistory r2 = new RideHistory();
        r2.status = RideHistory.STATUS_DISCARDED;
        r2.distanceMetres = 50_000L;

        ExpenseRecord e1 = new ExpenseRecord();
        e1.sourceType = ExpenseRecord.SOURCE_FUEL;
        e1.category = "Petrol";
        e1.amountPaise = 50_000L;
        e1.dateMillis = now;

        ExpenseRecord e2 = new ExpenseRecord();
        e2.sourceType = ExpenseRecord.SOURCE_MAINTENANCE;
        e2.category = "Service";
        e2.amountPaise = 120_000L;
        e2.dateMillis = now;

        AnalyticsCalculator.Report rep = AnalyticsCalculator.compute(
                Arrays.asList(r1, r2), Collections.emptyList(), Arrays.asList(e1, e2), now);

        assertEquals(1, rep.totalRides);
        assertEquals(10_000L, rep.totalGpsDistanceMetres);
        assertEquals(50_000L, rep.fuelExpensesPaise);
        assertEquals(120_000L, rep.maintenanceExpensesPaise);
        assertEquals(170_000L, rep.totalExpensesPaise);
    }

    @Test
    public void formatPercentChange_handlesZeroPreviousSafely() {
        assertEquals("+100% vs last month", AnalyticsCalculator.formatPercentChange(500L, 0L));
        assertEquals("0% vs last month", AnalyticsCalculator.formatPercentChange(0L, 0L));
    }
}
