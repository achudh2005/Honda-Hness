package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "trip_plans")
public class TripPlan {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    public String startName = "";
    public double startLat;
    public double startLng;

    public String destName = "";
    public double destLat;
    public double destLng;

    public long plannedDateMillis;
    public boolean isFavourite;

    public long cachedDistanceMetres;
    public long cachedDurationMillis;
    public long lastCalculatedMillis;

    public String notes = "";
}
