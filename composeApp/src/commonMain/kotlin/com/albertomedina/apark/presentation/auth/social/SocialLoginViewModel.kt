package com.albertomedina.apark.presentation.auth.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.auth.AppleAuthException
import com.albertomedina.apark.domain.auth.AuthFailure
import com.albertomedina.apark.domain.auth.AuthFailureReason
import com.albertomedina.apark.domain.auth.PendingAppleLink
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.model.User
import com.albertomedina.apark.domain.repository.UserRepository
import com.albertomedina.apark.domain.usecase.LoginAppleUseCase
import com.albertomedina.apark.domain.usecase.LoginGoogleUseCase
import com.albertomedina.apark.domain.usecase.USER_NAME_MAX_LENGTH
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
 *
 * Apple (spec 032) pasa por [AppleAuth], no por el botón: así la misma hoja se abre también desde
 * *Cuenta*. Su nombre solo llega la primera vez, y se guarda al crear el documento. Si su email ya
 * tiene cuenta, se explica y se apunta en [PendingAppleLink]: al entrar con su método de siempre, las
 * pestañas le añaden Apple.
 */
class SocialLoginViewModel(
    private val loginGoogleUseCase: LoginGoogleUseCase,
    private val loginAppleUseCase: LoginAppleUseCase,
    private val userRepository: UserRepository,
    private val appleAuth: AppleAuth,
    private val pendingAppleLink: PendingAppleLink,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(SocialLoginUiState())
    val uiState: StateFlow<SocialLoginUiState> = _uiState.asStateFlow()

    fun onEvent(event: SocialLoginEvent) {
        when (event) {
            is SocialLoginEvent.GoogleTokenReceived -> signIn(ERROR_GOOGLE_KEY) { loginGoogleUseCase(event.idToken, event.accessToken) }
            SocialLoginEvent.AppleClicked -> signInWithApple()
            SocialLoginEvent.AccountExistsDismissed -> _uiState.update { it.copy(accountExists = false) }
            is SocialLoginEvent.Failed -> onFailed(event.failure)
            SocialLoginEvent.SignedInHandled -> _uiState.update { it.copy(signedIn = false) }
            SocialLoginEvent.ErrorShown -> _uiState.update { it.copy(errorKey = null) }
        }
    }

    private fun signIn(errorKey: String, fallbackName: String = "", login: suspend () -> Result<FirebaseUser?>) {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch { finishSignIn(errorKey, fallbackName, login()) }
    }

    private suspend fun finishSignIn(errorKey: String, fallbackName: String, result: Result<FirebaseUser?>) {
        result.fold(
            onSuccess = { firebaseUser ->
                firebaseUser?.let { createUserInDbIfNecessary(it, fallbackName) }
                _uiState.update { it.copy(isLoading = false, signedIn = true) }
            },
            onFailure = { error ->
                if ((error as? AuthFailure)?.reason == AuthFailureReason.ACCOUNT_EXISTS) {
                    // Su email ya tiene cuenta: entra como siempre y las pestañas le añaden Apple.
                    pendingAppleLink.request()
                    _uiState.update { it.copy(isLoading = false, accountExists = true) }
                } else {
                    crashReporter.recordFailure(SOCIAL_LOGIN_CONTEXT, error.message)
                    _uiState.update { it.copy(isLoading = false, errorKey = errorKey) }
                }
            }
        )
    }

    private fun signInWithApple() {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            appleAuth.authorize().fold(
                onSuccess = { apple ->
                    finishSignIn(ERROR_APPLE_KEY, apple.fullName, loginAppleUseCase(apple.idToken, apple.nonce))
                },
                onFailure = { error ->
                    if ((error as? AppleAuthException)?.cancelled == true) {
                        _uiState.update { it.copy(isLoading = false) }
                    } else {
                        crashReporter.recordFailure(SOCIAL_LOGIN_CONTEXT, error.message)
                        _uiState.update { it.copy(isLoading = false, errorKey = ERROR_APPLE_KEY) }
                    }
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

    /**
     * [fallbackName] es el nombre que dio Apple, que no lo pone en el perfil de Firebase y solo lo da
     * la primera vez: por eso se guarda aquí, al crear el documento (spec 032).
     */
    private suspend fun createUserInDbIfNecessary(firebaseUser: FirebaseUser, fallbackName: String) {
        val user = User(
            id = firebaseUser.uid,
            email = firebaseUser.email ?: "",
            name = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName.trim().take(USER_NAME_MAX_LENGTH),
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
    val errorKey: String? = null,
    /** Entró con Apple y su email ya tenía cuenta: se le explica cómo seguir (spec 032). */
    val accountExists: Boolean = false
)

sealed interface SocialLoginEvent {
    data class GoogleTokenReceived(val idToken: String, val accessToken: String?) : SocialLoginEvent
    /** «Continuar con Apple»: la hoja la abre [AppleAuth]. */
    data object AppleClicked : SocialLoginEvent
    data object AccountExistsDismissed : SocialLoginEvent
    /** Un botón falló antes de llegar a Firebase (Credential Manager, Apple ID…). */
    data class Failed(val failure: SocialLoginFailure) : SocialLoginEvent
    data object SignedInHandled : SocialLoginEvent
    data object ErrorShown : SocialLoginEvent
}
