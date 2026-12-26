package com.autosphere.hmi.soundstage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.audio.EqPreset
import com.autosphere.audio.SpeakerGainMatrix
import com.autosphere.domain.profile.DriverDistractionPolicy
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.profile.SoundStagePreset
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.hmi.media.PlaybackCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SoundStageUiState(
    val profile: DriverProfile = DriverProfile(),
    val matrix: SpeakerGainMatrix? = null,
    val sdvcBoostDb: Double = 0.0,
    val noiseFloorDba: Double = 46.0,
    val editingLocked: Boolean = false,
)

@HiltViewModel
class SoundStageViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    vehicleRepository: VehicleRepository,
    private val playbackCoordinator: PlaybackCoordinator,
) : ViewModel() {

    val uiState: StateFlow<SoundStageUiState> = combine(
        profileRepository.activeProfile,
        playbackCoordinator.speakerMatrix,
        playbackCoordinator.snapshot,
        vehicleRepository.vehicleStatus,
        profileRepository.driveLockoutEnabled,
    ) { profile, matrix, snap, vehicle, lockoutEnabled ->
        val restriction = DriverDistractionPolicy.evaluate(vehicle.speedKmh, vehicle.gear, profile.id, lockoutEnabled)
        SoundStageUiState(
            profile = profile,
            matrix = matrix,
            sdvcBoostDb = snap.sdvcBoostDb,
            noiseFloorDba = snap.estimatedNoiseDba,
            editingLocked = restriction.eqEditingLocked,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SoundStageUiState())

    fun updateFocus(x: Double, y: Double) {
        viewModelScope.launch { profileRepository.updateSoundFocus(x, y) }
    }

    fun applyStagePreset(preset: SoundStagePreset) {
        viewModelScope.launch { profileRepository.updateSoundFocus(preset.focusX, preset.focusY) }
    }

    fun selectEqPreset(preset: EqPreset) {
        viewModelScope.launch { profileRepository.updateEqPreset(preset) }
    }

    fun setSdvcSensitivity(sensitivity: Double) {
        viewModelScope.launch { profileRepository.updateSdvcSensitivity(sensitivity) }
    }

    fun previewBrandChime() {
        playbackCoordinator.triggerBrandChime(profileRepository.activeProfile.value.brandIdentity, "Brand chime preview")
    }
}
