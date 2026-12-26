package com.autosphere.hmi.shell

import com.autosphere.domain.profile.HmiUnitSystem
import com.autosphere.domain.profile.SpeedUnit
import com.autosphere.domain.profile.TemperatureUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitFormatterTest {
    private val metric = HmiUnitSystem(SpeedUnit.KMH, TemperatureUnit.CELSIUS)
    private val imperial = HmiUnitSystem(SpeedUnit.MPH, TemperatureUnit.FAHRENHEIT)

    @Test
    fun formatsMetricAndImperialUnitsAccurately() {
        assertEquals("100 km/h", UnitFormatter.formatSpeed(100.0, metric))
        assertEquals("62 mph", UnitFormatter.formatSpeed(100.0, imperial))
        assertEquals("340 km", UnitFormatter.formatDistanceKm(340, metric))
        assertEquals("211 mi", UnitFormatter.formatDistanceKm(340, imperial))
        assertEquals("22.0°C", UnitFormatter.formatTemp(22.0, metric))
        assertEquals("72°F", UnitFormatter.formatTemp(22.0, imperial))
    }

    @Test
    fun formatsPlaybackDuration() {
        assertEquals("0:00", UnitFormatter.formatDuration(0L))
        assertEquals("0:00", UnitFormatter.formatDuration(-500L))
        assertEquals("3:45", UnitFormatter.formatDuration(225_000L))
    }
}
