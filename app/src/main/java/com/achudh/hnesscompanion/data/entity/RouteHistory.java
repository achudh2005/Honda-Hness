package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "route_history")
public class RouteHistory {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String destName = "";

    public double destLat;
    public double destLng;
    public long distanceMetres;
    public long durationMillis;
    public long timestampMillis;
}
