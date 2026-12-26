package com.autosphere.domain.voice

import com.autosphere.domain.profile.BrandIdentity

sealed interface VoiceCommand {
    data class SetDriverTemp(val tempC: Double) : VoiceCommand
    data class SetRearDefrost(val enabled: Boolean) : VoiceCommand
    data class SwitchBrand(val brand: BrandIdentity) : VoiceCommand
    data object NextTrack : VoiceCommand
    data object TogglePlayPause : VoiceCommand
    data class Unrecognized(val rawPhrase: String) : VoiceCommand
}
