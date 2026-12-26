package com.autosphere.domain.profile

import com.autosphere.audio.EqPreset
import com.autosphere.domain.climate.ClimateState

enum class BrandIdentity(val id: String, val defaultEq: EqPreset, val chimeBaseHz: Double) {
    STUDIO_GOLD("studio_gold", EqPreset.REFERENCE, 523.25),
    SPORT_CRIMSON("sport_crimson", EqPreset.DEEP_BASS, 440.0),
    ELECTRIC_ICE("electric_ice", EqPreset.VOCAL_CLARITY, 659.25),
}

enum class SpeedUnit { KMH, MPH }
enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

data class HmiUnitSystem(
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
)

enum class DriverProfileId(val storageKey: String, val isValet: Boolean = false) {
    DRIVER_A("driver_a"),
    DRIVER_B("driver_b"),
    VALET("valet", isValet = true),
}

data class DriverProfile(
    val id: DriverProfileId = DriverProfileId.DRIVER_A,
    val brandIdentity: BrandIdentity = BrandIdentity.STUDIO_GOLD,
    val units: HmiUnitSystem = HmiUnitSystem(),
    val eqPreset: EqPreset = EqPreset.REFERENCE,
    val focusX: Double = 0.0,
    val focusY: Double = 0.2,
    val sdvcSensitivity: Double = 0.65,
    val climateDefaults: ClimateState = ClimateState(),
    val localeTag: String = "en",
)

enum class SoundStagePreset(val focusX: Double, val focusY: Double) {
    ALL_SEATS(0.0, 0.0),
    DRIVER_FOCUS(-0.55, 0.55),
    REAR_LOUNGE(0.0, -0.65),
    STUDIO_REF(0.0, 0.28),
}
