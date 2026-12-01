package com.achudh.hnesscompanion.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.NavigationDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.RouteHistory;
import com.achudh.hnesscompanion.data.entity.SavedDestination;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.util.List;

public class NavigationRepository {

    public interface Callback<T> {
        void onResult(T value);
    }

    private final NavigationDao navDao;
    private final AppExecutors executors;

    public NavigationRepository(Context context) {
        this.navDao = AppDatabase.getInstance(context).navigationDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<SavedDestination>> observeAllDestinations() {
        return navDao.observeAllDestinations();
    }

    public LiveData<List<RouteHistory>> observeRouteHistory() {
        return navDao.observeRouteHistory();
    }

    public void saveSpecialPlace(String type, String name, String address, double lat, double lng) {
        executors.diskIO().execute(() -> {
            if (SavedDestination.TYPE_HOME.equals(type)
                    || SavedDestination.TYPE_WORK.equals(type)
                    || SavedDestination.TYPE_COLLEGE.equals(type)) {
                navDao.deleteByType(type);
            }
            SavedDestination dest = new SavedDestination();
            dest.type = type;
            dest.name = name;
            dest.address = address != null ? address : "";
            dest.latitude = lat;
            dest.longitude = lng;
            dest.createdMillis = System.currentTimeMillis();
            navDao.insertDestination(dest);
            if (SavedDestination.TYPE_RECENT.equals(type)) {
                navDao.trimRecents();
            }
        });
    }

    public void deleteDestination(long id) {
        executors.diskIO().execute(() -> navDao.deleteDestinationById(id));
    }

    public void recordRouteHistory(String destName, double lat, double lng, long distMetres, long durMillis) {
        executors.diskIO().execute(() -> {
            RouteHistory rh = new RouteHistory();
            rh.destName = destName;
            rh.destLat = lat;
            rh.destLng = lng;
            rh.distanceMetres = distMetres;
            rh.durationMillis = durMillis;
            rh.timestampMillis = System.currentTimeMillis();
            navDao.insertRouteHistory(rh);
        });
    }

    public void deleteRouteHistory(long id) {
        executors.diskIO().execute(() -> navDao.deleteRouteHistoryById(id));
    }

    public void findDestinationByQuery(String query, Callback<SavedDestination> callback) {
        executors.diskIO().execute(() -> {
            List<SavedDestination> all = navDao.getAllDestinationsSync();
            String q = query != null ? query.trim().toLowerCase() : "";
            SavedDestination match = null;
            for (SavedDestination d : all) {
                if (d.type.equalsIgnoreCase(q) || d.name.toLowerCase().contains(q)) {
                    match = d;
                    break;
                }
            }
            final SavedDestination finalMatch = match;
            executors.mainThread().execute(() -> callback.onResult(finalMatch));
        });
    }
}
