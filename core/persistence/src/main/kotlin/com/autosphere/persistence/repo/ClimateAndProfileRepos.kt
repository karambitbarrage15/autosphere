package com.autosphere.persistence.repo

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.autosphere.audio.EqPreset
import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.profile.DriverProfileId
import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.repositories.ClimateRepository
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.persistence.prefs.DriverProfileDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DataStoreProfileRepository(
    private val dataStore: DriverProfileDataStore,
    scope: CoroutineScope,
) : ProfileRepository {

    override val activeProfile: StateFlow<DriverProfile> = dataStore.activeProfile.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = DriverProfile(),
    )

    override val driveLockoutEnabled: StateFlow<Boolean> = dataStore.driveLockoutEnabled.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = true,
    )

    override suspend fun switchProfile(profileId: DriverProfileId) {
        dataStore.setActiveProfile(profileId)
    }

    override suspend fun updateBrandIdentity(brandIdentity: BrandIdentity) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[stringPreferencesKey("${p}_brand")] = brandIdentity.id
            prefs[stringPreferencesKey("${p}_eq")] = brandIdentity.defaultEq.name
        }
    }

    override suspend fun updateUnits(units: HmiUnitSystem) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[stringPreferencesKey("${p}_speed_unit")] = units.speedUnit.name
            prefs[stringPreferencesKey("${p}_temp_unit")] = units.temperatureUnit.name
        }
    }

    override suspend fun updateEqPreset(eqPreset: EqPreset) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[stringPreferencesKey("${p}_eq")] = eqPreset.name
        }
    }

    override suspend fun updateSoundFocus(focusX: Double, focusY: Double) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[doublePreferencesKey("${p}_focus_x")] = focusX.coerceIn(-1.0, 1.0)
            prefs[doublePreferencesKey("${p}_focus_y")] = focusY.coerceIn(-1.0, 1.0)
        }
    }

    override suspend fun updateSdvcSensitivity(sensitivity: Double) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[doublePreferencesKey("${p}_sdvc")] = sensitivity.coerceIn(0.0, 1.0)
        }
    }

    override suspend fun updateLocale(localeTag: String) {
        dataStore.setLocale(localeTag)
    }

    override suspend fun setDriveLockoutEnabled(enabled: Boolean) {
        dataStore.setDriveLockoutEnabled(enabled)
    }
}

class DataStoreClimateRepository(
    private val dataStore: DriverProfileDataStore,
    scope: CoroutineScope,
) : ClimateRepository {

    override val climateState: StateFlow<ClimateState> = dataStore.activeProfile
        .map { it.climateDefaults }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = ClimateState(),
        )

    override suspend fun setDriverTemp(tempC: Double) {
        val clamped = ClimateState.clampTemp(tempC)
        dataStore.updateActiveProfile { prefs, p ->
            prefs[doublePreferencesKey("${p}_drv_temp")] = clamped
            val sync = prefs[booleanPreferencesKey("${p}_sync")] ?: true
            if (sync) {
                prefs[doublePreferencesKey("${p}_pass_temp")] = clamped
            }
        }
    }

    override suspend fun setPassengerTemp(tempC: Double) {
        val clamped = ClimateState.clampTemp(tempC)
        dataStore.updateActiveProfile { prefs, p ->
            prefs[doublePreferencesKey("${p}_pass_temp")] = clamped
            prefs[booleanPreferencesKey("${p}_sync")] = false
        }
    }

    override suspend fun toggleSyncZones() {
        val current = climateState.value
        val nextSync = !current.syncZones
        dataStore.updateActiveProfile { prefs, p ->
            prefs[booleanPreferencesKey("${p}_sync")] = nextSync
            if (nextSync) {
                prefs[doublePreferencesKey("${p}_pass_temp")] = current.driverTempC
            }
        }
    }

    override suspend fun toggleAc() {
        val next = !climateState.value.acEnabled
        dataStore.updateActiveProfile { prefs, p -> prefs[booleanPreferencesKey("${p}_ac")] = next }
    }

    override suspend fun toggleAuto() {
        val next = !climateState.value.autoMode
        dataStore.updateActiveProfile { prefs, p -> prefs[booleanPreferencesKey("${p}_auto")] = next }
    }

    override suspend fun toggleRecirculation() {
        val next = !climateState.value.recirculationEnabled
        dataStore.updateActiveProfile { prefs, p -> prefs[booleanPreferencesKey("${p}_recirc")] = next }
    }

    override suspend fun setFrontDefrost(enabled: Boolean) {
        dataStore.updateActiveProfile { prefs, p -> prefs[booleanPreferencesKey("${p}_f_defrost")] = enabled }
    }

    override suspend fun setRearDefrost(enabled: Boolean) {
        dataStore.updateActiveProfile { prefs, p -> prefs[booleanPreferencesKey("${p}_r_defrost")] = enabled }
    }

    override suspend fun setFanSpeed(speed: Int) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[intPreferencesKey("${p}_fan")] = ClimateState.clampFan(speed)
            prefs[booleanPreferencesKey("${p}_auto")] = false
        }
    }

    override suspend fun cycleDriverSeatHeat() {
        val next = climateState.value.driverSeatHeat.next()
        dataStore.updateActiveProfile { prefs, p -> prefs[intPreferencesKey("${p}_drv_seat")] = next.level }
    }

    override suspend fun cyclePassengerSeatHeat() {
        val next = climateState.value.passengerSeatHeat.next()
        dataStore.updateActiveProfile { prefs, p -> prefs[intPreferencesKey("${p}_pass_seat")] = next.level }
    }

    override suspend fun applyDefaults(state: ClimateState) {
        dataStore.updateActiveProfile { prefs, p ->
            prefs[doublePreferencesKey("${p}_drv_temp")] = ClimateState.clampTemp(state.driverTempC)
            prefs[doublePreferencesKey("${p}_pass_temp")] = ClimateState.clampTemp(state.passengerTempC)
            prefs[booleanPreferencesKey("${p}_sync")] = state.syncZones
            prefs[booleanPreferencesKey("${p}_ac")] = state.acEnabled
            prefs[booleanPreferencesKey("${p}_auto")] = state.autoMode
            prefs[booleanPreferencesKey("${p}_recirc")] = state.recirculationEnabled
            prefs[booleanPreferencesKey("${p}_f_defrost")] = state.frontDefrostEnabled
            prefs[booleanPreferencesKey("${p}_r_defrost")] = state.rearDefrostEnabled
            prefs[intPreferencesKey("${p}_fan")] = ClimateState.clampFan(state.fanSpeed)
            prefs[intPreferencesKey("${p}_drv_seat")] = state.driverSeatHeat.level
            prefs[intPreferencesKey("${p}_pass_seat")] = state.passengerSeatHeat.level
        }
    }
}
