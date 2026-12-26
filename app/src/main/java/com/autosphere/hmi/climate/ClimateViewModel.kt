package com.autosphere.hmi.climate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.climate.UpdateCabinTemperatureUseCase
import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.repositories.ClimateRepository
import com.autosphere.domain.repositories.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ClimateUiState(
    val climate: ClimateState = ClimateState(),
    val units: HmiUnitSystem = HmiUnitSystem(),
)

@HiltViewModel
class ClimateViewModel @Inject constructor(
    private val climateRepository: ClimateRepository,
    profileRepository: ProfileRepository,
    private val updateCabinTempUseCase: UpdateCabinTemperatureUseCase,
) : ViewModel() {

    val uiState: StateFlow<ClimateUiState> = combine(
        climateRepository.climateState,
        profileRepository.activeProfile,
    ) { climate, profile ->
        ClimateUiState(climate, profile.units)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ClimateUiState())

    fun adjustDriver(deltaC: Double) = viewModelScope.launch { updateCabinTempUseCase.adjustDriverBy(deltaC) }
    fun adjustPassenger(deltaC: Double) = viewModelScope.launch { updateCabinTempUseCase.adjustPassengerBy(deltaC) }
    fun toggleSync() = viewModelScope.launch { climateRepository.toggleSyncZones() }
    fun toggleAc() = viewModelScope.launch { climateRepository.toggleAc() }
    fun toggleAuto() = viewModelScope.launch { climateRepository.toggleAuto() }
    fun toggleRecirc() = viewModelScope.launch { climateRepository.toggleRecirculation() }
    fun toggleFrontDefrost() = viewModelScope.launch {
        climateRepository.setFrontDefrost(!climateRepository.climateState.value.frontDefrostEnabled)
    }
    fun toggleRearDefrost() = viewModelScope.launch {
        climateRepository.setRearDefrost(!climateRepository.climateState.value.rearDefrostEnabled)
    }
    fun setFanSpeed(speed: Int) = viewModelScope.launch { climateRepository.setFanSpeed(speed) }
    fun cycleDriverSeatHeat() = viewModelScope.launch { climateRepository.cycleDriverSeatHeat() }
    fun cyclePassengerSeatHeat() = viewModelScope.launch { climateRepository.cyclePassengerSeatHeat() }
}
