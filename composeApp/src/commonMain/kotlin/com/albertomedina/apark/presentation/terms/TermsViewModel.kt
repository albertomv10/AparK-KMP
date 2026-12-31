package com.albertomedina.apark.presentation.terms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.terms.TermsStatus
import com.albertomedina.apark.domain.usecase.AcceptTermsUseCase
import com.albertomedina.apark.domain.usecase.CheckTermsUseCase
import com.albertomedina.apark.domain.usecase.SignOutUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que enseña `TabShell` antes de las pestañas. */
enum class TermsGate { CHECKING, REQUIRED, OPEN }

data class TermsUiState(val gate: TermsGate = TermsGate.CHECKING, val isSigningOut: Boolean = false)

/**
 * La puerta de las normas de uso (spec 037). Vive en `TabShell`, como `SessionViewModel`: es el único sitio
 * por el que pasan todas las formas de entrar, y muere al cerrar sesión, así que quien entre después
 * empieza de cero.
 */
class TermsViewModel(
    private val authRepository: AuthRepository,
    private val checkTerms: CheckTermsUseCase,
    private val acceptTerms: AcceptTermsUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(TermsUiState())
    val uiState: StateFlow<TermsUiState> = _uiState.asStateFlow()

    /** Ya se sabe la respuesta: no hay que volver a preguntar. */
    private var settled = false
    private var checking: Job? = null

    init {
        check()
    }

    /** La app ha vuelto a primer plano: si antes no se pudo saber, se pregunta otra vez, sin tapar nada. */
    fun onAppShown() = check()

    private fun check() {
        if (settled || checking?.isActive == true) return
        checking = viewModelScope.launch {
            val uid = authRepository.getCurrentUser()?.uid
            // Sin sesión no hay nada que aceptar: la salida la lleva `SessionViewModel`.
            val status = if (uid == null) TermsStatus.UNKNOWN else checkTerms(uid)
            settled = status != TermsStatus.UNKNOWN
            _uiState.update { it.copy(gate = if (status == TermsStatus.PENDING) TermsGate.REQUIRED else TermsGate.OPEN) }
        }
    }

    fun accept() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        // Se entra ya: sin conexión la escritura no termina, y se manda sola cuando vuelva.
        _uiState.update { it.copy(gate = TermsGate.OPEN) }
        viewModelScope.launch {
            acceptTerms(uid).onFailure { crashReporter.recordFailure(ACCEPT_FAILED_CONTEXT, it.message) }
        }
    }

    fun signOut() {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            // Si sale bien no hay nada más que hacer: `SessionViewModel` lleva a la entrada.
            signOutUseCase().onFailure { _uiState.update { it.copy(isSigningOut = false) } }
        }
    }

    private companion object {
        const val ACCEPT_FAILED_CONTEXT = "terms_accept_failed"
    }
}
