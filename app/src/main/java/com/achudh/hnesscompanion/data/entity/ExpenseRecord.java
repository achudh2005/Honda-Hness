package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "expense_records")
public class ExpenseRecord {

    public static final String SOURCE_MANUAL = "MANUAL";
    public static final String SOURCE_FUEL = "FUEL";
    public static final String SOURCE_MAINTENANCE = "MAINTENANCE";

    public static final String[] CATEGORIES = {
            "Petrol", "Service", "Engine oil", "Accessories",
            "Repairs", "Parking", "Washing", "Insurance", "Other"
    };

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long dateMillis;
    public long amountPaise;

    @NonNull
    public String category = "Other";

    public String notes = "";
    public long odometerTenthsKm;

    @NonNull
    public String sourceType = SOURCE_MANUAL;

    public long sourceId = 0L;
}
