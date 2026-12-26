package com.autosphere.simulation

import app.cash.turbine.test
import com.autosphere.diagnostics.AlertSeverity
import com.autosphere.diagnostics.VehicleAlertEvaluator
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleTelemetrySimulatorTest {

    @Test
    fun highwayLowTireScenarioTriggersCautionAlertAndCanFrames() = runTest {
        val simulator = VehicleTelemetrySimulator()
        simulator.status.test {
            val initial = awaitItem()
            assertEquals(DriveScenario.PARKED_SHOWROOM, initial.scenario)
            assertTrue(initial.activeAlerts.isEmpty())

            simulator.setScenario(DriveScenario.HIGHWAY_LOW_TIRE, epochMs = 1_000L)
            val highway = awaitItem()
            assertEquals(DriveScenario.HIGHWAY_LOW_TIRE, highway.scenario)
            assertTrue(highway.speedKmh > 90.0)
            assertEquals(VehicleAlertEvaluator.CODE_TPMS_FL, highway.activeAlerts.first().code)
            assertEquals(AlertSeverity.CAUTION, highway.activeAlerts.first().severity)
            assertEquals(5, highway.canFrames.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun openingDoorWhileDrivingTriggersCriticalAlert() {
        val simulator = VehicleTelemetrySimulator()
        simulator.setScenario(DriveScenario.CITY_CRUISE, epochMs = 2_000L)
        simulator.toggleDoor("FL", epochMs = 2_500L)
        val status = simulator.status.value
        assertEquals(VehicleAlertEvaluator.CODE_DOOR_MOVING, status.activeAlerts.first().code)
        assertEquals(AlertSeverity.CRITICAL, status.activeAlerts.first().severity)
    }

    @Test
    fun parkingGearForcesZeroSpeedAndRecordsTrace() {
        val simulator = VehicleTelemetrySimulator()
        simulator.setScenario(DriveScenario.CITY_CRUISE, epochMs = 1_000L)
        simulator.overrideGear(DriveGear.PARK, epochMs = 1_500L)
        assertEquals(0.0, simulator.status.value.speedKmh, 0.01)
        assertTrue(simulator.recordedTrace().size >= 2)
    }
}
