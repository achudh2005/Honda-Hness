package com.achudh.hnesscompanion.voice;

import java.util.Locale;

/**
 * Deterministic, offline-first voice command parser (not a chatbot).
 */
public final class VoiceCommandParser {

    public enum CommandType {
        PLAY_MUSIC(false),
        PAUSE_MUSIC(false),
        PREVIOUS_TRACK(false),
        NEXT_TRACK(false),
        VOLUME_UP(false),
        VOLUME_DOWN(false),
        NAVIGATE_HOME(true),
        NAVIGATE_SAVED(true),
        WHERE_AM_I(false),
        START_RIDE(true),
        STOP_RIDE(true),
        BATTERY_STATUS(false),
        OPEN_MUSIC(false),
        OPEN_NAVIGATION(false),
        UNKNOWN(false);

        public final boolean requiresConfirmation;

        CommandType(boolean requiresConfirmation) {
            this.requiresConfirmation = requiresConfirmation;
        }
    }

    public static final class ParsedCommand {
        public final CommandType type;
        public final String targetName;

        public ParsedCommand(CommandType type, String targetName) {
            this.type = type;
            this.targetName = targetName;
        }
    }

    private VoiceCommandParser() {
    }

    public static ParsedCommand parse(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ParsedCommand(CommandType.UNKNOWN, "");
        }
        String norm = rawText.toLowerCase(Locale.US)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (matchesAny(norm, "play", "play music", "resume music", "start music", "start the music")) {
            return new ParsedCommand(CommandType.PLAY_MUSIC, "");
        }
        if (matchesAny(norm, "pause", "pause music", "stop music", "stop the music")) {
            return new ParsedCommand(CommandType.PAUSE_MUSIC, "");
        }
        if (matchesAny(norm, "previous", "previous song", "previous track", "go back", "last song")) {
            return new ParsedCommand(CommandType.PREVIOUS_TRACK, "");
        }
        if (matchesAny(norm, "next", "next song", "next track", "skip", "skip song")) {
            return new ParsedCommand(CommandType.NEXT_TRACK, "");
        }
        if (matchesAny(norm, "volume up", "increase volume", "louder", "turn up volume")) {
            return new ParsedCommand(CommandType.VOLUME_UP, "");
        }
        if (matchesAny(norm, "volume down", "decrease volume", "lower volume", "lower the volume", "quieter")) {
            return new ParsedCommand(CommandType.VOLUME_DOWN, "");
        }
        if (matchesAny(norm, "where am i", "my location", "current location")) {
            return new ParsedCommand(CommandType.WHERE_AM_I, "");
        }
        if (matchesAny(norm, "start ride", "start ride recording", "record ride", "begin ride")) {
            return new ParsedCommand(CommandType.START_RIDE, "");
        }
        if (matchesAny(norm, "stop ride", "stop ride recording", "end ride", "finish ride")) {
            return new ParsedCommand(CommandType.STOP_RIDE, "");
        }
        if (matchesAny(norm, "battery", "battery status", "how much battery", "phone battery")) {
            return new ParsedCommand(CommandType.BATTERY_STATUS, "");
        }
        if (matchesAny(norm, "open music", "open music player", "show music")) {
            return new ParsedCommand(CommandType.OPEN_MUSIC, "");
        }
        if (matchesAny(norm, "open navigation", "open map", "open maps")) {
            return new ParsedCommand(CommandType.OPEN_NAVIGATION, "");
        }
        if (matchesAny(norm, "navigate home", "navigate to home", "take me home", "go home")) {
            return new ParsedCommand(CommandType.NAVIGATE_HOME, "home");
        }
        if (norm.startsWith("navigate to ")) {
            String target = norm.substring("navigate to ".length()).trim();
            if (!target.isEmpty()) {
                return new ParsedCommand(CommandType.NAVIGATE_SAVED, target);
            }
        }
        if (norm.startsWith("take me to ")) {
            String target = norm.substring("take me to ".length()).trim();
            if (!target.isEmpty()) {
                return new ParsedCommand(CommandType.NAVIGATE_SAVED, target);
            }
        }
        return new ParsedCommand(CommandType.UNKNOWN, "");
    }

    private static boolean matchesAny(String norm, String... candidates) {
        for (String c : candidates) {
            if (norm.equals(c)) return true;
        }
        return false;
    }
}
