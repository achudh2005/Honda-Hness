package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.achudh.hnesscompanion.data.entity.UserSettings;

@Dao
public interface UserSettingsDao {

    @Query("SELECT * FROM user_settings WHERE id = 1")
    LiveData<UserSettings> observeSettings();

    @Query("SELECT * FROM user_settings WHERE id = 1")
    UserSettings getSettingsSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(UserSettings settings);
}
