package com.autosphere.domain.climate

import com.autosphere.domain.repositories.ClimateRepository

class UpdateCabinTemperatureUseCase(
    private val climateRepository: ClimateRepository,
) {
    suspend fun adjustDriverBy(deltaC: Double) {
        val current = climateRepository.climateState.value
        val next = ClimateState.clampTemp(current.driverTempC + deltaC)
        climateRepository.setDriverTemp(next)
    }

    suspend fun adjustPassengerBy(deltaC: Double) {
        val current = climateRepository.climateState.value
        val next = ClimateState.clampTemp(current.passengerTempC + deltaC)
        climateRepository.setPassengerTemp(next)
    }

    suspend fun setDriverExact(tempC: Double) {
        climateRepository.setDriverTemp(ClimateState.clampTemp(tempC))
    }
}
