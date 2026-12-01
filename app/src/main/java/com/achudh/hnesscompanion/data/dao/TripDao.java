package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.achudh.hnesscompanion.data.entity.TripPlan;
import com.achudh.hnesscompanion.data.entity.TripStop;

import java.util.List;

@Dao
public interface TripDao {

    @Insert
    long insertTrip(TripPlan trip);

    @Update
    void updateTrip(TripPlan trip);

    @Query("DELETE FROM trip_plans WHERE id = :tripId")
    void deleteTripById(long tripId);

    @Query("SELECT * FROM trip_plans ORDER BY isFavourite DESC, id DESC")
    LiveData<List<TripPlan>> observeAllTrips();

    @Query("SELECT * FROM trip_plans WHERE id = :tripId")
    TripPlan getTripSync(long tripId);

    @Insert
    void insertStops(List<TripStop> stops);

    @Query("DELETE FROM trip_stops WHERE tripId = :tripId")
    void deleteStopsForTrip(long tripId);

    @Query("SELECT * FROM trip_stops WHERE tripId = :tripId ORDER BY orderIndex ASC")
    List<TripStop> getStopsSync(long tripId);

    @Query("SELECT * FROM trip_stops WHERE tripId = :tripId ORDER BY orderIndex ASC")
    LiveData<List<TripStop>> observeStops(long tripId);
}
