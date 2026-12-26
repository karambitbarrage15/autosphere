package com.autosphere.simulation

import com.autosphere.diagnostics.DiagnosticThresholds
import com.autosphere.diagnostics.VehicleAlertEvaluator
import com.autosphere.domain.vehicle.DoorStates
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import com.autosphere.domain.vehicle.TirePressures
import com.autosphere.domain.vehicle.VehicleStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Deterministic simulated telemetry generator with scenario presets, manual overrides,
 * hysteresis-backed alert evaluation, and drive-trace replay support.
 */
class VehicleTelemetrySimulator(
    private val alertEvaluator: VehicleAlertEvaluator = VehicleAlertEvaluator(),
    private val thresholds: DiagnosticThresholds = DiagnosticThresholds.evDefaults(),
    private val traceRecorder: DriveTraceRecorder = DriveTraceRecorder(),
) {
    private var activeScenario: DriveScenario = DriveScenario.PARKED_SHOWROOM
    private var speedOverrideKmh: Double? = null
    private var gearOverride: DriveGear? = null
    private var flPsiOverride: Double? = null
    private var motorTempOverrideC: Double? = null
    private var doors: DoorStates = DoorStates()
    private var valetModeActive: Boolean = false
    private var driverTempForCanC: Double = 22.0
    private var tickCount: Long = 0L
    private var activeAlertCodes: Set<String> = emptySet()

    private val _status = MutableStateFlow(computeSnapshot(epochMs = 0L))
    val status: StateFlow<VehicleStatus> = _status.asStateFlow()

    fun setScenario(scenario: DriveScenario, epochMs: Long = System.currentTimeMillis()) {
        activeScenario = scenario
        speedOverrideKmh = null
        gearOverride = null
        flPsiOverride = null
        motorTempOverrideC = null
        doors = DriveScenarioCatalog.baselineFor(scenario).doors
        emitSnapshot(epochMs)
    }

    fun overrideSpeed(speedKmh: Double, epochMs: Long = System.currentTimeMillis()) {
        speedOverrideKmh = speedKmh.coerceIn(0.0, 180.0)
        emitSnapshot(epochMs)
    }

    fun overrideGear(gear: DriveGear, epochMs: Long = System.currentTimeMillis()) {
        gearOverride = gear
        if (gear == DriveGear.PARK) {
            speedOverrideKmh = 0.0
        }
        emitSnapshot(epochMs)
    }

    fun overrideFrontLeftTirePsi(psi: Double, epochMs: Long = System.currentTimeMillis()) {
        flPsiOverride = psi.coerceIn(15.0, 42.0)
        emitSnapshot(epochMs)
    }

    fun overrideMotorTemp(tempC: Double, epochMs: Long = System.currentTimeMillis()) {
        motorTempOverrideC = tempC.coerceIn(25.0, 125.0)
        emitSnapshot(epochMs)
    }

    fun toggleDoor(doorKey: String, epochMs: Long = System.currentTimeMillis()) {
        doors = when (doorKey) {
            "FL" -> doors.copy(frontLeftOpen = !doors.frontLeftOpen)
            "FR" -> doors.copy(frontRightOpen = !doors.frontRightOpen)
            "RL" -> doors.copy(rearLeftOpen = !doors.rearLeftOpen)
            "RR" -> doors.copy(rearRightOpen = !doors.rearRightOpen)
            "TRUNK" -> doors.copy(trunkOpen = !doors.trunkOpen)
            else -> doors
        }
        emitSnapshot(epochMs)
    }

    fun setValetMode(active: Boolean, epochMs: Long = System.currentTimeMillis()) {
        valetModeActive = active
        emitSnapshot(epochMs)
    }

    fun setDriverTempForCan(tempC: Double) {
        driverTempForCanC = tempC
    }

    fun step(epochMs: Long = System.currentTimeMillis()): VehicleStatus {
        tickCount += 1
        return emitSnapshot(epochMs)
    }

    fun recordedTrace(): List<VehicleStatus> = traceRecorder.snapshot()

    private fun emitSnapshot(epochMs: Long): VehicleStatus {
        val next = computeSnapshot(epochMs)
        _status.value = next
        traceRecorder.record(next)
        return next
    }

    private fun computeSnapshot(epochMs: Long): VehicleStatus {
        val base = DriveScenarioCatalog.baselineFor(activeScenario)
        val wave = sin(tickCount * 0.45)
        val gear = gearOverride ?: base.gear
        val speed = resolveSpeed(gear, base, wave)
        val tires = base.tires.copy(frontLeftPsi = flPsiOverride ?: base.tires.frontLeftPsi)
        val motorTemp = (motorTempOverrideC ?: (base.motorTempC + wave * 1.2))
        val soc = base.batterySocPct
        val rangeKm = (soc * 4.15).roundToInt()
        val reverseDist = if (gear == DriveGear.REVERSE) {
            (110 + (wave * 70)).roundToInt().coerceIn(25, 200)
        } else {
            180
        }

        val alerts = alertEvaluator.evaluate(
            speed,
            tires.frontLeftPsi,
            tires.frontRightPsi,
            tires.rearLeftPsi,
            tires.rearRightPsi,
            motorTemp,
            soc,
            doors.anyOpen,
            valetModeActive,
            thresholds,
            activeAlertCodes,
        )
        activeAlertCodes = alerts.map { it.code }.toSet()

        val draft = VehicleStatus(
            timestampEpochMs = epochMs,
            speedKmh = speed,
            gear = gear,
            batterySocPct = soc,
            batteryHealthPct = 96,
            estimatedRangeKm = rangeKm,
            motorTempC = motorTemp,
            outsideTempC = base.outsideTempC,
            tirePressures = tires,
            doorStates = doors,
            reverseDistanceCm = reverseDist,
            scenario = activeScenario,
            activeAlerts = alerts,
        )
        return draft.copy(canFrames = SimulatedCanBusEncoder.encode(draft, driverTempForCanC))
    }

    private fun resolveSpeed(gear: DriveGear, base: ScenarioBaseline, wave: Double): Double {
        if (gear == DriveGear.PARK) return 0.0
        if (gear == DriveGear.REVERSE) return (speedOverrideKmh ?: 6.0).coerceIn(0.0, 20.0)
        return (speedOverrideKmh ?: (base.baseSpeedKmh + wave * base.speedAmplitudeKmh)).coerceAtLeast(0.0)
    }
}
