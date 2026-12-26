package com.autosphere.persistence.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.autosphere.domain.media.Track
import com.autosphere.domain.vehicle.DriveGear
import com.autosphere.domain.vehicle.LoggedVehicleAlert
import com.autosphere.domain.vehicle.TelemetryReading
import com.autosphere.domain.vehicle.TirePressures

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val rawResName: String,
    val artworkResName: String,
    val genre: String,
    val sortOrder: Int,
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        rawResName = rawResName,
        artworkResName = artworkResName,
        genre = genre,
        sortOrder = sortOrder,
    )
}

@Entity(
    tableName = "vehicle_readings",
    indices = [Index(value = ["timestampEpochMs"])],
)
data class VehicleReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampEpochMs: Long,
    val speedKmh: Double,
    val batterySocPct: Int,
    val rangeKm: Int,
    val motorTempC: Double,
    val flPsi: Double,
    val frPsi: Double,
    val rlPsi: Double,
    val rrPsi: Double,
    val gear: String,
) {
    fun toDomain(): TelemetryReading = TelemetryReading(
        id = id,
        timestampEpochMs = timestampEpochMs,
        speedKmh = speedKmh,
        batterySocPct = batterySocPct,
        rangeKm = rangeKm,
        motorTempC = motorTempC,
        tirePressures = TirePressures(flPsi, frPsi, rlPsi, rrPsi),
        gear = runCatching { DriveGear.valueOf(gear) }.getOrDefault(DriveGear.PARK),
    )
}

@Entity(
    tableName = "vehicle_alerts",
    indices = [Index(value = ["triggeredAtEpochMs"]), Index(value = ["code", "acknowledged"])],
)
data class VehicleAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val severityName: String,
    val messageKey: String,
    val measuredValue: Double,
    val thresholdValue: Double,
    val triggeredAtEpochMs: Long,
    val acknowledged: Boolean = false,
) {
    fun toDomain(): LoggedVehicleAlert = LoggedVehicleAlert(
        id = id,
        code = code,
        severityName = severityName,
        messageKey = messageKey,
        measuredValue = measuredValue,
        thresholdValue = thresholdValue,
        triggeredAtEpochMs = triggeredAtEpochMs,
        acknowledged = acknowledged,
    )
}
