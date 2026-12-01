package com.achudh.hnesscompanion.navigation;

import java.util.ArrayList;
import java.util.List;

/**
 * Parsed route alternative from Google Routes API.
 */
public final class RouteResult {

    public static final class Step {
        public String instruction = "";
        public String maneuver = "";
        public long distanceMetres = 0L;
    }

    public long distanceMetres;
    public long durationMillis;
    public String travelModeUsed = "TWO_WHEELER";
    public final List<PolylineDecoder.LatLngPoint> polyline = new ArrayList<>();
    public final List<Step> steps = new ArrayList<>();
}
