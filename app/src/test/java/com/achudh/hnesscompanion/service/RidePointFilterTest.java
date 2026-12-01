package com.achudh.hnesscompanion.service;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RidePointFilterTest {

    @Test
    public void evaluate_discardsPoorAccuracy() {
        RidePointFilter.FilterResult res = RidePointFilter.evaluate(
                10.0, 76.0, 45.0f, 5.0f, true, 1000L, false, 0, 0, 0);
        assertFalse(res.accepted);
    }

    @Test
    public void evaluate_discardsImpossibleTeleport() {
        RidePointFilter.FilterResult res = RidePointFilter.evaluate(
                10.1, 76.0, 5.0f, 10.0f, true, 2000L, true, 10.0, 76.0, 1000L);
        assertFalse(res.accepted);
    }

    @Test
    public void evaluate_discardsStationaryDrift() {
        RidePointFilter.FilterResult res = RidePointFilter.evaluate(
                10.000005, 76.000005, 5.0f, 0.1f, true, 3000L, true, 10.0, 76.0, 1000L);
        assertFalse(res.accepted);
    }

    @Test
    public void evaluate_acceptsValidMovement() {
        RidePointFilter.FilterResult res = RidePointFilter.evaluate(
                10.0005, 76.0, 5.0f, 12.0f, true, 6000L, true, 10.0, 76.0, 1000L);
        assertTrue(res.accepted);
        assertTrue(res.addedDistanceMetres > 40 && res.addedDistanceMetres < 70);
    }
}
