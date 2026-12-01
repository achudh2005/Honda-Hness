package com.achudh.hnesscompanion.util;

import com.achudh.hnesscompanion.data.entity.RideLocation;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GeoUtilsTest {

    @Test
    public void haversineMetres_returnsReasonableDistance() {
        double d = GeoUtils.haversineMetres(10.0, 76.0, 10.01, 76.0);
        assertTrue(d > 1000 && d < 1200);
    }

    @Test
    public void simplifyDouglasPeucker_removesCollinearPoints() {
        RideLocation p1 = pt(10.0, 76.0);
        RideLocation p2 = pt(10.005, 76.0);
        RideLocation p3 = pt(10.01, 76.0);
        List<RideLocation> simplified = GeoUtils.simplifyDouglasPeucker(Arrays.asList(p1, p2, p3), 0.0001);
        assertEquals(2, simplified.size());
    }

    private static RideLocation pt(double lat, double lng) {
        RideLocation r = new RideLocation();
        r.latitude = lat;
        r.longitude = lng;
        return r;
    }
}
