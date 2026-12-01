package com.achudh.hnesscompanion.media;

import android.graphics.Bitmap;
import android.media.session.PlaybackState;
import android.os.SystemClock;

/**
 * UI state snapshot for the active media session on this phone.
 */
public final class MusicUiState {

    public enum Status {
        ACCESS_NEEDED,
        NO_SESSION,
        PLAYING,
        PAUSED,
        BUFFERING,
        STOPPED
    }

    public Status status = Status.NO_SESSION;
    public String title = "";
    public String artist = "";
    public String album = "";
    public Bitmap artwork = null;
    public String packageName = "";
    public String appLabel = "";
    public String audioRouteLabel = "Phone speaker";

    public long durationMs = 0L;
    public long positionMs = 0L;
    public long lastPositionUpdateElapsedMs = 0L;
    public float playbackSpeed = 1.0f;

    public boolean canPlayPause = true;
    public boolean canSkipNext = false;
    public boolean canSkipPrevious = false;
    public boolean canSeek = false;
    public boolean supportsShuffle = false;
    public boolean supportsRepeat = false;
    public int shuffleMode = 0;
    public int repeatMode = 0;

    public boolean isUsingLastKnownCache = false;

    public static long computeInterpolatedPosition(long basePosMs, long lastUpdateElapsedMs,
                                                   float speed, boolean isPlaying,
                                                   long nowElapsedMs, long durationMs) {
        long pos = basePosMs;
        if (isPlaying && lastUpdateElapsedMs > 0L && nowElapsedMs > lastUpdateElapsedMs) {
            long delta = nowElapsedMs - lastUpdateElapsedMs;
            pos += Math.round(delta * Math.max(0f, speed));
        }
        if (pos < 0L) pos = 0L;
        if (durationMs > 0L && pos > durationMs) pos = durationMs;
        return pos;
    }

    public long getCurrentPositionMs() {
        return computeInterpolatedPosition(
                positionMs,
                lastPositionUpdateElapsedMs,
                playbackSpeed,
                status == Status.PLAYING,
                SystemClock.elapsedRealtime(),
                durationMs
        );
    }

    public static Status mapPlaybackState(int state) {
        switch (state) {
            case PlaybackState.STATE_PLAYING:
                return Status.PLAYING;
            case PlaybackState.STATE_PAUSED:
                return Status.PAUSED;
            case PlaybackState.STATE_BUFFERING:
            case PlaybackState.STATE_CONNECTING:
                return Status.BUFFERING;
            case PlaybackState.STATE_STOPPED:
            case PlaybackState.STATE_NONE:
                return Status.STOPPED;
            default:
                return Status.PAUSED;
        }
    }
}
