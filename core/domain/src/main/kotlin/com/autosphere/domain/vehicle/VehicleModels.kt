package com.autosphere.domain.vehicle

import com.autosphere.diagnostics.CanSignalFrame
import com.autosphere.diagnostics.VehicleAlert

enum class DriveGear { PARK, REVERSE, NEUTRAL, DRIVE }

enum class DriveScenario(val labelKey: String) {
    PARKED_SHOWROOM("scenario_parked"),
    CITY_CRUISE("scenario_city"),
    HIGHWAY_LOW_TIRE("scenario_highway_alert"),
    THERMAL_WARNING("scenario_thermal_alert"),
}

data class TirePressures(
    val frontLeftPsi: Double = 33.0,
    val frontRightPsi: Double = 33.0,
    val rearLeftPsi: Double = 32.5,
    val rearRightPsi: Double = 32.5,
)

data class DoorStates(
    val frontLeftOpen: Boolean = false,
    val frontRightOpen: Boolean = false,
    val rearLeftOpen: Boolean = false,
    val rearRightOpen: Boolean = false,
    val trunkOpen: Boolean = false,
) {
    val anyOpen: Boolean
        get() = frontLeftOpen || frontRightOpen || rearLeftOpen || rearRightOpen || trunkOpen
}

data class VehicleStatus(
    val timestampEpochMs: Long = 0L,
    val speedKmh: Double = 0.0,
    val gear: DriveGear = DriveGear.PARK,
    val batterySocPct: Int = 82,
    val batteryHealthPct: Int = 96,
    val estimatedRangeKm: Int = 340,
    val motorTempC: Double = 62.0,
    val outsideTempC: Double = 26.0,
    val tirePressures: TirePressures = TirePressures(),
    val doorStates: DoorStates = DoorStates(),
    val reverseDistanceCm: Int = 180,
    val scenario: DriveScenario = DriveScenario.PARKED_SHOWROOM,
    val activeAlerts: List<VehicleAlert> = emptyList(),
    val canFrames: List<CanSignalFrame> = emptyList(),
)

data class TelemetryReading(
    val id: Long = 0L,
    val timestampEpochMs: Long,
    val speedKmh: Double,
    val batterySocPct: Int,
    val rangeKm: Int,
    val motorTempC: Double,
    val tirePressures: TirePressures,
    val gear: DriveGear,
)

data class LoggedVehicleAlert(
    val id: Long,
    val code: String,
    val severityName: String,
    val messageKey: String,
    val measuredValue: Double,
    val thresholdValue: Double,
    val triggeredAtEpochMs: Long,
    val acknowledged: Boolean,
)
