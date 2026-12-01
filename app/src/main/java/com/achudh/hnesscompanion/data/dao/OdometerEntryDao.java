package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.achudh.hnesscompanion.data.entity.OdometerEntry;

import java.util.List;

@Dao
public interface OdometerEntryDao {

    @Query("SELECT * FROM odometer_entries ORDER BY timestampMillis DESC, id DESC")
    LiveData<List<OdometerEntry>> observeAll();

    @Query("SELECT * FROM odometer_entries ORDER BY timestampMillis DESC, id DESC LIMIT 10")
    LiveData<List<OdometerEntry>> observeRecent();

    @Insert
    long insert(OdometerEntry entry);
}
