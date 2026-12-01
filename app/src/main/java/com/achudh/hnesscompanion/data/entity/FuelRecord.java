package com.achudh.hnesscompanion.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "fuel_records")
public class FuelRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long timestampMillis;
    public long odometerTenthsKm;

    /** Stored in millilitres (e.g., 5250 = 5.250 L). */
    public long litresMilli;

    public long pricePerLitrePaise;
    public long totalCostPaise;

    public String station = "";
    public String fuelType = "Petrol";
    public boolean isFullTank = true;
    public String notes = "";
}
