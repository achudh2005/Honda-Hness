package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.achudh.hnesscompanion.data.entity.FuelRecord;

import java.util.List;

@Dao
public interface FuelDao {

    @Insert
    long insert(FuelRecord record);

    @Update
    void update(FuelRecord record);

    @Query("DELETE FROM fuel_records WHERE id = :id")
    void deleteById(long id);

    @Query("SELECT * FROM fuel_records ORDER BY timestampMillis DESC, id DESC")
    LiveData<List<FuelRecord>> observeAllDesc();

    @Query("SELECT * FROM fuel_records ORDER BY timestampMillis ASC, id ASC")
    LiveData<List<FuelRecord>> observeAllAsc();

    @Query("SELECT * FROM fuel_records ORDER BY timestampMillis ASC, id ASC")
    List<FuelRecord> getAllAscSync();

    @Query("SELECT DISTINCT station FROM fuel_records WHERE station != '' ORDER BY timestampMillis DESC LIMIT 20")
    List<String> getRecentStationsSync();

    @Query("DELETE FROM fuel_records")
    void deleteAll();
}
