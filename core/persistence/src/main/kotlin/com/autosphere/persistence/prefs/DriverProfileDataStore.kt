package com.autosphere.persistence.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autosphere.audio.EqPreset
import com.autosphere.domain.climate.ClimateState
import com.autosphere.domain.climate.SeatHeatLevel
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.profile.DriverProfile
import com.autosphere.domain.profile.DriverProfileId
import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.profile.SpeedUnit
import com.autosphere.domain.profile.TemperatureUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.autoSphereDataStore: DataStore<Preferences> by preferencesDataStore(name = "autosphere_prefs")

class DriverProfileDataStore(private val context: Context) {

    private val activeProfileKey = stringPreferencesKey("active_profile_id")
    private val lockoutEnabledKey = booleanPreferencesKey("drive_lockout_enabled")
    private val localeKey = stringPreferencesKey("app_locale_tag")

    val activeProfile: Flow<DriverProfile> = context.autoSphereDataStore.data.map { prefs ->
        val id = DriverProfileId.entries.firstOrNull {
            it.storageKey == prefs[activeProfileKey]
        } ?: DriverProfileId.DRIVER_A
        readProfile(prefs, id)
    }

    val driveLockoutEnabled: Flow<Boolean> = context.autoSphereDataStore.data.map { prefs ->
        prefs[lockoutEnabledKey] ?: true
    }

    suspend fun setActiveProfile(profileId: DriverProfileId) {
        context.autoSphereDataStore.edit { prefs -> prefs[activeProfileKey] = profileId.storageKey }
    }

    suspend fun setDriveLockoutEnabled(enabled: Boolean) {
        context.autoSphereDataStore.edit { prefs -> prefs[lockoutEnabledKey] = enabled }
    }

    suspend fun setLocale(localeTag: String) {
        context.autoSphereDataStore.edit { prefs -> prefs[localeKey] = localeTag }
    }

    suspend fun updateActiveProfile(transform: (MutablePreferences, String) -> Unit) {
        context.autoSphereDataStore.edit { prefs ->
            val prefix = prefs[activeProfileKey] ?: DriverProfileId.DRIVER_A.storageKey
            transform(prefs, prefix)
        }
    }

    private fun readProfile(prefs: Preferences, id: DriverProfileId): DriverProfile {
        val p = id.storageKey
        val defaultBrand = defaultBrandFor(id)
        val defaultClimate = defaultClimateFor(id)

        val brand = BrandIdentity.entries.firstOrNull {
            it.id == prefs[stringPreferencesKey("${p}_brand")]
        } ?: defaultBrand
        val eq = EqPreset.entries.firstOrNull {
            it.name == prefs[stringPreferencesKey("${p}_eq")]
        } ?: brand.defaultEq
        val speedUnit = SpeedUnit.entries.firstOrNull {
            it.name == prefs[stringPreferencesKey("${p}_speed_unit")]
        } ?: if (id == DriverProfileId.DRIVER_B) SpeedUnit.MPH else SpeedUnit.KMH
        val tempUnit = TemperatureUnit.entries.firstOrNull {
            it.name == prefs[stringPreferencesKey("${p}_temp_unit")]
        } ?: if (id == DriverProfileId.DRIVER_B) TemperatureUnit.FAHRENHEIT else TemperatureUnit.CELSIUS

        val climate = ClimateState(
            driverTempC = prefs[doublePreferencesKey("${p}_drv_temp")] ?: defaultClimate.driverTempC,
            passengerTempC = prefs[doublePreferencesKey("${p}_pass_temp")] ?: defaultClimate.passengerTempC,
            syncZones = prefs[booleanPreferencesKey("${p}_sync")] ?: defaultClimate.syncZones,
            acEnabled = prefs[booleanPreferencesKey("${p}_ac")] ?: defaultClimate.acEnabled,
            autoMode = prefs[booleanPreferencesKey("${p}_auto")] ?: defaultClimate.autoMode,
            recirculationEnabled = prefs[booleanPreferencesKey("${p}_recirc")] ?: false,
            frontDefrostEnabled = prefs[booleanPreferencesKey("${p}_f_defrost")] ?: false,
            rearDefrostEnabled = prefs[booleanPreferencesKey("${p}_r_defrost")] ?: false,
            fanSpeed = prefs[intPreferencesKey("${p}_fan")] ?: defaultClimate.fanSpeed,
            driverSeatHeat = seatHeatFrom(prefs[intPreferencesKey("${p}_drv_seat")]),
            passengerSeatHeat = seatHeatFrom(prefs[intPreferencesKey("${p}_pass_seat")]),
        )

        return DriverProfile(
            id = id,
            brandIdentity = brand,
            units = HmiUnitSystem(speedUnit, tempUnit),
            eqPreset = eq,
            focusX = prefs[doublePreferencesKey("${p}_focus_x")] ?: if (id == DriverProfileId.DRIVER_B) -0.4 else 0.0,
            focusY = prefs[doublePreferencesKey("${p}_focus_y")] ?: if (id == DriverProfileId.DRIVER_B) 0.45 else 0.15,
            sdvcSensitivity = prefs[doublePreferencesKey("${p}_sdvc")] ?: 0.65,
            climateDefaults = climate,
            localeTag = prefs[localeKey] ?: "en",
        )
    }

    private fun seatHeatFrom(level: Int?): SeatHeatLevel =
        SeatHeatLevel.entries.firstOrNull { it.level == level } ?: SeatHeatLevel.OFF

    private fun defaultBrandFor(id: DriverProfileId): BrandIdentity = when (id) {
        DriverProfileId.DRIVER_A -> BrandIdentity.STUDIO_GOLD
        DriverProfileId.DRIVER_B -> BrandIdentity.ELECTRIC_ICE
        DriverProfileId.VALET -> BrandIdentity.SPORT_CRIMSON
    }

    private fun defaultClimateFor(id: DriverProfileId): ClimateState = when (id) {
        DriverProfileId.DRIVER_A -> ClimateState(driverTempC = 22.0, passengerTempC = 22.0, fanSpeed = 3)
        DriverProfileId.DRIVER_B -> ClimateState(driverTempC = 19.5, passengerTempC = 21.0, syncZones = false, fanSpeed = 4)
        DriverProfileId.VALET -> ClimateState(driverTempC = 21.0, passengerTempC = 21.0, fanSpeed = 2)
    }
}
