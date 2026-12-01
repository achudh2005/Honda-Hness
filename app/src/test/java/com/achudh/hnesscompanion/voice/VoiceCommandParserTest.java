package com.achudh.hnesscompanion.voice;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class VoiceCommandParserTest {

    @Test
    public void parse_recognizesMusicAndVolumeCommandsWithoutConfirm() {
        VoiceCommandParser.ParsedCommand play = VoiceCommandParser.parse("Play music!");
        assertEquals(VoiceCommandParser.CommandType.PLAY_MUSIC, play.type);
        assertFalse(play.type.requiresConfirmation);

        VoiceCommandParser.ParsedCommand prev = VoiceCommandParser.parse("previous song");
        assertEquals(VoiceCommandParser.CommandType.PREVIOUS_TRACK, prev.type);

        VoiceCommandParser.ParsedCommand vol = VoiceCommandParser.parse("Lower the volume");
        assertEquals(VoiceCommandParser.CommandType.VOLUME_DOWN, vol.type);
    }

    @Test
    public void parse_recognizesNavigationAndRideCommandsWithConfirm() {
        VoiceCommandParser.ParsedCommand home = VoiceCommandParser.parse("Take me home");
        assertEquals(VoiceCommandParser.CommandType.NAVIGATE_HOME, home.type);
        assertTrue(home.type.requiresConfirmation);

        VoiceCommandParser.ParsedCommand work = VoiceCommandParser.parse("Navigate to work");
        assertEquals(VoiceCommandParser.CommandType.NAVIGATE_SAVED, work.type);
        assertEquals("work", work.targetName);
        assertTrue(work.type.requiresConfirmation);

        VoiceCommandParser.ParsedCommand ride = VoiceCommandParser.parse("Start ride");
        assertEquals(VoiceCommandParser.CommandType.START_RIDE, ride.type);
        assertTrue(ride.type.requiresConfirmation);
    }

    @Test
    public void parse_returnsUnknownForGibberish() {
        assertEquals(VoiceCommandParser.CommandType.UNKNOWN,
                VoiceCommandParser.parse("tell me a joke").type);
    }
}
