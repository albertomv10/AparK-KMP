package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.repository.AuthRepository

/**
 * Añade Apple a la cuenta abierta (spec 032): abre la hoja de Apple y vincula lo que devuelve.
 *
 * Siempre con una autorización **nueva**: Firebase no deja reutilizar la credencial de Apple de un
 * intento de entrar que ya falló, y la que daría para eso (`updatedCredential`) gitlive no la expone.
 * Falla con `AppleAuthException` si se cierra la hoja, y con `AuthFailure` si Firebase no la acepta.
 */
class LinkAppleUseCase(
    private val appleAuth: AppleAuth,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> =
        appleAuth.authorize().fold(
            onSuccess = { authRepository.linkApple(it.idToken, it.nonce) },
            onFailure = { Result.failure(it) }
        )
}
