package com.albertomedina.apark.data.auth

import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.auth.AppleAuthException
import com.albertomedina.apark.domain.auth.AppleAuthorization

/**
 * En Android no se ofrece Apple (spec 032, fuera de alcance): nada llama a esto con [isAvailable] en
 * `false`, y si algo lo hiciera, falla sin abrir nada.
 */
class AndroidAppleAuth : AppleAuth {
    override val isAvailable: Boolean = false

    override suspend fun authorize(): Result<AppleAuthorization> =
        Result.failure(AppleAuthException(cancelled = false, "Apple no existe en Android"))

    override suspend fun revoke(authorizationCode: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Apple no existe en Android"))
}
