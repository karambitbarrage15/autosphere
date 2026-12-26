package com.autosphere.domain.voice

import com.autosphere.domain.profile.BrandIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun parsesClimateTemperatureAndClampsRange() {
        assertEquals(VoiceCommand.SetDriverTemp(21.5), VoiceCommandParser.parse("Set driver temp to 21.5"))
        assertEquals(VoiceCommand.SetDriverTemp(16.0), VoiceCommandParser.parse("Set temperature 12 degrees"))
        assertEquals(VoiceCommand.SetDriverTemp(30.0), VoiceCommandParser.parse("Make temperature 39 degrees"))
    }

    @Test
    fun parsesDefrostBrandAndMediaCommands() {
        assertEquals(VoiceCommand.SetRearDefrost(true), VoiceCommandParser.parse("Enable rear defrost"))
        assertEquals(VoiceCommand.SetRearDefrost(false), VoiceCommandParser.parse("Turn defrost off"))
        assertEquals(VoiceCommand.SwitchBrand(BrandIdentity.STUDIO_GOLD), VoiceCommandParser.parse("Switch to Studio Gold"))
        assertEquals(VoiceCommand.SwitchBrand(BrandIdentity.ELECTRIC_ICE), VoiceCommandParser.parse("Electric Ice theme"))
        assertEquals(VoiceCommand.NextTrack, VoiceCommandParser.parse("Next track"))
        assertEquals(VoiceCommand.TogglePlayPause, VoiceCommandParser.parse("Pause music"))
    }

    @Test
    fun unknownPhraseReturnsUnrecognized() {
        val result = VoiceCommandParser.parse("Order pizza")
        assertTrue(result is VoiceCommand.Unrecognized)
    }
}
