package com.albertomedina.apark.account

import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.auth.AppleAuthException
import com.albertomedina.apark.domain.auth.AppleAuthorization
import com.albertomedina.apark.domain.auth.AuthFailure
import com.albertomedina.apark.domain.auth.AuthFailureReason
import com.albertomedina.apark.domain.auth.PendingAppleLink
import com.albertomedina.apark.domain.auth.SignInProvider
import com.albertomedina.apark.domain.repository.AccountRepository
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.usecase.AppleRevocationException
import com.albertomedina.apark.domain.usecase.DeleteAccountUseCase
import com.albertomedina.apark.domain.usecase.DeletionProof
import com.albertomedina.apark.domain.usecase.LinkAppleUseCase
import dev.gitlive.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Apple en la cuenta (spec 032). Lo que importa es el orden: al borrar, **reautenticar, revocar y solo
 * entonces borrar**, y que un fallo en cualquier paso deje sin hacer los siguientes. Al vincular,
 * que cerrar la hoja de Apple no toque la cuenta.
 */
class AppleAccountTest {

    private val calls = mutableListOf<String>()

    private val authorization = AppleAuthorization(
        idToken = "token",
        nonce = "nonce",
        fullName = "Ana",
        authorizationCode = "codigo"
    )

    private inner class FakeAppleAuth(
        private val authorizeResult: Result<AppleAuthorization> = Result.success(authorization),
        private val revokeResult: Result<Unit> = Result.success(Unit)
    ) : AppleAuth {
        override val isAvailable = true

        override suspend fun authorize(): Result<AppleAuthorization> {
            calls += "authorize"
            return authorizeResult
        }

        override suspend fun revoke(authorizationCode: String): Result<Unit> {
            calls += "revoke:$authorizationCode"
            return revokeResult
        }
    }

    private inner class FakeAccountRepository : AccountRepository {
        override suspend fun deleteAccount(): Result<Unit> {
            calls += "deleteAccount"
            return Result.success(Unit)
        }
    }

    private inner class FakeAuthRepository(
        private val reauthResult: Result<Unit> = Result.success(Unit),
        private val linkResult: Result<Unit> = Result.success(Unit)
    ) : AuthRepository {
        override suspend fun reauthenticateWithApple(idToken: String, nonce: String): Result<Unit> {
            calls += "reauthenticateWithApple:$idToken:$nonce"
            return reauthResult
        }

        override suspend fun linkApple(idToken: String, nonce: String): Result<Unit> {
            calls += "linkApple:$idToken:$nonce"
            return linkResult
        }

        override val authStateChanges: Flow<FirebaseUser?> = emptyFlow()
        override suspend fun login(email: String, password: String) = error("no usado")
        override suspend fun register(email: String, password: String) = error("no usado")
        override fun isUserLoggedIn() = error("no usado")
        override fun isUserEmailVerified() = error("no usado")
        override suspend fun sendEmailVerification() = error("no usado")
        override fun getCurrentUser(): FirebaseUser? = error("no usado")
        override fun getUserEmail(): String? = error("no usado")
        override suspend fun logout() = error("no usado")
        override suspend fun loginWithGoogle(idToken: String, accessToken: String?) = error("no usado")
        override suspend fun loginWithApple(idToken: String, nonce: String) = error("no usado")
        override suspend fun resetPassword(email: String) = error("no usado")
        override fun signInProvider(): SignInProvider = error("no usado")
        override suspend fun reauthenticate(currentPassword: String) = error("no usado")
        override suspend fun reauthenticateWithGoogle(idToken: String, accessToken: String?) = error("no usado")
        override suspend fun requestEmailChange(newEmail: String) = error("no usado")
        override suspend fun changePassword(newPassword: String) = error("no usado")
        override suspend fun reloadUser() = error("no usado")
        override suspend fun tokenEmail(): String? = error("no usado")
        override fun hasAppleLinked(): Boolean = error("no usado")
    }

    private fun deleteUseCase(auth: FakeAuthRepository = FakeAuthRepository(), apple: FakeAppleAuth = FakeAppleAuth()) =
        DeleteAccountUseCase(auth, FakeAccountRepository(), apple)

    @Test
    fun `borrar con Apple reautentica y revoca antes de borrar`() = runTest {
        val result = deleteUseCase()(DeletionProof.Apple(authorization))

        assertTrue(result.isSuccess)
        assertEquals(listOf("reauthenticateWithApple:token:nonce", "revoke:codigo", "deleteAccount"), calls)
    }

    @Test
    fun `si la revocación falla no se borra nada`() = runTest {
        val apple = FakeAppleAuth(revokeResult = Result.failure(IllegalStateException("sin red")))

        val result = deleteUseCase(apple = apple)(DeletionProof.Apple(authorization))

        assertIs<AppleRevocationException>(result.exceptionOrNull())
        assertEquals(listOf("reauthenticateWithApple:token:nonce", "revoke:codigo"), calls)
    }

    @Test
    fun `con otro Apple ID ni se revoca ni se borra`() = runTest {
        val auth = FakeAuthRepository(reauthResult = Result.failure(AuthFailure(AuthFailureReason.WRONG_ACCOUNT)))

        val result = deleteUseCase(auth = auth)(DeletionProof.Apple(authorization))

        assertEquals(AuthFailureReason.WRONG_ACCOUNT, (result.exceptionOrNull() as AuthFailure).reason)
        assertEquals(listOf("reauthenticateWithApple:token:nonce"), calls)
    }

    @Test
    fun `vincular pide una autorización nueva y la vincula`() = runTest {
        val result = LinkAppleUseCase(FakeAppleAuth(), FakeAuthRepository())()

        assertTrue(result.isSuccess)
        assertEquals(listOf("authorize", "linkApple:token:nonce"), calls)
    }

    @Test
    fun `cerrar la hoja de Apple no toca la cuenta`() = runTest {
        val apple = FakeAppleAuth(authorizeResult = Result.failure(AppleAuthException(cancelled = true, "cancelada")))

        val result = LinkAppleUseCase(apple, FakeAuthRepository())()

        assertTrue((result.exceptionOrNull() as AppleAuthException).cancelled)
        assertEquals(listOf("authorize"), calls)
    }

    @Test
    fun `un Apple ID de otra cuenta llega como tal`() = runTest {
        val auth = FakeAuthRepository(linkResult = Result.failure(AuthFailure(AuthFailureReason.CREDENTIAL_IN_USE)))

        val result = LinkAppleUseCase(FakeAppleAuth(), auth)()

        assertEquals(AuthFailureReason.CREDENTIAL_IN_USE, (result.exceptionOrNull() as AuthFailure).reason)
    }

    @Test
    fun `el vínculo pendiente se consume una sola vez`() {
        val pending = PendingAppleLink()
        assertFalse(pending.consume())

        pending.request()

        assertTrue(pending.consume())
        assertFalse(pending.consume())
    }
}
