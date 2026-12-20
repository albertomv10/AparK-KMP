package com.albertomedina.apark.presentation.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.auth.AppleAuthException
import com.albertomedina.apark.domain.auth.AuthFailure
import com.albertomedina.apark.domain.auth.AuthFailureReason
import com.albertomedina.apark.domain.auth.SignInProvider
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.usecase.AccountDeletionImpact
import com.albertomedina.apark.domain.usecase.AppleRevocationException
import com.albertomedina.apark.domain.usecase.DeleteAccountUseCase
import com.albertomedina.apark.domain.usecase.DeletionProof
import com.albertomedina.apark.domain.usecase.GetAccountDeletionImpactUseCase
import com.albertomedina.apark.domain.usecase.SignOutUseCase
import com.albertomedina.apark.presentation.components.SocialLoginFailure
import com.albertomedina.apark.presentation.components.SocialLoginReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeleteAccountViewModel(
    authRepository: AuthRepository,
    private val getAccountDeletionImpactUseCase: GetAccountDeletionImpactUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val appleAuth: AppleAuth,
    private val crashReporter: CrashReporter
) : ViewModel() {

    /**
     * Con Apple en la cuenta, se confirma con Apple aunque tenga también contraseña o Google: es lo
     * que da el código para revocar su acceso, como exige la App Store (spec 032). Solo se puede en
     * iPhone; en Android se confirma con lo demás, y sin revocar.
     */
    private val _uiState = MutableStateFlow(
        DeleteAccountUiState(
            provider = authRepository.signInProvider(),
            confirmWithApple = appleAuth.isAvailable && authRepository.hasAppleLinked()
        )
    )
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val impact = getAccountDeletionImpactUseCase()
            _uiState.update { it.copy(impact = impact) }
        }
    }

    fun onEvent(event: DeleteAccountEvent) {
        when (event) {
            is DeleteAccountEvent.PasswordChanged -> _uiState.update {
                it.copy(password = event.password, passwordError = null, generalError = null)
            }
            DeleteAccountEvent.SubmitPassword -> {
                if (_uiState.value.password.isEmpty()) {
                    _uiState.update { it.copy(passwordError = "error_empty_password") }
                } else {
                    delete(DeletionProof.Password(_uiState.value.password))
                }
            }
            is DeleteAccountEvent.GoogleTokenReceived -> delete(DeletionProof.Google(event.idToken, event.accessToken))
            is DeleteAccountEvent.GoogleFailed -> onGoogleFailed(event.failure)
            DeleteAccountEvent.AppleClicked -> confirmWithApple()
            // Cerrar sesión hace que la sesión de las pestañas lleve al login, como en cualquier
            // otro cierre. La cuenta ya no existe en el servidor.
            DeleteAccountEvent.DoneAcknowledged -> viewModelScope.launch { signOutUseCase() }
        }
    }

    private fun delete(proof: DeletionProof) {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, generalError = null) }
        viewModelScope.launch {
            deleteAccountUseCase(proof).fold(
                onSuccess = { _uiState.update { it.copy(isSubmitting = false, done = true, password = "") } },
                onFailure = { error -> onFailed(error, withApple = proof is DeletionProof.Apple) }
            )
        }
    }

    /** Lo de un campo va en ese campo; el resto, en el formulario, y lo desconocido a Crashlytics. */
    private fun onFailed(error: Throwable, withApple: Boolean) {
        val reason = (error as? AuthFailure)?.reason
        _uiState.update {
            when (reason) {
                AuthFailureReason.INVALID_CREDENTIALS ->
                    it.copy(isSubmitting = false, passwordError = "error_wrong_current_password")
                // Pasaron más de cinco minutos entre reautenticar y llamar al servidor. Nada se ha
                // borrado, y basta con volver a confirmar.
                AuthFailureReason.REQUIRES_RECENT_LOGIN ->
                    it.copy(isSubmitting = false, generalError = "error_reauth_again")
                // Confirmó con otro Apple ID: la sesión sigue buena, como con Google (spec 032).
                AuthFailureReason.WRONG_ACCOUNT if withApple ->
                    it.copy(isSubmitting = false, generalError = "error_wrong_apple_account")
                else -> if (error is AppleRevocationException) {
                    // No se ha borrado nada: Apple exige revocar antes, y se puede repetir.
                    crashReporter.recordFailure(DELETE_ACCOUNT_CONTEXT, error.cause?.message)
                    it.copy(isSubmitting = false, generalError = "error_apple_revoke")
                } else it.copy(
                    isSubmitting = false,
                    generalError = error.generalAccountErrorKey(crashReporter, DELETE_ACCOUNT_CONTEXT)
                )
            }
        }
    }

    private fun confirmWithApple() {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, generalError = null) }
        viewModelScope.launch {
            appleAuth.authorize().fold(
                onSuccess = { apple ->
                    _uiState.update { it.copy(isSubmitting = false) }
                    delete(DeletionProof.Apple(apple))
                },
                onFailure = { error ->
                    // Cerrar la hoja de Apple es una decisión, no un fallo.
                    if ((error as? AppleAuthException)?.cancelled == true) {
                        _uiState.update { it.copy(isSubmitting = false) }
                    } else {
                        crashReporter.recordFailure(DELETE_ACCOUNT_CONTEXT, error.message)
                        _uiState.update { it.copy(isSubmitting = false, generalError = "error_apple_login") }
                    }
                }
            )
        }
    }

    /** Cancelar el selector de Google es una decisión, no un fallo: no se avisa de nada. */
    private fun onGoogleFailed(failure: SocialLoginFailure) {
        if (failure.reason == SocialLoginReason.CANCELLED) return
        crashReporter.recordFailure(DELETE_ACCOUNT_CONTEXT, failure.detail)
        val key = if (failure.reason == SocialLoginReason.NO_ACCOUNTS) "error_social_no_accounts" else "error_google_login"
        _uiState.update { it.copy(generalError = key) }
    }

    companion object {
        const val DELETE_ACCOUNT_CONTEXT = "delete_account_failed"
    }
}

data class DeleteAccountUiState(
    val provider: SignInProvider = SignInProvider.PASSWORD,
    /** Se confirma con Apple, en lugar de con [provider] (spec 032). */
    val confirmWithApple: Boolean = false,
    /** `null` mientras se calcula. */
    val impact: AccountDeletionImpact? = null,
    val password: String = "",
    val passwordError: String? = null,
    val generalError: String? = null,
    val isSubmitting: Boolean = false,
    val done: Boolean = false
)

sealed class DeleteAccountEvent {
    data class PasswordChanged(val password: String) : DeleteAccountEvent()
    data object SubmitPassword : DeleteAccountEvent()
    data class GoogleTokenReceived(val idToken: String, val accessToken: String?) : DeleteAccountEvent()
    data class GoogleFailed(val failure: SocialLoginFailure) : DeleteAccountEvent()
    data object AppleClicked : DeleteAccountEvent()
    data object DoneAcknowledged : DeleteAccountEvent()
}
