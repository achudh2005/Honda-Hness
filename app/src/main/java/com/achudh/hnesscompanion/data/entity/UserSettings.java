package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Single-row user settings persisted in Room.
 */
@Entity(tableName = "user_settings")
public class UserSettings {

    @PrimaryKey
    public int id = 1;

    @NonNull
    public String themeMode = "dark";

    @NonNull
    public String accentColor = "red";

    @NonNull
    public String distanceUnit = "km";

    @NonNull
    public String fuelUnit = "litres";

    @NonNull
    public String mileageUnit = "km/l";

    @NonNull
    public String currencyCode = "INR";

    @NonNull
    public String currencySymbol = "₹";

    public boolean onboardingCompleted = false;
    public boolean maskRegistrationNumber = false;
    public String riderName = "";
    public String dashboardConfigJson = "";
}
