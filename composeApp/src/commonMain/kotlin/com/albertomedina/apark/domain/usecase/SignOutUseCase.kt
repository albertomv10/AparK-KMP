package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.repository.AuthRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Cierra la sesión. Antes da de baja este móvil (spec 033): con la sesión cerrada ya no se puede, y
 * seguiría recibiendo los avisos de la cuenta.
 */
class SignOutUseCase(
    private val authRepository: AuthRepository,
    private val unregisterDevice: UnregisterDeviceUseCase
) {
    suspend operator fun invoke(): Result<Unit> {
        return try {
            authRepository.getCurrentUser()?.uid?.let { unregisterDevice(it) }
            authRepository.logout()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
