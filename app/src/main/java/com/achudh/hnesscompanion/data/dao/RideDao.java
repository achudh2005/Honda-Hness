package com.achudh.hnesscompanion.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;

import java.util.List;

@Dao
public interface RideDao {

    @Insert
    long insertRide(RideHistory ride);

    @Update
    void updateRide(RideHistory ride);

    @Query("SELECT * FROM ride_history WHERE id = :rideId")
    LiveData<RideHistory> observeRide(long rideId);

    @Query("SELECT * FROM ride_history WHERE id = :rideId")
    RideHistory getRideSync(long rideId);

    @Query("SELECT * FROM ride_history WHERE status = 'COMPLETED' ORDER BY startTimeMillis DESC")
    LiveData<List<RideHistory>> observeCompletedRides();

    @Query("SELECT * FROM ride_history WHERE status = 'COMPLETED' ORDER BY startTimeMillis DESC")
    List<RideHistory> getCompletedRidesSync();

    @Query("SELECT * FROM ride_history WHERE status = 'COMPLETED' ORDER BY startTimeMillis DESC LIMIT 1")
    LiveData<RideHistory> observeLatestCompletedRide();

    @Query("SELECT * FROM ride_history WHERE status = 'IN_PROGRESS' ORDER BY startTimeMillis DESC LIMIT 1")
    RideHistory getInterruptedRideSync();

    @Query("DELETE FROM ride_history WHERE id = :rideId")
    void deleteRideById(long rideId);

    @Query("DELETE FROM ride_history")
    void deleteAllRides();

    @Insert
    void insertLocations(List<RideLocation> locations);

    @Query("SELECT * FROM ride_locations WHERE rideId = :rideId ORDER BY timestampMillis ASC, id ASC")
    LiveData<List<RideLocation>> observeLocations(long rideId);

    @Query("SELECT * FROM ride_locations WHERE rideId = :rideId ORDER BY timestampMillis ASC, id ASC")
    List<RideLocation> getLocationsSync(long rideId);

    @Query("SELECT * FROM ride_locations WHERE rideId = :rideId ORDER BY timestampMillis DESC, id DESC LIMIT 1")
    RideLocation getLastLocationSync(long rideId);
}
