package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.achudh.hnesscompanion.data.entity.DocumentRecord;

import java.util.List;

@Dao
public interface DocumentDao {

    @Insert
    long insert(DocumentRecord record);

    @Update
    void update(DocumentRecord record);

    @Query("DELETE FROM document_records WHERE id = :id")
    void deleteById(long id);

    @Query("SELECT * FROM document_records ORDER BY isImportant DESC, addedDateMillis DESC")
    LiveData<List<DocumentRecord>> observeAll();

    @Query("SELECT * FROM document_records")
    List<DocumentRecord> getAllSync();

    @Query("DELETE FROM document_records")
    void deleteAll();
}
