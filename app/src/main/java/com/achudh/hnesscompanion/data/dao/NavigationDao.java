package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.achudh.hnesscompanion.data.entity.RouteHistory;
import com.achudh.hnesscompanion.data.entity.SavedDestination;

import java.util.List;

@Dao
public interface NavigationDao {

    @Insert
    long insertDestination(SavedDestination dest);

    @Query("DELETE FROM saved_destinations WHERE id = :id")
    void deleteDestinationById(long id);

    @Query("DELETE FROM saved_destinations WHERE type = :type")
    void deleteByType(String type);

    @Query("SELECT * FROM saved_destinations ORDER BY createdMillis DESC")
    LiveData<List<SavedDestination>> observeAllDestinations();

    @Query("SELECT * FROM saved_destinations")
    List<SavedDestination> getAllDestinationsSync();

    @Query("SELECT * FROM saved_destinations WHERE type = :type LIMIT 1")
    SavedDestination getByTypeSync(String type);

    @Query("DELETE FROM saved_destinations WHERE type = 'RECENT' AND id NOT IN (SELECT id FROM saved_destinations WHERE type = 'RECENT' ORDER BY createdMillis DESC LIMIT 20)")
    void trimRecents();

    @Insert
    long insertRouteHistory(RouteHistory history);

    @Query("SELECT * FROM route_history ORDER BY timestampMillis DESC LIMIT 30")
    LiveData<List<RouteHistory>> observeRouteHistory();

    @Query("DELETE FROM route_history WHERE id = :id")
    void deleteRouteHistoryById(long id);
}
