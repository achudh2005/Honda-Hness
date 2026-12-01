package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.UserSettingsDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.util.AppExecutors;

/**
 * Repository for reading and updating user settings off the main thread.
 */
public class SettingsRepository {

    private final UserSettingsDao settingsDao;
    private final AppExecutors executors;

    public SettingsRepository(Context context) {
        this.settingsDao = AppDatabase.getInstance(context).userSettingsDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<UserSettings> observeSettings() {
        return settingsDao.observeSettings();
    }

    public void ensureDefaults() {
        executors.diskIO().execute(() -> {
            if (settingsDao.getSettingsSync() == null) {
                settingsDao.upsert(new UserSettings());
            }
        });
    }

    public void setThemeMode(String themeMode) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.themeMode = themeMode;
            settingsDao.upsert(current);
        });
    }

    public void setOnboardingCompleted(boolean completed) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.onboardingCompleted = completed;
            settingsDao.upsert(current);
        });
    }

    public void updateDashboardConfigJson(String json) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.dashboardConfigJson = json != null ? json : "";
            settingsDao.upsert(current);
        });
    }

    public void setMaskRegistrationNumber(boolean mask) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.maskRegistrationNumber = mask;
            settingsDao.upsert(current);
        });
    }

    public void updateRiderName(String name) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.riderName = name != null ? name.trim() : "";
            settingsDao.upsert(current);
        });
    }

    public void setDistanceUnit(String unit) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.distanceUnit = unit;
            settingsDao.upsert(current);
        });
    }

    public void setCurrency(String code, String symbol) {
        executors.diskIO().execute(() -> {
            UserSettings current = getOrCreate();
            current.currencyCode = code;
            current.currencySymbol = symbol;
            settingsDao.upsert(current);
        });
    }

    private UserSettings getOrCreate() {
        UserSettings current = settingsDao.getSettingsSync();
        return current != null ? current : new UserSettings();
    }
}
