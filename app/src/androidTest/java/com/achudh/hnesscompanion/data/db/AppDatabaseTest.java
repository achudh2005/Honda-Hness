package com.achudh.hnesscompanion.data.db;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;
import com.achudh.hnesscompanion.data.entity.TripPlan;
import com.achudh.hnesscompanion.data.entity.TripStop;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class AppDatabaseTest {

    private AppDatabase db;

    @Before
    public void createDb() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
    }

    @After
    public void closeDb() {
        db.close();
    }

    @Test
    public void deleteRide_cascadesToRideLocations() {
        RideHistory ride = new RideHistory();
        ride.name = "Cascade Ride";
        ride.startTimeMillis = 1000L;
        ride.status = RideHistory.STATUS_COMPLETED;
        long rideId = db.rideDao().insertRide(ride);

        RideLocation loc = new RideLocation();
        loc.rideId = rideId;
        loc.latitude = 10.0;
        loc.longitude = 76.0;
        loc.timestampMillis = 2000L;
        db.rideDao().insertLocations(Collections.singletonList(loc));

        assertEquals(1, db.rideDao().getLocationsSync(rideId).size());

        db.rideDao().deleteRideById(rideId);
        List<RideLocation> after = db.rideDao().getLocationsSync(rideId);
        assertTrue(after.isEmpty());
    }

    @Test
    public void deleteTrip_cascadesToTripStops() {
        TripPlan trip = new TripPlan();
        trip.name = "Munnar Ride";
        trip.destName = "Munnar";
        long tripId = db.tripDao().insertTrip(trip);

        TripStop stop = new TripStop();
        stop.tripId = tripId;
        stop.orderIndex = 0;
        stop.name = "Neriamangalam";
        db.tripDao().insertStops(Collections.singletonList(stop));

        assertEquals(1, db.tripDao().getStopsSync(tripId).size());

        db.tripDao().deleteTripById(tripId);
        assertTrue(db.tripDao().getStopsSync(tripId).isEmpty());
    }
}
