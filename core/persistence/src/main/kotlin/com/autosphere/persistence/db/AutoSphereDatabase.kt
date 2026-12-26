package com.autosphere.persistence.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        VehicleReadingEntity::class,
        VehicleAlertEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AutoSphereDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun vehicleReadingDao(): VehicleReadingDao
    abstract fun vehicleAlertDao(): VehicleAlertDao

    companion object {
        const val DATABASE_NAME = "autosphere_hmi.db"

        val SEED_TRACKS = listOf(
            TrackEntity(
                id = "trk_01",
                title = "Midnight Autobahn",
                artist = "AutoSphere Studio Ensemble",
                album = "Reference Demo Vol. 1",
                durationMs = 24_000L,
                rawResName = "demo_track_1",
                artworkResName = "art_midnight_drive",
                genre = "Ambient Synth",
                sortOrder = 1,
            ),
            TrackEntity(
                id = "trk_02",
                title = "Acoustic Cabin Study",
                artist = "Brand Experience Lab",
                album = "Reference Demo Vol. 1",
                durationMs = 22_000L,
                rawResName = "demo_track_2",
                artworkResName = "art_acoustic_gold",
                genre = "Warm Lo-Fi",
                sortOrder = 2,
            ),
            TrackEntity(
                id = "trk_03",
                title = "Horizon Electric",
                artist = "Nordic Pulse",
                album = "EV Soundscapes",
                durationMs = 24_000L,
                rawResName = "demo_track_3",
                artworkResName = "art_electric_ice",
                genre = "Electronic",
                sortOrder = 3,
            ),
            TrackEntity(
                id = "trk_04",
                title = "Crimson Apex",
                artist = "Dynamic Audio Works",
                album = "Performance Sessions",
                durationMs = 20_000L,
                rawResName = "demo_track_4",
                artworkResName = "art_sport_crimson",
                genre = "Deep Bass",
                sortOrder = 4,
            ),
        )
    }
}
