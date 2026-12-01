package com.achudh.hnesscompanion.ui.home;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Persisted configuration for Home Dashboard cards (order + visibility).
 */
public final class DashboardCardConfig {

    public enum CardType {
        WELCOME("welcome", "Welcome Message"),
        MOTORCYCLE("motorcycle", "Motorcycle Profile"),
        MUSIC("music", "Quick Music Controls"),
        QUICK_ACTIONS("quick_actions", "Quick Actions"),
        RIDE_STATUS("ride_status", "Current Ride Status"),
        NAVIGATION("navigation", "Navigation Shortcut"),
        GPS_STATUS("gps_status", "GPS Status"),
        BT_STATUS("bt_status", "Bluetooth Status"),
        BATTERY_STATUS("battery_status", "Phone Battery"),
        RECENT_RIDE("recent_ride", "Recent Ride Summary"),
        MAINTENANCE("maintenance", "Maintenance Reminder"),
        FUEL("fuel", "Fuel Expense Summary"),
        RECENT_ACTIVITIES("recent_activities", "Recent Activities"),
        NOTIFICATIONS("notifications", "Notifications"),
        WEATHER("weather", "Weather Shortcut"),
        SETTINGS("settings", "Settings Shortcut");

        public final String key;
        public final String label;

        CardType(String key, String label) {
            this.key = key;
            this.label = label;
        }

        public static CardType fromKey(String key) {
            for (CardType type : values()) {
                if (type.key.equals(key)) {
                    return type;
                }
            }
            return null;
        }
    }

    public final CardType type;
    public boolean visible;

    public DashboardCardConfig(CardType type, boolean visible) {
        this.type = type;
        this.visible = visible;
    }

    public static List<DashboardCardConfig> defaultConfig() {
        List<DashboardCardConfig> list = new ArrayList<>();
        for (CardType type : CardType.values()) {
            list.add(new DashboardCardConfig(type, true));
        }
        return list;
    }

    public static List<DashboardCardConfig> fromJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return defaultConfig();
        }
        try {
            JSONArray arr = new JSONArray(json);
            List<DashboardCardConfig> result = new ArrayList<>();
            List<CardType> seen = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                CardType type = CardType.fromKey(obj.optString("key"));
                if (type != null && !seen.contains(type)) {
                    seen.add(type);
                    result.add(new DashboardCardConfig(type, obj.optBoolean("visible", true)));
                }
            }
            // Append any new card types added in future updates
            for (CardType type : CardType.values()) {
                if (!seen.contains(type)) {
                    result.add(new DashboardCardConfig(type, true));
                }
            }
            return result.isEmpty() ? defaultConfig() : result;
        } catch (Exception e) {
            return defaultConfig();
        }
    }

    public static String toJson(List<DashboardCardConfig> configs) {
        JSONArray arr = new JSONArray();
        for (DashboardCardConfig cfg : configs) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("key", cfg.type.key);
                obj.put("visible", cfg.visible);
                arr.put(obj);
            } catch (Exception ignored) {
            }
        }
        return arr.toString();
    }
}
