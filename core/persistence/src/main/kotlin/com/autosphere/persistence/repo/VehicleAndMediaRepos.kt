package com.autosphere.persistence.repo

import com.autosphere.domain.media.AudioRouteState
import com.autosphere.domain.media.Track
import com.autosphere.domain.repositories.MediaRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.DriveScenario
import com.autosphere.domain.vehicle.LoggedVehicleAlert
import com.autosphere.domain.vehicle.TelemetryReading
import com.autosphere.domain.vehicle.VehicleStatus
import com.autosphere.persistence.db.AutoSphereDatabase
import com.autosphere.persistence.db.TrackDao
import com.autosphere.persistence.db.VehicleAlertDao
import com.autosphere.persistence.db.VehicleAlertEntity
import com.autosphere.persistence.db.VehicleReadingDao
import com.autosphere.persistence.db.VehicleReadingEntity
import com.autosphere.simulation.VehicleTelemetrySimulator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Simulated VHAL/CAN repository implementation backed by {@link VehicleTelemetrySimulator}
 * and Room persistence for telemetry history and alert logs.
 */
class SimulatedVehicleRepository(
    private val simulator: VehicleTelemetrySimulator,
    private val readingDao: VehicleReadingDao,
    private val alertDao: VehicleAlertDao,
    private val scope: CoroutineScope,
) : VehicleRepository {

    override val vehicleStatus: StateFlow<VehicleStatus> = simulator.status
    private var loggedAlertKeys: Set<String> = emptySet()
    private var tickIndex = 0

    init {
        scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(500L) // 2 Hz simulated cockpit cadence
                val next = simulator.step()
                handlePersistence(next)
            }
        }
    }

    override fun observeAlertLog(): Flow<List<LoggedVehicleAlert>> =
        alertDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeRecentReadings(limit: Int): Flow<List<TelemetryReading>> =
        readingDao.observeRecent(limit).map { rows -> rows.map { it.toDomain() }.reversed() }

    override suspend fun setScenario(scenario: DriveScenario) {
        simulator.setScenario(scenario)
        handlePersistence(simulator.status.value)
    }

    override suspend fun overrideSpeed(speedKmh: Double) {
        simulator.overrideSpeed(speedKmh)
        handlePersistence(simulator.status.value)
    }

    override suspend fun overrideGear(gear: DriveGear) {
        simulator.overrideGear(gear)
        handlePersistence(simulator.status.value)
    }

    override suspend fun overrideFrontLeftTirePsi(psi: Double) {
        simulator.overrideFrontLeftTirePsi(psi)
        handlePersistence(simulator.status.value)
    }

    override suspend fun overrideMotorTemp(tempC: Double) {
        simulator.overrideMotorTemp(tempC)
        handlePersistence(simulator.status.value)
    }

    override suspend fun toggleDoor(doorKey: String) {
        simulator.toggleDoor(doorKey)
        handlePersistence(simulator.status.value)
    }

    override suspend fun acknowledgeAlert(alertId: Long) {
        alertDao.acknowledge(alertId)
    }

    override suspend fun replayLastTrace() {
        val frames = simulator.recordedTrace().takeLast(12)
        frames.forEach { frame ->
            simulator.setScenario(frame.scenario)
            simulator.overrideSpeed(frame.speedKmh)
            simulator.overrideFrontLeftTirePsi(frame.tirePressures.frontLeftPsi)
            simulator.overrideMotorTemp(frame.motorTempC)
            delay(350L)
        }
    }

    private suspend fun handlePersistence(status: VehicleStatus) {
        val activeKeys = status.activeAlerts.map { "${it.code}:${it.severity.name}" }.toSet()
        val newlyTriggered = status.activeAlerts.filter { "${it.code}:${it.severity.name}" !in loggedAlertKeys }
        loggedAlertKeys = activeKeys

        newlyTriggered.forEach { alert ->
            alertDao.insert(
                VehicleAlertEntity(
                    code = alert.code,
                    severityName = alert.severity.name,
                    messageKey = alert.messageKey,
                    measuredValue = alert.measuredValue,
                    thresholdValue = alert.thresholdValue,
                    triggeredAtEpochMs = status.timestampEpochMs,
                ),
            )
        }

        tickIndex += 1
        if (tickIndex % 4 == 0) { // Persist history every ~2s to keep Room light
            readingDao.insert(
                VehicleReadingEntity(
                    timestampEpochMs = status.timestampEpochMs,
                    speedKmh = status.speedKmh,
                    batterySocPct = status.batterySocPct,
                    rangeKm = status.estimatedRangeKm,
                    motorTempC = status.motorTempC,
                    flPsi = status.tirePressures.frontLeftPsi,
                    frPsi = status.tirePressures.frontRightPsi,
                    rlPsi = status.tirePressures.rearLeftPsi,
                    rrPsi = status.tirePressures.rearRightPsi,
                    gear = status.gear.name,
                ),
            )
            if (tickIndex % 40 == 0) {
                readingDao.pruneOlderThan(keepLatest = 500)
            }
        }
    }
}

class RoomMediaRepository(
    private val trackDao: TrackDao,
    scope: CoroutineScope,
) : MediaRepository {

    private val _routeState = MutableStateFlow(AudioRouteState())
    override val routeState: StateFlow<AudioRouteState> = _routeState.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            if (trackDao.count() == 0) {
                trackDao.insertAll(AutoSphereDatabase.SEED_TRACKS)
            }
        }
    }

    override fun observeTracks(): Flow<List<Track>> =
        trackDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun setBluetoothConnected(connected: Boolean) {
        _routeState.value = _routeState.value.copy(bluetoothConnected = connected)
    }
}
