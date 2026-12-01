package com.achudh.hnesscompanion.export;

import com.achudh.hnesscompanion.data.entity.RideHistory;
import com.achudh.hnesscompanion.data.entity.RideLocation;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertTrue;

public class RideExportHelperTest {

    @Test
    public void buildRideGpx_createsMultipleSegmentsOnPause() {
        RideHistory ride = new RideHistory();
        ride.name = "Morning & Ride";

        RideLocation p1 = new RideLocation();
        p1.latitude = 10.0;
        p1.longitude = 76.0;
        p1.segmentIndex = 0;
        p1.timestampMillis = 1700000000000L;

        RideLocation p2 = new RideLocation();
        p2.latitude = 10.01;
        p2.longitude = 76.01;
        p2.segmentIndex = 1;
        p2.timestampMillis = 1700000060000L;

        String gpx = RideExportHelper.buildRideGpx(ride, Arrays.asList(p1, p2));
        assertTrue(gpx.contains("<name>Morning &amp; Ride</name>"));
        assertTrue(gpx.contains("</trkseg>\n    <trkseg>"));
    }

    @Test
    public void buildPointsCsv_includesHeaderAndRows() {
        RideLocation p1 = new RideLocation();
        p1.latitude = 10.0;
        p1.longitude = 76.0;
        p1.timestampMillis = 1700000000000L;
        String csv = RideExportHelper.buildPointsCsv(Arrays.asList(p1));
        assertTrue(csv.startsWith("timestamp_iso,latitude,longitude"));
        assertTrue(csv.contains("10.000000,76.000000"));
    }
}
