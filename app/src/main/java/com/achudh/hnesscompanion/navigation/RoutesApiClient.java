package com.achudh.hnesscompanion.navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.util.AppExecutors;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight Google Routes API v2 client supporting TWO_WHEELER with DRIVE fallback.
 */
public final class RoutesApiClient {

    public interface RouteCallback {
        void onSuccess(List<RouteResult> routes);
        void onError(String readableMessage);
    }

    private static final String ENDPOINT = "https://routes.googleapis.com/directions/v2:computeRoutes";
    private static final String FIELD_MASK =
            "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,"
                    + "routes.legs.steps.navigationInstruction,routes.legs.steps.distanceMeters";

    private RoutesApiClient() {
    }

    public static void computeRoutes(double originLat, double originLng,
                                     double destLat, double destLng,
                                     RouteCallback callback) {
        String apiKey = BuildConfig.MAPS_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            AppExecutors.getInstance().mainThread().execute(() ->
                    callback.onError("Maps API key not configured. Use 'Start in Google Maps' for turn-by-turn navigation."));
            return;
        }

        AppExecutors.getInstance().networkIO().execute(() -> {
            try {
                List<RouteResult> res = requestSync(apiKey, originLat, originLng, destLat, destLng, "TWO_WHEELER");
                if (res.isEmpty()) {
                    res = requestSync(apiKey, originLat, originLng, destLat, destLng, "DRIVE");
                }
                if (res.isEmpty()) {
                    AppExecutors.getInstance().mainThread().execute(() ->
                            callback.onError("No route found between these locations."));
                } else {
                    List<RouteResult> finalRes = res;
                    AppExecutors.getInstance().mainThread().execute(() -> callback.onSuccess(finalRes));
                }
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() ->
                        callback.onError("Unable to fetch route. Check your internet connection or API key."));
            }
        });
    }

    private static List<RouteResult> requestSync(String apiKey, double oLat, double oLng,
                                                 double dLat, double dLng, String mode) throws Exception {
        JSONObject body = new JSONObject();
        body.put("origin", latLngWrap(oLat, oLng));
        body.put("destination", latLngWrap(dLat, dLng));
        body.put("travelMode", mode);
        body.put("routingPreference", "TRAFFIC_AWARE");
        body.put("computeAlternativeRoutes", true);

        HttpURLConnection conn = (HttpURLConnection) new URL(ENDPOINT).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("X-Goog-Api-Key", apiKey);
        conn.setRequestProperty("X-Goog-FieldMask", FIELD_MASK);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
        }
        conn.disconnect();

        if (code < 200 || code >= 300) {
            return new ArrayList<>();
        }
        return parseResponse(sb.toString(), mode);
    }

    private static JSONObject latLngWrap(double lat, double lng) throws Exception {
        JSONObject ll = new JSONObject();
        ll.put("latitude", lat);
        ll.put("longitude", lng);
        JSONObject loc = new JSONObject();
        loc.put("latLng", ll);
        JSONObject wp = new JSONObject();
        wp.put("location", loc);
        return wp;
    }

    private static List<RouteResult> parseResponse(String jsonStr, String mode) throws Exception {
        List<RouteResult> results = new ArrayList<>();
        JSONObject root = new JSONObject(jsonStr);
        JSONArray routes = root.optJSONArray("routes");
        if (routes == null) return results;

        for (int i = 0; i < routes.length() && i < 3; i++) {
            JSONObject rObj = routes.getJSONObject(i);
            RouteResult rr = new RouteResult();
            rr.travelModeUsed = mode;
            rr.distanceMetres = rObj.optLong("distanceMeters", 0L);
            String durStr = rObj.optString("duration", "0s").replace("s", "");
            try {
                rr.durationMillis = Math.round(Double.parseDouble(durStr) * 1000.0);
            } catch (NumberFormatException ignored) {
            }

            JSONObject polyObj = rObj.optJSONObject("polyline");
            if (polyObj != null) {
                rr.polyline.addAll(PolylineDecoder.decode(polyObj.optString("encodedPolyline", "")));
            }

            JSONArray legs = rObj.optJSONArray("legs");
            if (legs != null) {
                for (int l = 0; l < legs.length(); l++) {
                    JSONArray steps = legs.getJSONObject(l).optJSONArray("steps");
                    if (steps == null) continue;
                    for (int s = 0; s < steps.length(); s++) {
                        JSONObject sObj = steps.getJSONObject(s);
                        RouteResult.Step step = new RouteResult.Step();
                        step.distanceMetres = sObj.optLong("distanceMeters", 0L);
                        JSONObject navInstr = sObj.optJSONObject("navigationInstruction");
                        if (navInstr != null) {
                            step.instruction = navInstr.optString("instructions", "");
                            step.maneuver = navInstr.optString("maneuver", "");
                        }
                        rr.steps.add(step);
                    }
                }
            }
            results.add(rr);
        }
        return results;
    }
}
