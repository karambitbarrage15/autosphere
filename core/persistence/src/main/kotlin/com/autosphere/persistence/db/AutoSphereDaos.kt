package com.autosphere.persistence.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<TrackEntity>)
}

@Dao
interface VehicleReadingDao {
    @Query("SELECT * FROM vehicle_readings ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<VehicleReadingEntity>>

    @Insert
    suspend fun insert(entity: VehicleReadingEntity)

    @Query(
        """
        DELETE FROM vehicle_readings
        WHERE id NOT IN (
            SELECT id FROM vehicle_readings ORDER BY timestampEpochMs DESC LIMIT :keepLatest
        )
        """,
    )
    suspend fun pruneOlderThan(keepLatest: Int = 500)
}

@Dao
interface VehicleAlertDao {
    @Query("SELECT * FROM vehicle_alerts ORDER BY triggeredAtEpochMs DESC LIMIT 200")
    fun observeAll(): Flow<List<VehicleAlertEntity>>

    @Insert
    suspend fun insert(entity: VehicleAlertEntity)

    @Query("UPDATE vehicle_alerts SET acknowledged = 1 WHERE id = :alertId")
    suspend fun acknowledge(alertId: Long)

    @Query("SELECT * FROM vehicle_alerts ORDER BY triggeredAtEpochMs DESC")
    suspend fun snapshotAll(): List<VehicleAlertEntity>
}
