package com.autosphere.hmi.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.domain.profile.DriverDistractionPolicy
import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import com.autosphere.domain.vehicle.LoggedVehicleAlert
import com.autosphere.domain.vehicle.TelemetryReading
import com.autosphere.domain.vehicle.VehicleStatus
import com.autosphere.persistence.export.CsvAlertExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class VehicleUiState(
    val status: VehicleStatus = VehicleStatus(),
    val alerts: List<LoggedVehicleAlert> = emptyList(),
    val readings: List<TelemetryReading> = emptyList(),
    val units: HmiUnitSystem = HmiUnitSystem(),
    val doorToggleLocked: Boolean = false,
)

@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    profileRepository: ProfileRepository,
    private val csvAlertExporter: CsvAlertExporter,
) : ViewModel() {

    val uiState: StateFlow<VehicleUiState> = combine(
        vehicleRepository.vehicleStatus,
        vehicleRepository.observeAlertLog(),
        vehicleRepository.observeRecentReadings(40),
        profileRepository.activeProfile,
        profileRepository.driveLockoutEnabled,
    ) { status, alerts, readings, profile, lockoutEnabled ->
        val restriction = DriverDistractionPolicy.evaluate(status.speedKmh, status.gear, profile.id, lockoutEnabled)
        VehicleUiState(status, alerts, readings, profile.units, restriction.doorToggleLocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), VehicleUiState())

    fun setScenario(scenario: DriveScenario) = viewModelScope.launch { vehicleRepository.setScenario(scenario) }
    fun overrideSpeed(kmh: Double) = viewModelScope.launch { vehicleRepository.overrideSpeed(kmh) }
    fun overrideGear(gear: DriveGear) = viewModelScope.launch { vehicleRepository.overrideGear(gear) }
    fun overrideFlTirePsi(psi: Double) = viewModelScope.launch { vehicleRepository.overrideFrontLeftTirePsi(psi) }
    fun overrideMotorTemp(tempC: Double) = viewModelScope.launch { vehicleRepository.overrideMotorTemp(tempC) }
    fun toggleDoor(doorKey: String) = viewModelScope.launch { vehicleRepository.toggleDoor(doorKey) }
    fun acknowledgeAlert(alertId: Long) = viewModelScope.launch { vehicleRepository.acknowledgeAlert(alertId) }
    fun replayLastTrace() = viewModelScope.launch { vehicleRepository.replayLastTrace() }

    suspend fun exportAlertsCsv(exportDir: File): Result<File> = withContext(Dispatchers.IO) {
        csvAlertExporter.writeToDirectory(exportDir, "autosphere_alerts.csv", uiState.value.alerts)
    }
}
