package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "maintenance_records")
public class MaintenanceRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long dateMillis;

    @NonNull
    public String typesCsv = "General";

    public String serviceCentre = "";
    public String serviceContact = "";
    public long odometerTenthsKm;

    public long totalCostPaise;
    public long partsCostPaise;
    public long labourCostPaise;
    public String notes = "";
}
