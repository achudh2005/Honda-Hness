package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.achudh.hnesscompanion.data.entity.ExpenseRecord;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert
    long insert(ExpenseRecord record);

    @Update
    void update(ExpenseRecord record);

    @Query("DELETE FROM expense_records WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM expense_records WHERE sourceType = :sourceType AND sourceId = :sourceId")
    void deleteBySource(String sourceType, long sourceId);

    @Query("SELECT * FROM expense_records WHERE sourceType = :sourceType AND sourceId = :sourceId LIMIT 1")
    ExpenseRecord getBySourceSync(String sourceType, long sourceId);

    @Query("SELECT * FROM expense_records ORDER BY dateMillis DESC, id DESC")
    LiveData<List<ExpenseRecord>> observeAll();

    @Query("SELECT * FROM expense_records ORDER BY dateMillis DESC, id DESC")
    List<ExpenseRecord> getAllSync();

    @Query("DELETE FROM expense_records")
    void deleteAll();
}
