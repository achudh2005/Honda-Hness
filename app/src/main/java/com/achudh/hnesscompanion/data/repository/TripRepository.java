package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.TripDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.TripPlan;
import com.achudh.hnesscompanion.data.entity.TripStop;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.util.List;

/**
 * Repository for TripPlan and ordered TripStop records.
 */
public class TripRepository {

    public interface Callback<T> {
        void onResult(T value);
    }

    private final AppDatabase db;
    private final TripDao tripDao;
    private final AppExecutors executors;

    public TripRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.tripDao = db.tripDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<TripPlan>> observeAllTrips() {
        return tripDao.observeAllTrips();
    }

    public void getStops(long tripId, Callback<List<TripStop>> callback) {
        executors.diskIO().execute(() -> {
            List<TripStop> stops = tripDao.getStopsSync(tripId);
            executors.mainThread().execute(() -> callback.onResult(stops));
        });
    }

    public void saveTrip(TripPlan trip, List<TripStop> stops, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                long tripId = trip.id;
                if (tripId <= 0L) {
                    tripId = tripDao.insertTrip(trip);
                    trip.id = tripId;
                } else {
                    tripDao.updateTrip(trip);
                    tripDao.deleteStopsForTrip(tripId);
                }
                if (stops != null && !stops.isEmpty()) {
                    for (int i = 0; i < stops.size(); i++) {
                        stops.get(i).tripId = tripId;
                        stops.get(i).orderIndex = i;
                    }
                    tripDao.insertStops(stops);
                }
            });
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void toggleFavourite(TripPlan trip) {
        executors.diskIO().execute(() -> {
            trip.isFavourite = !trip.isFavourite;
            tripDao.updateTrip(trip);
        });
    }

    public void deleteTrip(long tripId, Runnable onDone) {
        executors.diskIO().execute(() -> {
            tripDao.deleteTripById(tripId);
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }
}
