package com.autosphere.domain.voice

import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.profile.BrandIdentity

/**
 * Deterministic offline intent parser for demo voice commands.
 * Requires zero microphone permissions or cloud API calls.
 */
object VoiceCommandParser {
    private val tempRegex = Regex("""(\d{2}(?:\.\d)?)""")

    fun parse(rawPhrase: String): VoiceCommand {
        val normalized = rawPhrase.trim().lowercase()
        if (normalized.isEmpty()) {
            return VoiceCommand.Unrecognized(rawPhrase)
        }
        if ("defrost" in normalized) {
            val enable = "off" !in normalized && "disable" !in normalized
            return VoiceCommand.SetRearDefrost(enable)
        }
        if ("temp" in normalized || "temperature" in normalized || "degree" in normalized) {
            val parsed = tempRegex.find(normalized)?.value?.toDoubleOrNull()
            if (parsed != null) {
                return VoiceCommand.SetDriverTemp(ClimateState.clampTemp(parsed))
            }
        }
        if ("gold" in normalized || "studio" in normalized) {
            return VoiceCommand.SwitchBrand(BrandIdentity.STUDIO_GOLD)
        }
        if ("crimson" in normalized || "sport" in normalized) {
            return VoiceCommand.SwitchBrand(BrandIdentity.SPORT_CRIMSON)
        }
        if ("ice" in normalized || "electric" in normalized) {
            return VoiceCommand.SwitchBrand(BrandIdentity.ELECTRIC_ICE)
        }
        if ("next" in normalized || "skip" in normalized) {
            return VoiceCommand.NextTrack
        }
        if ("play" in normalized || "pause" in normalized || "music" in normalized) {
            return VoiceCommand.TogglePlayPause
        }
        return VoiceCommand.Unrecognized(rawPhrase)
    }
}
