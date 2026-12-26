package com.autosphere.hmi.shell

import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.profile.SpeedUnit
import com.autosphere.domain.profile.TemperatureUnit
import java.util.Locale

/** Domain-specific unit formatter respecting active driver metric/imperial preferences. */
object UnitFormatter {
    private const val KMH_TO_MPH = 0.621371

    fun speedValue(speedKmh: Double, units: HmiUnitSystem): Float =
        if (units.speedUnit == SpeedUnit.MPH) (speedKmh * KMH_TO_MPH).toFloat() else speedKmh.toFloat()

    fun speedMax(units: HmiUnitSystem): Float =
        if (units.speedUnit == SpeedUnit.MPH) 115f else 180f

    fun speedUnitLabel(units: HmiUnitSystem): String =
        if (units.speedUnit == SpeedUnit.MPH) "mph" else "km/h"

    fun formatSpeed(speedKmh: Double, units: HmiUnitSystem): String =
        "${speedValue(speedKmh, units).toInt()} ${speedUnitLabel(units)}"

    fun formatDistanceKm(rangeKm: Int, units: HmiUnitSystem): String =
        if (units.speedUnit == SpeedUnit.MPH) {
            "${(rangeKm * KMH_TO_MPH).toInt()} mi"
        } else {
            "$rangeKm km"
        }

    fun formatTemp(tempC: Double, units: HmiUnitSystem): String =
        if (units.temperatureUnit == TemperatureUnit.FAHRENHEIT) {
            String.format(Locale.US, "%.0f°F", tempC * 9.0 / 5.0 + 32.0)
        } else {
            String.format(Locale.US, "%.1f°C", tempC)
        }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", min, sec)
    }
}
