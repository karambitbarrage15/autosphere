package com.autosphere.simulation

import com.autosphere.domain.vehicle.DoorStates
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import com.autosphere.domain.vehicle.TirePressures

data class ScenarioBaseline(
    val scenario: DriveScenario,
    val baseSpeedKmh: Double,
    val speedAmplitudeKmh: Double,
    val gear: DriveGear,
    val batterySocPct: Int,
    val motorTempC: Double,
    val outsideTempC: Double,
    val tires: TirePressures,
    val doors: DoorStates = DoorStates(),
    val reverseDistanceCm: Int = 180,
)

object DriveScenarioCatalog {
    fun baselineFor(scenario: DriveScenario): ScenarioBaseline = when (scenario) {
        DriveScenario.PARKED_SHOWROOM -> ScenarioBaseline(
            scenario = scenario,
            baseSpeedKmh = 0.0,
            speedAmplitudeKmh = 0.0,
            gear = DriveGear.PARK,
            batterySocPct = 82,
            motorTempC = 54.0,
            outsideTempC = 24.0,
            tires = TirePressures(33.2, 33.0, 32.8, 32.6),
        )
        DriveScenario.CITY_CRUISE -> ScenarioBaseline(
            scenario = scenario,
            baseSpeedKmh = 46.0,
            speedAmplitudeKmh = 12.0,
            gear = DriveGear.DRIVE,
            batterySocPct = 76,
            motorTempC = 74.0,
            outsideTempC = 26.5,
            tires = TirePressures(33.0, 33.1, 32.5, 32.7),
        )
        DriveScenario.HIGHWAY_LOW_TIRE -> ScenarioBaseline(
            scenario = scenario,
            baseSpeedKmh = 108.0,
            speedAmplitudeKmh = 6.0,
            gear = DriveGear.DRIVE,
            batterySocPct = 61,
            motorTempC = 86.0,
            outsideTempC = 29.0,
            tires = TirePressures(frontLeftPsi = 25.4, frontRightPsi = 32.8, rearLeftPsi = 32.4, rearRightPsi = 32.5),
        )
        DriveScenario.THERMAL_WARNING -> ScenarioBaseline(
            scenario = scenario,
            baseSpeedKmh = 92.0,
            speedAmplitudeKmh = 5.0,
            gear = DriveGear.DRIVE,
            batterySocPct = 17,
            motorTempC = 101.5,
            outsideTempC = 38.0,
            tires = TirePressures(32.0, 32.2, 31.8, 31.9),
        )
    }
}
