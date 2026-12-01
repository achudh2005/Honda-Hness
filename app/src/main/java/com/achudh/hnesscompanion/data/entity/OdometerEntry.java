package com.achudh.hnesscompanion.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Manual odometer reading entered by the user.
 */
@Entity(tableName = "odometer_entries")
public class OdometerEntry {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** Stored in tenths of km (e.g., 12505 = 1250.5 km). */
    public long odometerTenthsKm;

    public long timestampMillis;

    /** True if user explicitly confirmed a lower reading as a correction. */
    public boolean isCorrection;

    public String note = "";
}
