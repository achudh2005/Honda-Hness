package com.achudh.hnesscompanion.media;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Known music streaming and local player packages for display & preferred-app selection.
 */
public final class KnownMusicApps {

    private static final Map<String, String> APPS = new LinkedHashMap<>();

    static {
        APPS.put("com.spotify.music", "Spotify");
        APPS.put("com.google.android.apps.youtube.music", "YouTube Music");
        APPS.put("com.amazon.mp3", "Amazon Music");
        APPS.put("com.jio.media.jiobeats", "JioSaavn");
        APPS.put("com.gaana", "Gaana");
        APPS.put("com.apple.android.music", "Apple Music");
        APPS.put("org.videolan.vlc", "VLC");
        APPS.put("com.google.android.youtube", "YouTube");
    }

    private KnownMusicApps() {
    }

    public static Map<String, String> getKnownApps() {
        return APPS;
    }

    public static String getDisplayName(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return "";
        }
        String known = APPS.get(packageName);
        return known != null ? known : packageName;
    }
}
