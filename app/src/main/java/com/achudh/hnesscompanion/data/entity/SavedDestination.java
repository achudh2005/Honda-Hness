package com.achudh.hnesscompanion.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saved_destinations")
public class SavedDestination {

    public static final String TYPE_HOME = "HOME";
    public static final String TYPE_WORK = "WORK";
    public static final String TYPE_COLLEGE = "COLLEGE";
    public static final String TYPE_FAVOURITE = "FAVOURITE";
    public static final String TYPE_RECENT = "RECENT";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name = "";

    public String address = "";
    public double latitude;
    public double longitude;

    @NonNull
    public String type = TYPE_RECENT;

    public long createdMillis;
}
