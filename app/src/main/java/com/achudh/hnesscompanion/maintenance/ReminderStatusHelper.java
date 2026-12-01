package com.achudh.hnesscompanion.maintenance;

import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;

import java.util.concurrent.TimeUnit;

/**
 * Evaluates whether a MaintenanceReminder is OK, DUE_SOON, or OVERDUE.
 */
public final class ReminderStatusHelper {

    public enum Status {
        OK, DUE_SOON, OVERDUE
    }

    public static final class Evaluation {
        public final Status status;
        public final String summary;

        public Evaluation(Status status, String summary) {
            this.status = status;
            this.summary = summary;
        }
    }

    private ReminderStatusHelper() {
    }

    public static Evaluation evaluate(MaintenanceReminder r, long currentOdoTenthsKm, long nowMillis) {
        if (r == null || !r.enabled) {
            return new Evaluation(Status.OK, "Disabled");
        }
        Status status = Status.OK;
        StringBuilder reason = new StringBuilder();

        if (r.nextDueDateMillis > 0L) {
            long diffMs = r.nextDueDateMillis - nowMillis;
            long diffDays = TimeUnit.MILLISECONDS.toDays(diffMs);
            if (diffMs < 0) {
                status = Status.OVERDUE;
                reason.append("Overdue by ").append(Math.max(1, Math.abs(diffDays))).append(" day(s)");
            } else if (diffDays <= r.leadDays) {
                status = Status.DUE_SOON;
                reason.append("Due in ").append(diffDays).append(" day(s)");
            }
        }

        if (r.nextDueOdometerTenthsKm > 0L && currentOdoTenthsKm > 0L) {
            long diffTenths = r.nextDueOdometerTenthsKm - currentOdoTenthsKm;
            long diffKm = Math.round(diffTenths / 10.0);
            if (diffTenths <= 0) {
                status = Status.OVERDUE;
                if (reason.length() > 0) reason.append(" · ");
                reason.append("Overdue by ").append(Math.abs(diffKm)).append(" km");
            } else if (diffKm <= r.leadKm) {
                if (status != Status.OVERDUE) status = Status.DUE_SOON;
                if (reason.length() > 0) reason.append(" · ");
                reason.append("Due in ").append(diffKm).append(" km");
            }
        }

        if (reason.length() == 0) {
            reason.append("On schedule");
        }
        return new Evaluation(status, reason.toString());
    }
}
