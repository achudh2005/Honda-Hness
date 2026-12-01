package com.achudh.hnesscompanion.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.achudh.hnesscompanion.data.dao.MotorcycleProfileDao;
import com.achudh.hnesscompanion.data.dao.OdometerEntryDao;
import com.achudh.hnesscompanion.data.dao.RideDao;
import com.achudh.hnesscompanion.data.dao.TripDao;
import com.achudh.hnesscompanion.data.dao.UserSettingsDao;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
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
                TripStop.class
        },
        version = 3,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract UserSettingsDao userSettingsDao();

    public abstract MotorcycleProfileDao motorcycleProfileDao();

    public abstract OdometerEntryDao odometerEntryDao();

    public abstract RideDao rideDao();

    public abstract TripDao tripDao();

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
