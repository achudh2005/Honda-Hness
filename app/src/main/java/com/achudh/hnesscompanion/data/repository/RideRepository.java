package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.RideDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.util.List;

/**
 * Repository for GPS-recorded rides and their location tracks.
 */
public class RideRepository {

    public interface Callback<T> {
        void onResult(T value);
    }

    private final AppDatabase db;
    private final RideDao rideDao;
    private final AppExecutors executors;

    public RideRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.rideDao = db.rideDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<RideHistory>> observeCompletedRides() {
        return rideDao.observeCompletedRides();
    }

    public LiveData<RideHistory> observeLatestCompletedRide() {
        return rideDao.observeLatestCompletedRide();
    }

    public LiveData<RideHistory> observeRide(long rideId) {
        return rideDao.observeRide(rideId);
    }

    public LiveData<List<RideLocation>> observeLocations(long rideId) {
        return rideDao.observeLocations(rideId);
    }

    public void checkInterruptedRide(Callback<RideHistory> callback) {
        executors.diskIO().execute(() -> {
            RideHistory interrupted = rideDao.getInterruptedRideSync();
            executors.mainThread().execute(() -> callback.onResult(interrupted));
        });
    }

    public void getLastLocationTime(long rideId, Callback<Long> callback) {
        executors.diskIO().execute(() -> {
            RideLocation last = rideDao.getLastLocationSync(rideId);
            long ts = last != null ? last.timestampMillis : 0L;
            executors.mainThread().execute(() -> callback.onResult(ts));
        });
    }

    public void savePartialInterruptedRide(long rideId, Runnable onDone) {
        executors.diskIO().execute(() -> {
            RideHistory ride = rideDao.getRideSync(rideId);
            if (ride != null) {
                ride.status = RideHistory.STATUS_COMPLETED;
                if (ride.endTimeMillis <= 0L) {
                    RideLocation last = rideDao.getLastLocationSync(rideId);
                    ride.endTimeMillis = last != null ? last.timestampMillis : System.currentTimeMillis();
                }
                rideDao.updateRide(ride);
            }
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void discardRide(long rideId, Runnable onDone) {
        executors.diskIO().execute(() -> {
            rideDao.deleteRideById(rideId);
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void updateRideMetadata(long rideId, String name, String notes, Runnable onDone) {
        executors.diskIO().execute(() -> {
            RideHistory ride = rideDao.getRideSync(rideId);
            if (ride != null) {
                ride.name = name != null ? name.trim() : "";
                ride.notes = notes != null ? notes.trim() : "";
                rideDao.updateRide(ride);
            }
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void deleteAllRides(Runnable onDone) {
        executors.diskIO().execute(() -> {
            rideDao.deleteAllRides();
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void getLocationsForExport(long rideId, Callback<List<RideLocation>> callback) {
        executors.diskIO().execute(() -> {
            List<RideLocation> list = rideDao.getLocationsSync(rideId);
            executors.mainThread().execute(() -> callback.onResult(list));
        });
    }
}
