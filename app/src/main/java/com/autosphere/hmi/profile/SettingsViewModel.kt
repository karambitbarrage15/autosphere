package com.autosphere.hmi.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.profile.DriverDistractionPolicy
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.profile.SpeedUnit
import com.autosphere.domain.profile.TemperatureUnit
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

data class SettingsUiState(
    val profile: DriverProfile = DriverProfile(),
    val lockoutEnabled: Boolean = true,
    val brandLocked: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    vehicleRepository: VehicleRepository,
    private val playbackCoordinator: PlaybackCoordinator,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        profileRepository.activeProfile,
        profileRepository.driveLockoutEnabled,
        vehicleRepository.vehicleStatus,
    ) { profile, lockoutEnabled, vehicle ->
        val restriction = DriverDistractionPolicy.evaluate(vehicle.speedKmh, vehicle.gear, profile.id, lockoutEnabled)
        SettingsUiState(profile, lockoutEnabled, restriction.brandThemeLocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SettingsUiState())

    fun selectBrand(identity: BrandIdentity) {
        viewModelScope.launch {
            profileRepository.updateBrandIdentity(identity)
            playbackCoordinator.triggerBrandChime(identity, "Brand switch preview")
        }
    }

    fun selectMetric() {
        viewModelScope.launch { profileRepository.updateUnits(HmiUnitSystem(SpeedUnit.KMH, TemperatureUnit.CELSIUS)) }
    }

    fun selectImperial() {
        viewModelScope.launch { profileRepository.updateUnits(HmiUnitSystem(SpeedUnit.MPH, TemperatureUnit.FAHRENHEIT)) }
    }

    fun setDriveLockout(enabled: Boolean) {
        viewModelScope.launch { profileRepository.setDriveLockoutEnabled(enabled) }
    }

    fun setLocale(tag: String) {
        viewModelScope.launch { profileRepository.updateLocale(tag) }
    }
}
