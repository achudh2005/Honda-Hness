package com.achudh.hnesscompanion;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.StrictMode;

import com.achudh.hnesscompanion.bluetooth.BluetoothStateManager;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.data.repository.MaintenanceRepository;
import com.achudh.hnesscompanion.notifications.MaintenanceCheckWorker;
import com.achudh.hnesscompanion.util.AppExecutors;
import com.achudh.hnesscompanion.util.ThemeManager;

public class HnessApplication extends Application {

    public static final String CHANNEL_RIDES = "channel_rides";
    public static final String CHANNEL_MUSIC = "channel_music";
    public static final String CHANNEL_MAINTENANCE = "channel_maintenance";
    public static final String CHANNEL_DOCUMENTS = "channel_documents";
    public static final String CHANNEL_FUEL = "channel_fuel";
    public static final String CHANNEL_NAVIGATION = "channel_navigation";

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build());
            StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build());
        }
        // Default to dark theme immediately to prevent light flash before DB read
        ThemeManager.applyTheme(ThemeManager.THEME_DARK);
        createNotificationChannels();
        initializeDefaults();
        new MaintenanceRepository(this).ensureDefaultReminders();
        MaintenanceCheckWorker.scheduleDaily(this);
        BluetoothStateManager.getInstance(this);
    }

    private void initializeDefaults() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            UserSettings settings = db.userSettingsDao().getSettingsSync();
            if (settings == null) {
                settings = new UserSettings();
                db.userSettingsDao().upsert(settings);
            }
            final String themeMode = settings.themeMode;
            AppExecutors.getInstance().mainThread().execute(() -> ThemeManager.applyTheme(themeMode));

            if (db.motorcycleProfileDao().getProfileSync() == null) {
                db.motorcycleProfileDao().upsert(new MotorcycleProfile());
            }
        });
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager == null) {
                return;
            }
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_RIDES, "Ride Tracking", NotificationManager.IMPORTANCE_LOW));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_MUSIC, "Music Controls", NotificationManager.IMPORTANCE_LOW));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_MAINTENANCE, "Maintenance Reminders", NotificationManager.IMPORTANCE_DEFAULT));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_DOCUMENTS, "Document Expiry", NotificationManager.IMPORTANCE_DEFAULT));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_FUEL, "Fuel Reminders", NotificationManager.IMPORTANCE_DEFAULT));
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_NAVIGATION, "Navigation Guidance", NotificationManager.IMPORTANCE_LOW));
        }
    }
}
