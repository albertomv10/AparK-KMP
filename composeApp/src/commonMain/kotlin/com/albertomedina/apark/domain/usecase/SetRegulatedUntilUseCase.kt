package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.repository.VehicleRepository
import kotlin.time.Instant

/**
 * Pone o quita la hora de fin del aparcamiento regulado de un vehículo (spec 030), y apunta quién la
 * pone: el servidor avisa a los demás miembros, y a esa persona no (spec 035).
 */
class SetRegulatedUntilUseCase(
    private val authRepository: AuthRepository,
    private val repository: VehicleRepository
) {
    suspend operator fun invoke(vehicleId: String, until: Instant?): Result<Unit> {
        val uid = authRepository.getCurrentUser()?.uid ?: return Result.failure(IllegalStateException("No session"))
        return repository.setRegulatedUntil(vehicleId, until?.toEpochMilliseconds(), uid)
    }
}
