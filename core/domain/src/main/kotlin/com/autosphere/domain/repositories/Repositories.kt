package com.autosphere.domain.repositories

import com.autosphere.audio.EqPreset
import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.climate.SeatHeatLevel
import com.autosphere.domain.media.AudioRouteState
import com.autosphere.domain.media.Track
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.profile.DriverProfileId
import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import com.autosphere.domain.vehicle.LoggedVehicleAlert
import com.autosphere.domain.vehicle.TelemetryReading
import com.autosphere.domain.vehicle.VehicleStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface VehicleRepository {
    val vehicleStatus: StateFlow<VehicleStatus>
    fun observeAlertLog(): Flow<List<LoggedVehicleAlert>>
    fun observeRecentReadings(limit: Int = 40): Flow<List<TelemetryReading>>
    suspend fun setScenario(scenario: DriveScenario)
    suspend fun overrideSpeed(speedKmh: Double)
    suspend fun overrideGear(gear: DriveGear)
    suspend fun overrideFrontLeftTirePsi(psi: Double)
    suspend fun overrideMotorTemp(tempC: Double)
    suspend fun toggleDoor(doorKey: String)
    suspend fun acknowledgeAlert(alertId: Long)
    suspend fun replayLastTrace()
}

interface ClimateRepository {
    val climateState: StateFlow<ClimateState>
    suspend fun setDriverTemp(tempC: Double)
    suspend fun setPassengerTemp(tempC: Double)
    suspend fun toggleSyncZones()
    suspend fun toggleAc()
    suspend fun toggleAuto()
    suspend fun toggleRecirculation()
    suspend fun setFrontDefrost(enabled: Boolean)
    suspend fun setRearDefrost(enabled: Boolean)
    suspend fun setFanSpeed(speed: Int)
    suspend fun cycleDriverSeatHeat()
    suspend fun cyclePassengerSeatHeat()
    suspend fun applyDefaults(state: ClimateState)
}

interface MediaRepository {
    fun observeTracks(): Flow<List<Track>>
    val routeState: StateFlow<AudioRouteState>
    suspend fun setBluetoothConnected(connected: Boolean)
}

interface ProfileRepository {
    val activeProfile: StateFlow<DriverProfile>
    val driveLockoutEnabled: StateFlow<Boolean>
    suspend fun switchProfile(profileId: DriverProfileId)
    suspend fun updateBrandIdentity(brandIdentity: BrandIdentity)
    suspend fun updateUnits(units: HmiUnitSystem)
    suspend fun updateEqPreset(eqPreset: EqPreset)
    suspend fun updateSoundFocus(focusX: Double, focusY: Double)
    suspend fun updateSdvcSensitivity(sensitivity: Double)
    suspend fun updateLocale(localeTag: String)
    suspend fun setDriveLockoutEnabled(enabled: Boolean)
}
