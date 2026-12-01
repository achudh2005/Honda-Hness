package com.achudh.hnesscompanion.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;

import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.repository.MaintenanceRepository;
import com.achudh.hnesscompanion.util.AppExecutors;

/**
 * Handles "Mark Done" and "Snooze 1 day" actions from maintenance notifications.
 */
public class ReminderActionReceiver extends BroadcastReceiver {

    public static final String ACTION_MARK_DONE = "com.achudh.hnesscompanion.maint.MARK_DONE";
    public static final String ACTION_SNOOZE = "com.achudh.hnesscompanion.maint.SNOOZE";
    public static final String EXTRA_REMINDER_ID = "reminder_id";
    public static final String EXTRA_NOTIF_ID = "notif_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        long reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L);
        int notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1);
        if (notifId > 0) {
            NotificationManagerCompat.from(context).cancel(notifId);
        }
        if (reminderId <= 0L) return;

        MaintenanceRepository repo = new MaintenanceRepository(context);
        if (ACTION_SNOOZE.equals(intent.getAction())) {
            repo.snoozeReminderOneDay(reminderId);
        } else if (ACTION_MARK_DONE.equals(intent.getAction())) {
            AppExecutors.getInstance().diskIO().execute(() -> {
                MotorcycleProfile p = AppDatabase.getInstance(context).motorcycleProfileDao().getProfileSync();
                long odo = p != null ? p.currentOdometerTenthsKm : 0L;
                repo.markReminderDone(reminderId, odo, 0L, "Marked done from notification", null);
            });
        }
    }
}
