package com.albertomedina.apark.presentation.auth.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.model.User
import com.albertomedina.apark.domain.repository.UserRepository
import com.albertomedina.apark.domain.usecase.LoginAppleUseCase
import com.albertomedina.apark.domain.usecase.LoginGoogleUseCase
import com.albertomedina.apark.presentation.components.SocialLoginFailure
import com.albertomedina.apark.presentation.components.SocialLoginReason
import dev.gitlive.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Entrar con Google o con Apple (spec 031: sale de `LoginViewModel` para que «Crear cuenta» tenga los
 * mismos botones). Con una cuenta social no hay diferencia entre entrar y registrarse: Firebase crea
 * la cuenta la primera vez, y aquí se crea su `users/{uid}` si falta.
 */
class SocialLoginViewModel(
    private val loginGoogleUseCase: LoginGoogleUseCase,
    private val loginAppleUseCase: LoginAppleUseCase,
    private val userRepository: UserRepository,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(SocialLoginUiState())
    val uiState: StateFlow<SocialLoginUiState> = _uiState.asStateFlow()

    fun onEvent(event: SocialLoginEvent) {
        when (event) {
            is SocialLoginEvent.GoogleTokenReceived -> signIn(ERROR_GOOGLE_KEY) { loginGoogleUseCase(event.idToken, event.accessToken) }
            is SocialLoginEvent.AppleTokenReceived -> signIn(ERROR_APPLE_KEY) { loginAppleUseCase(event.idToken, event.nonce) }
            is SocialLoginEvent.Failed -> onFailed(event.failure)
            SocialLoginEvent.SignedInHandled -> _uiState.update { it.copy(signedIn = false) }
            SocialLoginEvent.ErrorShown -> _uiState.update { it.copy(errorKey = null) }
        }
    }

    private fun signIn(errorKey: String, login: suspend () -> Result<FirebaseUser?>) {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            login().fold(
                onSuccess = { firebaseUser ->
                    firebaseUser?.let { createUserInDbIfNecessary(it) }
                    _uiState.update { it.copy(isLoading = false, signedIn = true) }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoading = false, errorKey = errorKey) }
                }
            )
        }
    }

    /**
     * Cancelar es una decisión del usuario, no un fallo: no se avisa de nada. El resto se traduce
     * a un mensaje que se pueda leer; el detalle técnico no se enseña — va a Crashlytics.
     */
    private fun onFailed(failure: SocialLoginFailure) {
        if (failure.reason == SocialLoginReason.CANCELLED) {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        // El detalle técnico se deja de enseñar al usuario, pero no se pierde: este es el sitio
        // que no existía cuando un `[28444]` de OAuth costó media tarde de adb.
        crashReporter.recordFailure(SOCIAL_LOGIN_CONTEXT, failure.detail)
        val key = when (failure.reason) {
            SocialLoginReason.NO_ACCOUNTS -> ERROR_NO_ACCOUNTS_KEY
            else -> ERROR_GOOGLE_KEY
        }
        _uiState.update { it.copy(isLoading = false, errorKey = key) }
    }

    private suspend fun createUserInDbIfNecessary(firebaseUser: FirebaseUser) {
        val user = User(
            id = firebaseUser.uid,
            email = firebaseUser.email ?: "",
            name = firebaseUser.displayName ?: "",
            userVehicles = emptyList()
        )
        try {
            userRepository.createUser(user)
        } catch (e: Exception) {
            println("Error creating user data: ${e.message}")
        }
    }

    companion object {
        const val SOCIAL_LOGIN_CONTEXT = "social_login_failed"
        const val ERROR_GOOGLE_KEY = "error_google_login"
        const val ERROR_APPLE_KEY = "error_apple_login"
        const val ERROR_NO_ACCOUNTS_KEY = "error_social_no_accounts"
    }
}

data class SocialLoginUiState(
    val isLoading: Boolean = false,
    /** Ya ha entrado: quien lo usa lleva a la app y avisa con [SocialLoginEvent.SignedInHandled]. */
    val signedIn: Boolean = false,
    /** Una llave de `getErrorMessage`, para el aviso de la pantalla. */
    val errorKey: String? = null
)

sealed interface SocialLoginEvent {
    data class GoogleTokenReceived(val idToken: String, val accessToken: String?) : SocialLoginEvent
    data class AppleTokenReceived(val idToken: String, val nonce: String) : SocialLoginEvent
    /** Un botón falló antes de llegar a Firebase (Credential Manager, Apple ID…). */
    data class Failed(val failure: SocialLoginFailure) : SocialLoginEvent
    data object SignedInHandled : SocialLoginEvent
    data object ErrorShown : SocialLoginEvent
}
