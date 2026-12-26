package com.autosphere.hmi.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.diagnostics.VehicleAlert
import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.climate.UpdateCabinTemperatureUseCase
import com.autosphere.domain.media.PlaybackSnapshot
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.profile.DistractionRestrictionState
import com.autosphere.domain.profile.DriverDistractionPolicy
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.profile.DriverProfileId
import com.autosphere.domain.repositories.ClimateRepository
import com.autosphere.domain.repositories.MediaRepository
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import com.autosphere.domain.vehicle.VehicleStatus
import com.autosphere.domain.voice.VoiceCommand
import com.autosphere.domain.voice.VoiceCommandParser
import com.autosphere.hmi.media.PlaybackCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShellUiState(
    val vehicle: VehicleStatus = VehicleStatus(),
    val climate: ClimateState = ClimateState(),
    val profile: DriverProfile = DriverProfile(),
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val restriction: DistractionRestrictionState = DriverDistractionPolicy.evaluate(0.0, DriveGear.PARK, DriverProfileId.DRIVER_A),
) {
    val topAlert: VehicleAlert? get() = vehicle.activeAlerts.firstOrNull()
}

@HiltViewModel
class ShellViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val climateRepository: ClimateRepository,
    private val profileRepository: ProfileRepository,
    private val mediaRepository: MediaRepository,
    private val updateCabinTempUseCase: UpdateCabinTemperatureUseCase,
    private val playbackCoordinator: PlaybackCoordinator,
) : ViewModel() {

    private var lastTopAlertCode: String? = null
    private var lastReverseState: Boolean = false

    val uiState: StateFlow<ShellUiState> = combine(
        vehicleRepository.vehicleStatus,
        climateRepository.climateState,
        profileRepository.activeProfile,
        playbackCoordinator.snapshot,
        profileRepository.driveLockoutEnabled,
    ) { vehicle, climate, profile, playback, lockoutEnabled ->
        val restriction = DriverDistractionPolicy.evaluate(
            speedKmh = vehicle.speedKmh,
            gear = vehicle.gear,
            profileId = profile.id,
            lockoutToggleEnabled = lockoutEnabled,
        )
        handleSafetyChimeAndReverse(vehicle, profile.brandIdentity, restriction.showReverseOverlay)
        ShellUiState(vehicle, climate, profile, playback, restriction)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ShellUiState(),
    )

    private val _lastVoiceFeedback = MutableStateFlow<String?>(null)
    val lastVoiceFeedback: StateFlow<String?> = _lastVoiceFeedback

    private fun handleSafetyChimeAndReverse(vehicle: VehicleStatus, brand: BrandIdentity, inReverse: Boolean) {
        if (inReverse != lastReverseState) {
            lastReverseState = inReverse
            playbackCoordinator.setReverseSensorFocus(inReverse)
        }
        val topAlert = vehicle.activeAlerts.firstOrNull()
        val nextCode = if (topAlert?.severity?.triggersSafetyChime() == true) topAlert.code else null
        if (nextCode != null && nextCode != lastTopAlertCode) {
            playbackCoordinator.triggerBrandChime(brand, nextCode)
        }
        lastTopAlertCode = nextCode
    }

    fun cycleScenario() {
        val values = DriveScenario.entries
        val current = vehicleRepository.vehicleStatus.value.scenario
        val next = values[(current.ordinal + 1) % values.size]
        viewModelScope.launch { vehicleRepository.setScenario(next) }
    }

    fun toggleBluetooth() {
        viewModelScope.launch {
            mediaRepository.setBluetoothConnected(!mediaRepository.routeState.value.bluetoothConnected)
        }
    }

    fun adjustDriverTemp(deltaC: Double) {
        viewModelScope.launch { updateCabinTempUseCase.adjustDriverBy(deltaC) }
    }

    fun togglePlayPause() = playbackCoordinator.togglePlayPause()

    fun nextTrack() = playbackCoordinator.nextTrack()

    fun switchProfile(profileId: DriverProfileId) {
        viewModelScope.launch {
            profileRepository.switchProfile(profileId)
        }
    }

    fun shiftToPark() {
        viewModelScope.launch { vehicleRepository.overrideGear(DriveGear.PARK) }
    }

    fun executeVoicePhrase(phrase: String) {
        viewModelScope.launch {
            playbackCoordinator.runWithVoiceFocus(phrase) {
                delay(700L)
                when (val cmd = VoiceCommandParser.parse(phrase)) {
                    is VoiceCommand.SetDriverTemp -> {
                        updateCabinTempUseCase.setDriverExact(cmd.tempC)
                        _lastVoiceFeedback.value = "Driver temp set to ${cmd.tempC}°C"
                    }
                    is VoiceCommand.SetRearDefrost -> {
                        climateRepository.setRearDefrost(cmd.enabled)
                        _lastVoiceFeedback.value = "Rear defrost ${if (cmd.enabled) "ON" else "OFF"}"
                    }
                    is VoiceCommand.SwitchBrand -> {
                        if (!profileRepository.activeProfile.value.id.isValet) {
                            profileRepository.updateBrandIdentity(cmd.brand)
                            _lastVoiceFeedback.value = "Switched to ${cmd.brand.name}"
                        } else {
                            _lastVoiceFeedback.value = "Locked in Valet Mode"
                        }
                    }
                    VoiceCommand.NextTrack -> {
                        playbackCoordinator.nextTrack()
                        _lastVoiceFeedback.value = "Skipped to next track"
                    }
                    VoiceCommand.TogglePlayPause -> {
                        playbackCoordinator.togglePlayPause()
                        _lastVoiceFeedback.value = "Toggled playback"
                    }
                    is VoiceCommand.Unrecognized -> {
                        _lastVoiceFeedback.value = "Command not recognized"
                    }
                }
                delay(350L)
            }
        }
    }
}
