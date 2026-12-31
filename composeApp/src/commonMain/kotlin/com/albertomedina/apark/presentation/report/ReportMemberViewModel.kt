package com.albertomedina.apark.presentation.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.model.NotAVehicleMemberException
import com.albertomedina.apark.domain.model.ReportReason
import com.albertomedina.apark.domain.usecase.ReportMemberUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Hace falta un motivo, y «Otra cosa» obliga a contarlo. El servidor comprueba lo mismo. */
internal fun canSendReport(reason: ReportReason?, comment: String): Boolean =
    reason != null && (reason != ReportReason.OTHER || comment.isNotBlank())

enum class ReportError {
    /** Sin conexión, o cualquier otro fallo: se puede volver a intentar. */
    NOT_SENT,

    /** Uno de los dos ya no está en el vehículo. */
    NOT_MEMBER
}

data class ReportUiState(
    val reason: ReportReason? = null,
    val comment: String = "",
    val isSending: Boolean = false,
    val sent: Boolean = false,
    val error: ReportError? = null
) {
    val canSend: Boolean get() = !isSending && canSendReport(reason, comment)
}

sealed interface ReportEvent {
    data class ReasonSelected(val reason: ReportReason) : ReportEvent
    data class CommentChanged(val comment: String) : ReportEvent
    data class SendClicked(val vehicleId: String, val memberId: String) : ReportEvent

    /** La hoja se ha cerrado: la próxima vez empieza en blanco. */
    data object Dismissed : ReportEvent
}

/** La hoja de denunciar a un miembro (spec 037). Si falla, lo escrito se queda donde estaba. */
class ReportMemberViewModel(
    private val reportMember: ReportMemberUseCase,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    private var sending: Job? = null

    fun onEvent(event: ReportEvent) {
        when (event) {
            is ReportEvent.ReasonSelected -> _uiState.update { it.copy(reason = event.reason) }
            is ReportEvent.CommentChanged -> _uiState.update { it.copy(comment = event.comment) }
            is ReportEvent.SendClicked -> send(event.vehicleId, event.memberId)
            ReportEvent.Dismissed -> {
                sending?.cancel()
                _uiState.value = ReportUiState()
            }
        }
    }

    private fun send(vehicleId: String, memberId: String) {
        val state = _uiState.value
        val reason = state.reason ?: return
        if (!state.canSend) return
        _uiState.update { it.copy(isSending = true, error = null) }
        sending = viewModelScope.launch {
            reportMember(vehicleId, memberId, reason, state.comment).fold(
                onSuccess = { _uiState.update { it.copy(isSending = false, sent = true) } },
                onFailure = { error ->
                    val notMember = error is NotAVehicleMemberException
                    if (!notMember) crashReporter.recordFailure(REPORT_FAILED_CONTEXT, error.message)
                    _uiState.update {
                        it.copy(isSending = false, error = if (notMember) ReportError.NOT_MEMBER else ReportError.NOT_SENT)
                    }
                }
            )
        }
    }

    private companion object {
        const val REPORT_FAILED_CONTEXT = "report_member_failed"
    }
}
