package com.autosphere.hmi.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.climate.UpdateCabinTemperatureUseCase
import com.autosphere.domain.media.PlaybackSnapshot
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.repositories.ClimateRepository
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.domain.vehicle.VehicleStatus
import com.autosphere.hmi.media.PlaybackCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val vehicle: VehicleStatus = VehicleStatus(),
    val climate: ClimateState = ClimateState(),
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val profile: DriverProfile = DriverProfile(),
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    vehicleRepository: VehicleRepository,
    climateRepository: ClimateRepository,
    profileRepository: ProfileRepository,
    private val updateCabinTempUseCase: UpdateCabinTemperatureUseCase,
    private val playbackCoordinator: PlaybackCoordinator,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        vehicleRepository.vehicleStatus,
        climateRepository.climateState,
        playbackCoordinator.snapshot,
        profileRepository.activeProfile,
    ) { vehicle, climate, playback, profile ->
        DashboardUiState(vehicle, climate, playback, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DashboardUiState())

    fun adjustDriverTemp(deltaC: Double) {
        viewModelScope.launch { updateCabinTempUseCase.adjustDriverBy(deltaC) }
    }

    fun togglePlayPause() = playbackCoordinator.togglePlayPause()
    fun nextTrack() = playbackCoordinator.nextTrack()
}
