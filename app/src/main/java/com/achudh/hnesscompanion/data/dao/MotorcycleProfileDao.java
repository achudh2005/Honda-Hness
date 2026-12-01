package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;

@Dao
public interface MotorcycleProfileDao {

    @Query("SELECT * FROM motorcycle_profile WHERE id = 1")
    LiveData<MotorcycleProfile> observeProfile();

    @Query("SELECT * FROM motorcycle_profile WHERE id = 1")
    MotorcycleProfile getProfileSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(MotorcycleProfile profile);
}
