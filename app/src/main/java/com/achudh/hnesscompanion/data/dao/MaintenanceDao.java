package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.achudh.hnesscompanion.data.entity.MaintenanceRecord;
import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;

import java.util.List;

@Dao
public interface MaintenanceDao {

    @Insert
    long insertRecord(MaintenanceRecord record);

    @Update
    void updateRecord(MaintenanceRecord record);

    @Query("DELETE FROM maintenance_records WHERE id = :id")
    void deleteRecordById(long id);

    @Query("SELECT * FROM maintenance_records ORDER BY dateMillis DESC, id DESC")
    LiveData<List<MaintenanceRecord>> observeAllRecords();

    @Query("SELECT * FROM maintenance_records ORDER BY dateMillis DESC, id DESC")
    List<MaintenanceRecord> getAllRecordsSync();

    @Insert
    long insertReminder(MaintenanceReminder reminder);

    @Update
    void updateReminder(MaintenanceReminder reminder);

    @Query("DELETE FROM maintenance_reminders WHERE id = :id")
    void deleteReminderById(long id);

    @Query("SELECT * FROM maintenance_reminders ORDER BY enabled DESC, id ASC")
    LiveData<List<MaintenanceReminder>> observeAllReminders();

    @Query("SELECT * FROM maintenance_reminders")
    List<MaintenanceReminder> getAllRemindersSync();

    @Query("SELECT * FROM maintenance_reminders WHERE id = :id")
    MaintenanceReminder getReminderSync(long id);

    @Query("SELECT COUNT(*) FROM maintenance_reminders")
    int countRemindersSync();

    @Query("DELETE FROM maintenance_records")
    void deleteAllRecords();

    @Query("DELETE FROM maintenance_reminders")
    void deleteAllReminders();
}
