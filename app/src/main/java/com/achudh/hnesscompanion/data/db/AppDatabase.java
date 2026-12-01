package com.achudh.hnesscompanion.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.achudh.hnesscompanion.data.dao.DocumentDao;
import com.achudh.hnesscompanion.data.dao.ExpenseDao;
import com.achudh.hnesscompanion.data.dao.FuelDao;
import com.achudh.hnesscompanion.data.dao.MaintenanceDao;
import com.achudh.hnesscompanion.data.dao.MotorcycleProfileDao;
import com.achudh.hnesscompanion.data.dao.NavigationDao;
import com.achudh.hnesscompanion.data.dao.OdometerEntryDao;
import com.achudh.hnesscompanion.data.dao.RideDao;
import com.achudh.hnesscompanion.data.dao.TripDao;
import com.achudh.hnesscompanion.data.dao.UserSettingsDao;
import com.achudh.hnesscompanion.data.entity.DocumentRecord;
import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.data.entity.FuelRecord;
import com.achudh.hnesscompanion.data.entity.MaintenanceRecord;
import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.data.entity.RouteHistory;
import com.achudh.hnesscompanion.data.entity.SavedDestination;
import com.achudh.hnesscompanion.data.entity.TripPlan;
import com.achudh.hnesscompanion.data.entity.TripStop;
import com.achudh.hnesscompanion.data.entity.UserSettings;

@Database(
        entities = {
                UserSettings.class,
                MotorcycleProfile.class,
                OdometerEntry.class,
                RideHistory.class,
                RideLocation.class,
                TripPlan.class,
                TripStop.class,
                SavedDestination.class,
                RouteHistory.class,
                ExpenseRecord.class,
                FuelRecord.class,
                MaintenanceRecord.class,
                MaintenanceReminder.class,
                DocumentRecord.class
        },
        version = 6,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract UserSettingsDao userSettingsDao();

    public abstract MotorcycleProfileDao motorcycleProfileDao();

    public abstract OdometerEntryDao odometerEntryDao();

    public abstract RideDao rideDao();

    public abstract TripDao tripDao();

    public abstract NavigationDao navigationDao();

    public abstract ExpenseDao expenseDao();

    public abstract FuelDao fuelDao();

    public abstract MaintenanceDao maintenanceDao();

    public abstract DocumentDao documentDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "hness_companion.db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
