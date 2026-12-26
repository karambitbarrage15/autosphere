package com.autosphere.simulation

import com.autosphere.diagnostics.CanSignalFrame
import com.autosphere.domain.vehicle.VehicleStatus
import java.util.Locale

/**
 * Encodes simulated {@link VehicleStatus} into illustrative CAN/VHAL-like frames
 * for the Diagnostics Inspector (not real vehicle bus traffic).
 */
object SimulatedCanBusEncoder {
    fun encode(status: VehicleStatus, driverTempC: Double = 22.0): List<CanSignalFrame> {
        val speedRaw = (status.speedKmh * 10).toInt().coerceIn(0, 65535)
        val tpmsFlRaw = (status.tirePressures.frontLeftPsi * 10).toInt().coerceIn(0, 65535)
        val socRaw = status.batterySocPct.coerceIn(0, 100)
        val tempRaw = status.motorTempC.toInt().coerceIn(0, 255)
        val hvacRaw = (driverTempC * 2).toInt().coerceIn(0, 255)

        return listOf(
            CanSignalFrame(
                0x201,
                "VEH_SPEED",
                String.format(Locale.US, "%.1f", status.speedKmh),
                "km/h",
                String.format(Locale.US, "%04X %02X 00 00", speedRaw, status.gear.ordinal),
                2.0,
            ),
            CanSignalFrame(
                0x314,
                "TPMS_FL_PSI",
                String.format(Locale.US, "%.1f", status.tirePressures.frontLeftPsi),
                "PSI",
                String.format(Locale.US, "%04X %04X", tpmsFlRaw, (status.tirePressures.frontRightPsi * 10).toInt()),
                2.0,
            ),
            CanSignalFrame(
                0x410,
                "HV_BAT_SOC",
                socRaw.toString(),
                "%",
                String.format(Locale.US, "%02X %04X %02X", socRaw, status.estimatedRangeKm, status.batteryHealthPct),
                1.0,
            ),
            CanSignalFrame(
                0x442,
                "MOTOR_COOLANT_C",
                String.format(Locale.US, "%.1f", status.motorTempC),
                "°C",
                String.format(Locale.US, "%02X 00 %02X", tempRaw, if (status.doorStates.anyOpen) 1 else 0),
                1.0,
            ),
            CanSignalFrame(
                0x520,
                "HVAC_DRV_TEMP",
                String.format(Locale.US, "%.1f", driverTempC),
                "°C",
                String.format(Locale.US, "%02X 01 00 00", hvacRaw),
                1.0,
            ),
        )
    }
}
