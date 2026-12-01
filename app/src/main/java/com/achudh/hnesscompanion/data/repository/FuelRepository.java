package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.ExpenseDao;
import com.achudh.hnesscompanion.data.dao.FuelDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.data.entity.FuelRecord;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.util.List;

/**
 * Repository for FuelRecord that keeps a linked ExpenseRecord ("Petrol") in sync.
 */
public class FuelRepository {

    public interface Callback<T> {
        void onResult(T value);
    }

    private final AppDatabase db;
    private final FuelDao fuelDao;
    private final ExpenseDao expenseDao;
    private final AppExecutors executors;

    public FuelRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.fuelDao = db.fuelDao();
        this.expenseDao = db.expenseDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<FuelRecord>> observeAllDesc() {
        return fuelDao.observeAllDesc();
    }

    public LiveData<List<FuelRecord>> observeAllAsc() {
        return fuelDao.observeAllAsc();
    }

    public void getRecentStations(Callback<List<String>> callback) {
        executors.diskIO().execute(() -> {
            List<String> list = fuelDao.getRecentStationsSync();
            executors.mainThread().execute(() -> callback.onResult(list));
        });
    }

    public void saveFuelRecord(FuelRecord record, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                long fuelId = record.id;
                if (fuelId <= 0L) {
                    fuelId = fuelDao.insert(record);
                    record.id = fuelId;
                } else {
                    fuelDao.update(record);
                }
                ExpenseRecord linked = expenseDao.getBySourceSync(ExpenseRecord.SOURCE_FUEL, fuelId);
                if (linked == null) {
                    linked = new ExpenseRecord();
                    linked.sourceType = ExpenseRecord.SOURCE_FUEL;
                    linked.sourceId = fuelId;
                }
                linked.dateMillis = record.timestampMillis;
                linked.amountPaise = record.totalCostPaise;
                linked.category = "Petrol";
                linked.odometerTenthsKm = record.odometerTenthsKm;
                linked.notes = record.station.isEmpty() ? "Fuel fill-up" : "Fuel @ " + record.station;
                if (linked.id <= 0L) {
                    expenseDao.insert(linked);
                } else {
                    expenseDao.update(linked);
                }
            });
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void deleteFuelRecord(long fuelId, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                fuelDao.deleteById(fuelId);
                expenseDao.deleteBySource(ExpenseRecord.SOURCE_FUEL, fuelId);
            });
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }
}
