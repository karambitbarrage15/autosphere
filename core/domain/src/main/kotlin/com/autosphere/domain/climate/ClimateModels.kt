package com.autosphere.domain.climate

enum class SeatHeatLevel(val level: Int) {
    OFF(0),
    LOW(1),
    MEDIUM(2),
    HIGH(3);

    fun next(): SeatHeatLevel {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}

data class ClimateState(
    val driverTempC: Double = 22.0,
    val passengerTempC: Double = 22.0,
    val syncZones: Boolean = true,
    val acEnabled: Boolean = true,
    val autoMode: Boolean = true,
    val recirculationEnabled: Boolean = false,
    val frontDefrostEnabled: Boolean = false,
    val rearDefrostEnabled: Boolean = false,
    val fanSpeed: Int = 3,
    val driverSeatHeat: SeatHeatLevel = SeatHeatLevel.OFF,
    val passengerSeatHeat: SeatHeatLevel = SeatHeatLevel.OFF,
) {
    companion object {
        const val MIN_TEMP_C = 16.0
        const val MAX_TEMP_C = 30.0
        const val TEMP_STEP_C = 0.5
        const val MIN_FAN_SPEED = 0
        const val MAX_FAN_SPEED = 7

        fun clampTemp(tempC: Double): Double = tempC.coerceIn(MIN_TEMP_C, MAX_TEMP_C)
        fun clampFan(speed: Int): Int = speed.coerceIn(MIN_FAN_SPEED, MAX_FAN_SPEED)
    }
}
