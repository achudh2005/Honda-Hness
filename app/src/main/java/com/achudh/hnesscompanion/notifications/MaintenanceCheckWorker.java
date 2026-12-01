package com.achudh.hnesscompanion.notifications;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.achudh.hnesscompanion.HnessApplication;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.maintenance.ReminderStatusHelper;
import com.achudh.hnesscompanion.ui.main.MainActivity;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Daily WorkManager job that checks due/overdue maintenance reminders.
 */
public class MaintenanceCheckWorker extends Worker {

    private static final String UNIQUE_WORK_NAME = "daily_maintenance_check";

    public MaintenanceCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        AppDatabase db = AppDatabase.getInstance(ctx);
        MotorcycleProfile profile = db.motorcycleProfileDao().getProfileSync();
        long odo = profile != null ? profile.currentOdometerTenthsKm : 0L;
        long now = System.currentTimeMillis();

        List<MaintenanceReminder> reminders = db.maintenanceDao().getAllRemindersSync();
        for (MaintenanceReminder r : reminders) {
            if (!r.enabled || r.snoozedUntilMillis > now) continue;
            ReminderStatusHelper.Evaluation eval = ReminderStatusHelper.evaluate(r, odo, now);
            if (eval.status == ReminderStatusHelper.Status.DUE_SOON
                    || eval.status == ReminderStatusHelper.Status.OVERDUE) {
                postReminderNotification(ctx, r, eval);
            }
        }
        return Result.success();
    }

    private static void postReminderNotification(Context ctx, MaintenanceReminder r,
                                                 ReminderStatusHelper.Evaluation eval) {
        int notifId = 5000 + (int) (r.id % 1000);
        Intent openIntent = new Intent(ctx, MainActivity.class);
        PendingIntent contentPi = PendingIntent.getActivity(ctx, notifId, openIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent doneIntent = new Intent(ctx, ReminderActionReceiver.class);
        doneIntent.setAction(ReminderActionReceiver.ACTION_MARK_DONE);
        doneIntent.putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, r.id);
        doneIntent.putExtra(ReminderActionReceiver.EXTRA_NOTIF_ID, notifId);
        PendingIntent donePi = PendingIntent.getBroadcast(
                ctx, notifId * 2, doneIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent snoozeIntent = new Intent(ctx, ReminderActionReceiver.class);
        snoozeIntent.setAction(ReminderActionReceiver.ACTION_SNOOZE);
        snoozeIntent.putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, r.id);
        snoozeIntent.putExtra(ReminderActionReceiver.EXTRA_NOTIF_ID, notifId);
        PendingIntent snoozePi = PendingIntent.getBroadcast(
                ctx, notifId * 2 + 1, snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, HnessApplication.CHANNEL_MAINTENANCE)
                .setSmallIcon(R.drawable.ic_motorcycle)
                .setContentTitle(r.title)
                .setContentText(eval.summary)
                .setContentIntent(contentPi)
                .setAutoCancel(true)
                .addAction(0, "Mark Done", donePi)
                .addAction(0, "Snooze 1 day", snoozePi);

        NotificationManagerCompat.from(ctx).notify(notifId, builder.build());
    }

    public static void scheduleDaily(Context context) {
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(
                MaintenanceCheckWorker.class, 24, TimeUnit.HOURS)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req);
    }

    public static void runNow(Context context) {
        WorkManager.getInstance(context).enqueue(new OneTimeWorkRequest.Builder(MaintenanceCheckWorker.class).build());
    }
}
