package com.albertomedina.apark.data.auth

import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.auth.AppleAuthException
import com.albertomedina.apark.domain.auth.AppleAuthorization
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Iniciar sesión con Apple, activado desde la spec 032: el target tiene el *entitlement* y borrar una
 * cuenta así revoca su token. Con `false`, ni el botón ni la fila de *Cuenta* aparecen.
 */
internal const val appleSignInEnabled = true

/**
 * La rellena Swift al arrancar (`AppleAuthCoordinator`). `onSuccess` recibe
 * `(idToken, nonce, fullName, authorizationCode)`; `onError`, `(mensaje, cancelledByUser)`: el booleano
 * existe porque desde Kotlin no se distingue una cancelación de un fallo sin leer un texto traducido.
 */
var iosAppleSignInProvider: ((
    onSuccess: (String, String, String, String) -> Unit,
    onError: (String, Boolean) -> Unit
) -> Unit)? = null

/**
 * La rellena Swift: `Auth.auth().revokeToken(withAuthorizationCode:)`, que gitlive no expone.
 * `onDone` recibe `null` si salió bien, o el mensaje del error.
 */
var iosAppleTokenRevoker: ((authorizationCode: String, onDone: (String?) -> Unit) -> Unit)? = null

class IosAppleAuth : AppleAuth {

    override val isAvailable: Boolean = appleSignInEnabled

    override suspend fun authorize(): Result<AppleAuthorization> {
        val provider = iosAppleSignInProvider
            ?: return Result.failure(AppleAuthException(cancelled = false, "Apple sin inicializar en Swift"))
        return suspendCancellableCoroutine { continuation ->
            provider(
                { idToken, nonce, fullName, code ->
                    if (continuation.isActive) {
                        continuation.resume(Result.success(AppleAuthorization(idToken, nonce, fullName, code)))
                    }
                },
                { message, cancelled ->
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(AppleAuthException(cancelled, message)))
                    }
                }
            )
        }
    }

    override suspend fun revoke(authorizationCode: String): Result<Unit> {
        val revoker = iosAppleTokenRevoker
            ?: return Result.failure(IllegalStateException("Revocación de Apple sin inicializar en Swift"))
        return suspendCancellableCoroutine { continuation ->
            revoker(authorizationCode) { error ->
                if (continuation.isActive) {
                    continuation.resume(
                        if (error == null) Result.success(Unit) else Result.failure(IllegalStateException(error))
                    )
                }
            }
        }
    }
}
