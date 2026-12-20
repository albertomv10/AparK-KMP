package com.albertomedina.apark.domain.auth

/**
 * Lo que devuelve la hoja de Apple (spec 032).
 *
 * [fullName] solo llega **la primera vez** que esa persona autoriza AparK; las siguientes viene vacío,
 * y por eso se guarda al crear su `users/{uid}`. [authorizationCode] es de un solo uso y caduca en
 * minutos: sirve para revocar el acceso al borrar la cuenta, justo después de pedirlo.
 */
data class AppleAuthorization(
    val idToken: String,
    val nonce: String,
    val fullName: String,
    val authorizationCode: String
)

/** La hoja de Apple no terminó. [cancelled] es que la cerró la persona: no es un fallo y no se avisa. */
class AppleAuthException(val cancelled: Boolean, detail: String) : Exception(detail)

/**
 * Iniciar sesión con Apple, que solo existe en iOS (spec 032). En Android [isAvailable] es `false` y
 * nada de esto se ofrece.
 */
interface AppleAuth {
    val isAvailable: Boolean

    /** Abre la hoja de Apple. Falla con [AppleAuthException]. */
    suspend fun authorize(): Result<AppleAuthorization>

    /**
     * Revoca el acceso de AparK al Apple ID, como exige la App Store al borrar la cuenta. Lo hace
     * Firebase con la clave de Sign in with Apple del proyecto, a partir de un [authorizationCode]
     * recién pedido.
     */
    suspend fun revoke(authorizationCode: String): Result<Unit>
}
