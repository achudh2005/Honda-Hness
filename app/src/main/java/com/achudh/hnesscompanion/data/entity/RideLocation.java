package com.achudh.hnesscompanion.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "ride_locations",
        foreignKeys = @ForeignKey(
                entity = RideHistory.class,
                parentColumns = "id",
                childColumns = "rideId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("rideId")}
)
public class RideLocation {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long rideId;
    public double latitude;
    public double longitude;
    public double altitude;
    public boolean hasAltitude;
    public float speedMps;
    public float accuracyMetres;
    public long timestampMillis;
    public int segmentIndex;
}
