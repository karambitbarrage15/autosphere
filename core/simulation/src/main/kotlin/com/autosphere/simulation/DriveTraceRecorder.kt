package com.autosphere.simulation

import com.autosphere.domain.vehicle.VehicleStatus

/** Bounded ring buffer storing recent simulated snapshots for deterministic drive replay. */
class DriveTraceRecorder(
    private val maxFrames: Int = 60,
) {
    private val buffer = ArrayDeque<VehicleStatus>(maxFrames)

    @Synchronized
    fun record(status: VehicleStatus) {
        if (buffer.size >= maxFrames) {
            buffer.removeFirst()
        }
        buffer.addLast(status)
    }

    @Synchronized
    fun snapshot(): List<VehicleStatus> = buffer.toList()

    @Synchronized
    fun clear() = buffer.clear()
}
