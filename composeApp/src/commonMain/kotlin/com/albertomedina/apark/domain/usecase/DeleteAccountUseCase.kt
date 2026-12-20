package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.auth.AppleAuthorization
import com.albertomedina.apark.domain.repository.AccountRepository
import com.albertomedina.apark.domain.repository.AuthRepository

/** Cómo demuestra la persona que es ella antes de borrar la cuenta. */
sealed interface DeletionProof {
    data class Password(val currentPassword: String) : DeletionProof
    data class Google(val idToken: String, val accessToken: String?) : DeletionProof
    /** Una autorización de Apple recién pedida: su código sirve para revocar (spec 032). */
    data class Apple(val authorization: AppleAuthorization) : DeletionProof
}

/**
 * No se pudo revocar el acceso a su Apple ID. La App Store exige revocarlo al borrar la cuenta, así
 * que en ese caso no se borra nada y se pide repetir.
 */
class AppleRevocationException(cause: Throwable) : Exception(cause)

/**
 * Borra la cuenta (spec 012): reautentica y, si sale bien, pide al servidor que lo borre todo.
 *
 * Con Apple (spec 032) revoca su acceso **entre** reautenticar y borrar. Antes, para que una revocación
 * fallida no deje una cuenta borrada con el Apple ID aún enlazado; y si el borrado falla después, repetir
 * vuelve a pasar por Apple, que da otro código, así que no queda nada a medias.
 *
 * No cierra la sesión: la pantalla enseña primero que la cuenta se ha eliminado, y cierra al
 * confirmarlo. Si la app se cierra antes, la sesión ya no vale en el servidor, y la siguiente
 * recarga del usuario la cierra sola.
 */
class DeleteAccountUseCase(
    private val authRepository: AuthRepository,
    private val accountRepository: AccountRepository,
    private val appleAuth: AppleAuth
) {
    suspend operator fun invoke(proof: DeletionProof): Result<Unit> {
        val reauthenticated = when (proof) {
            is DeletionProof.Password -> authRepository.reauthenticate(proof.currentPassword)
            is DeletionProof.Google -> authRepository.reauthenticateWithGoogle(proof.idToken, proof.accessToken)
            is DeletionProof.Apple -> authRepository.reauthenticateWithApple(
                proof.authorization.idToken,
                proof.authorization.nonce
            )
        }
        reauthenticated.exceptionOrNull()?.let { return Result.failure(it) }
        if (proof is DeletionProof.Apple) {
            appleAuth.revoke(proof.authorization.authorizationCode).exceptionOrNull()?.let {
                return Result.failure(AppleRevocationException(it))
            }
        }
        return accountRepository.deleteAccount()
    }
}
