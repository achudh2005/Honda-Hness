package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.ExpenseDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.util.List;

public class ExpenseRepository {

    private final ExpenseDao expenseDao;
    private final AppExecutors executors;

    public ExpenseRepository(Context context) {
        this.expenseDao = AppDatabase.getInstance(context).expenseDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<ExpenseRecord>> observeAll() {
        return expenseDao.observeAll();
    }

    public void saveManualExpense(ExpenseRecord record, Runnable onDone) {
        executors.diskIO().execute(() -> {
            record.sourceType = ExpenseRecord.SOURCE_MANUAL;
            record.sourceId = 0L;
            if (record.id <= 0L) {
                expenseDao.insert(record);
            } else {
                expenseDao.update(record);
            }
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void deleteManualExpense(long id, Runnable onDone) {
        executors.diskIO().execute(() -> {
            expenseDao.deleteById(id);
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }
}
