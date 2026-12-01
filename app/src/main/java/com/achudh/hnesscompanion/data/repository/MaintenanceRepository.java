package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.ExpenseDao;
import com.achudh.hnesscompanion.data.dao.MaintenanceDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.ExpenseRecord;
import com.achudh.hnesscompanion.data.entity.MaintenanceRecord;
import com.achudh.hnesscompanion.data.entity.MaintenanceReminder;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Repository for MaintenanceRecord (with linked ExpenseRecord) and MaintenanceReminder.
 */
public class MaintenanceRepository {

    private final AppDatabase db;
    private final MaintenanceDao maintDao;
    private final ExpenseDao expenseDao;
    private final AppExecutors executors;

    public MaintenanceRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.maintDao = db.maintenanceDao();
        this.expenseDao = db.expenseDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<MaintenanceRecord>> observeAllRecords() {
        return maintDao.observeAllRecords();
    }

    public LiveData<List<MaintenanceReminder>> observeAllReminders() {
        return maintDao.observeAllReminders();
    }

    public void ensureDefaultReminders() {
        executors.diskIO().execute(() -> {
            if (maintDao.countRemindersSync() > 0) return;
            long now = System.currentTimeMillis();
            seed(now, "Engine oil replacement", "oil", 6000, 180);
            seed(now, "Chain inspection", "chain_inspect", 1000, 30);
            seed(now, "Chain lubrication", "chain_lube", 500, 15);
            seed(now, "Brake inspection", "brakes", 6000, 180);
            seed(now, "Tyre inspection", "tyres", 3000, 90);
            seed(now, "Battery inspection", "battery", 6000, 180);
            seed(now, "Air filter check", "air_filter", 6000, 180);
            seed(now, "General maintenance", "general", 6000, 180);
        });
    }

    private void seed(long now, String title, String key, int km, int days) {
        MaintenanceReminder r = new MaintenanceReminder();
        r.title = title;
        r.typeKey = key;
        r.intervalKm = km;
        r.intervalDays = days;
        r.lastDoneDateMillis = now;
        r.nextDueDateMillis = now + TimeUnit.DAYS.toMillis(days);
        r.leadDays = 7;
        r.leadKm = 200;
        r.enabled = true;
        maintDao.insertReminder(r);
    }

    public void saveRecord(MaintenanceRecord record, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                long recId = record.id;
                if (recId <= 0L) {
                    recId = maintDao.insertRecord(record);
                    record.id = recId;
                } else {
                    maintDao.updateRecord(record);
                }
                if (record.totalCostPaise > 0) {
                    ExpenseRecord linked = expenseDao.getBySourceSync(ExpenseRecord.SOURCE_MAINTENANCE, recId);
                    if (linked == null) {
                        linked = new ExpenseRecord();
                        linked.sourceType = ExpenseRecord.SOURCE_MAINTENANCE;
                        linked.sourceId = recId;
                    }
                    linked.dateMillis = record.dateMillis;
                    linked.amountPaise = record.totalCostPaise;
                    linked.category = record.typesCsv.toLowerCase().contains("oil") ? "Engine oil" : "Service";
                    linked.odometerTenthsKm = record.odometerTenthsKm;
                    linked.notes = record.typesCsv + (record.serviceCentre.isEmpty() ? "" : " @ " + record.serviceCentre);
                    if (linked.id <= 0L) {
                        expenseDao.insert(linked);
                    } else {
                        expenseDao.update(linked);
                    }
                } else {
                    expenseDao.deleteBySource(ExpenseRecord.SOURCE_MAINTENANCE, recId);
                }
            });
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void deleteRecord(long recId, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                maintDao.deleteRecordById(recId);
                expenseDao.deleteBySource(ExpenseRecord.SOURCE_MAINTENANCE, recId);
            });
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void saveReminder(MaintenanceReminder reminder, Runnable onDone) {
        executors.diskIO().execute(() -> {
            if (reminder.id <= 0L) {
                maintDao.insertReminder(reminder);
            } else {
                maintDao.updateReminder(reminder);
            }
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void markReminderDone(long reminderId, long currentOdoTenths, long costPaise, String notes, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                MaintenanceReminder r = maintDao.getReminderSync(reminderId);
                if (r == null) return;
                long now = System.currentTimeMillis();
                r.lastDoneDateMillis = now;
                r.lastDoneOdometerTenthsKm = currentOdoTenths;
                r.snoozedUntilMillis = 0L;
                r.nextDueDateMillis = r.intervalDays > 0 ? now + TimeUnit.DAYS.toMillis(r.intervalDays) : 0L;
                r.nextDueOdometerTenthsKm = (r.intervalKm > 0 && currentOdoTenths > 0)
                        ? currentOdoTenths + (r.intervalKm * 10L) : 0L;
                maintDao.updateReminder(r);

                MaintenanceRecord rec = new MaintenanceRecord();
                rec.dateMillis = now;
                rec.typesCsv = r.title;
                rec.odometerTenthsKm = currentOdoTenths;
                rec.totalCostPaise = costPaise;
                rec.notes = notes != null ? notes : "";
                long recId = maintDao.insertRecord(rec);

                if (costPaise > 0) {
                    ExpenseRecord exp = new ExpenseRecord();
                    exp.sourceType = ExpenseRecord.SOURCE_MAINTENANCE;
                    exp.sourceId = recId;
                    exp.dateMillis = now;
                    exp.amountPaise = costPaise;
                    exp.category = r.title.toLowerCase().contains("oil") ? "Engine oil" : "Service";
                    exp.odometerTenthsKm = currentOdoTenths;
                    exp.notes = r.title;
                    expenseDao.insert(exp);
                }
            });
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void snoozeReminderOneDay(long reminderId) {
        executors.diskIO().execute(() -> {
            MaintenanceReminder r = maintDao.getReminderSync(reminderId);
            if (r != null) {
                r.snoozedUntilMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1);
                maintDao.updateReminder(r);
            }
        });
    }

    public void deleteReminder(long id) {
        executors.diskIO().execute(() -> maintDao.deleteReminderById(id));
    }
}
