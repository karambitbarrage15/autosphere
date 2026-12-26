package com.autosphere.hmi.di

import android.content.Context
import androidx.room.Room
import com.autosphere.audio.AudioFocusArbitrator
import com.autosphere.audio.SoundFieldCalculator
import com.autosphere.audio.SpeedVolumeCompensator
import com.autosphere.diagnostics.DiagnosticThresholds
import com.autosphere.diagnostics.VehicleAlertEvaluator
import com.autosphere.domain.climate.UpdateCabinTemperatureUseCase
import com.autosphere.domain.repositories.ClimateRepository
import com.autosphere.domain.repositories.MediaRepository
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.persistence.db.AutoSphereDatabase
import com.autosphere.persistence.export.CsvAlertExporter
import com.autosphere.persistence.prefs.DriverProfileDataStore
import com.autosphere.persistence.repo.DataStoreClimateRepository
import com.autosphere.persistence.repo.DataStoreProfileRepository
import com.autosphere.persistence.repo.RoomMediaRepository
import com.autosphere.persistence.repo.SimulatedVehicleRepository
import com.autosphere.simulation.VehicleTelemetrySimulator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

@Module
@InstallIn(SingletonComponent::class)
object AppModules {

    @Provides
    @Singleton
    @AppScope
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideSoundFieldCalculator(): SoundFieldCalculator = SoundFieldCalculator()

    @Provides
    @Singleton
    fun provideSpeedVolumeCompensator(): SpeedVolumeCompensator = SpeedVolumeCompensator()

    @Provides
    @Singleton
    fun provideAudioFocusArbitrator(): AudioFocusArbitrator = AudioFocusArbitrator()

    @Provides
    @Singleton
    fun provideAlertEvaluator(): VehicleAlertEvaluator = VehicleAlertEvaluator()

    @Provides
    @Singleton
    fun provideThresholds(): DiagnosticThresholds = DiagnosticThresholds.evDefaults()

    @Provides
    @Singleton
    fun provideSimulator(
        evaluator: VehicleAlertEvaluator,
        thresholds: DiagnosticThresholds,
    ): VehicleTelemetrySimulator = VehicleTelemetrySimulator(evaluator, thresholds)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AutoSphereDatabase =
        Room.databaseBuilder(context, AutoSphereDatabase::class.java, AutoSphereDatabase.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DriverProfileDataStore =
        DriverProfileDataStore(context)

    @Provides
    @Singleton
    fun provideVehicleRepository(
        simulator: VehicleTelemetrySimulator,
        database: AutoSphereDatabase,
        @AppScope scope: CoroutineScope,
    ): VehicleRepository = SimulatedVehicleRepository(
        simulator = simulator,
        readingDao = database.vehicleReadingDao(),
        alertDao = database.vehicleAlertDao(),
        scope = scope,
    )

    @Provides
    @Singleton
    fun provideProfileRepository(
        dataStore: DriverProfileDataStore,
        @AppScope scope: CoroutineScope,
    ): ProfileRepository = DataStoreProfileRepository(dataStore, scope)

    @Provides
    @Singleton
    fun provideClimateRepository(
        dataStore: DriverProfileDataStore,
        @AppScope scope: CoroutineScope,
    ): ClimateRepository = DataStoreClimateRepository(dataStore, scope)

    @Provides
    @Singleton
    fun provideMediaRepository(
        database: AutoSphereDatabase,
        @AppScope scope: CoroutineScope,
    ): MediaRepository = RoomMediaRepository(database.trackDao(), scope)

    @Provides
    @Singleton
    fun provideUpdateCabinTempUseCase(climateRepository: ClimateRepository): UpdateCabinTemperatureUseCase =
        UpdateCabinTemperatureUseCase(climateRepository)

    @Provides
    @Singleton
    fun provideCsvAlertExporter(): CsvAlertExporter = CsvAlertExporter()
}
