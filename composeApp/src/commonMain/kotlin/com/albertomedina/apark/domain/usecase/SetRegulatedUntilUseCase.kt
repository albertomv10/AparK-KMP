package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.repository.VehicleRepository
import kotlin.time.Instant

/** Pone o quita la hora de fin del aparcamiento regulado de un vehículo (spec 030). */
class SetRegulatedUntilUseCase(private val repository: VehicleRepository) {
    suspend operator fun invoke(vehicleId: String, until: Instant?): Result<Unit> =
        repository.setRegulatedUntil(vehicleId, until?.toEpochMilliseconds())
}
