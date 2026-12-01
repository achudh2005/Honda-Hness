package com.achudh.hnesscompanion.maintenance;

import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;

public class ReminderStatusHelperTest {

    @Test
    public void evaluate_detectsOverdueByDate() {
        MaintenanceReminder r = new MaintenanceReminder();
        r.enabled = true;
        r.leadDays = 7;
        long now = 100_000_000_000L;
        r.nextDueDateMillis = now - TimeUnit.DAYS.toMillis(2);

        ReminderStatusHelper.Evaluation ev = ReminderStatusHelper.evaluate(r, 0L, now);
        assertEquals(ReminderStatusHelper.Status.OVERDUE, ev.status);
    }

    @Test
    public void evaluate_detectsDueSoonByOdometer() {
        MaintenanceReminder r = new MaintenanceReminder();
        r.enabled = true;
        r.leadKm = 200;
        r.nextDueOdometerTenthsKm = 50000L; // 5000.0 km

        ReminderStatusHelper.Evaluation ev = ReminderStatusHelper.evaluate(r, 48500L, 1000L);
        assertEquals(ReminderStatusHelper.Status.DUE_SOON, ev.status);
    }
}
