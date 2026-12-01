package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "trip_stops",
        foreignKeys = @ForeignKey(
                entity = TripPlan.class,
                parentColumns = "id",
                childColumns = "tripId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("tripId")}
)
public class TripStop {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long tripId;
    public int orderIndex;

    @NonNull
    public String name = "";

    public double latitude;
    public double longitude;
    public String notes = "";
}
