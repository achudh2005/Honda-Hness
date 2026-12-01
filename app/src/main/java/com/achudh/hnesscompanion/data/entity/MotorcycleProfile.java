package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Single-row motorcycle profile (source of truth for odometer, model, and insurance dates).
 */
@Entity(tableName = "motorcycle_profile")
public class MotorcycleProfile {

    @PrimaryKey
    public int id = 1;

    @NonNull
    public String nickname = "My H'ness";

    @NonNull
    public String brand = "Honda";

    @NonNull
    public String model = "H'ness CB350";

    public String registrationNumber = "";
    public long purchaseDateMillis = 0L;
    public int modelYear = 2024;

    /** Stored as tenths of km (e.g. 12345 = 1234.5 km), entered manually by user. */
    public long currentOdometerTenthsKm = 0L;
    public long odometerUpdatedMillis = 0L;

    public String photoPath = "";

    public String insuranceProvider = "";
    public String insurancePolicyNumber = "";
    public long insuranceStartMillis = 0L;
    public long insuranceExpiryMillis = 0L;
    public long insurancePremiumPaise = 0L;

    public long lastServiceDateMillis = 0L;
    public long lastServiceOdometerTenthsKm = 0L;
    public String preferredServiceCentre = "";
    public String notes = "";
}
