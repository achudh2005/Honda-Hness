package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * GPS-recorded ride summary.
 */
@Entity(tableName = "ride_history")
public class RideHistory {

    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_DISCARDED = "DISCARDED";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    public String notes = "";

    public long startTimeMillis;
    public long endTimeMillis;
    public long durationMillis;
    public long movingDurationMillis;

    /** GPS-recorded distance in metres. */
    public long distanceMetres;

    public float avgSpeedMps;
    public float maxSpeedMps;
    public int pauseCount;

    @NonNull
    public String status = STATUS_IN_PROGRESS;
}
