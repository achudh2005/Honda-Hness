package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "maintenance_reminders")
public class MaintenanceReminder {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    @NonNull
    public String typeKey = "custom";

    public int intervalKm;
    public int intervalDays;

    public long lastDoneDateMillis;
    public long lastDoneOdometerTenthsKm;

    public long nextDueDateMillis;
    public long nextDueOdometerTenthsKm;

    public int leadDays = 7;
    public int leadKm = 200;
    public boolean enabled = true;
    public long snoozedUntilMillis = 0L;
    public String notes = "";
}
