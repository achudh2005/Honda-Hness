package com.achudh.hnesscompanion.media;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MusicUiStateTest {

    @Test
    public void computeInterpolatedPosition_advancesWhenPlaying() {
        long pos = MusicUiState.computeInterpolatedPosition(
                10_000L, 1_000L, 1.0f, true, 3_500L, 120_000L);
        assertEquals(12_500L, pos);
    }

    @Test
    public void computeInterpolatedPosition_doesNotAdvanceWhenPaused() {
        long pos = MusicUiState.computeInterpolatedPosition(
                10_000L, 1_000L, 1.0f, false, 3_500L, 120_000L);
        assertEquals(10_000L, pos);
    }

    @Test
    public void computeInterpolatedPosition_clampsToDuration() {
        long pos = MusicUiState.computeInterpolatedPosition(
                118_000L, 1_000L, 1.0f, true, 10_000L, 120_000L);
        assertEquals(120_000L, pos);
    }

    @Test
    public void knownMusicApps_resolvesDisplayNames() {
        assertEquals("Spotify", KnownMusicApps.getDisplayName("com.spotify.music"));
        assertEquals("YouTube Music", KnownMusicApps.getDisplayName("com.google.android.apps.youtube.music"));
    }
}
