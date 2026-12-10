package com.albertomedina.apark.presentation.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.domain.model.latestKm
import com.albertomedina.apark.domain.model.parseEuroCents
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.usecase.DeleteMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.ObserveMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.RestoreMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.SaveMaintenanceUseCase
import com.albertomedina.apark.utils.catchListenerFailure
import com.albertomedina.apark.utils.todayFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * El historial de mantenimiento de un vehículo (spec 027): la sección del detalle y la pantalla
 * completa usan uno cada una. Como `RemindersViewModel`: las escrituras se lanzan y no se esperan —sin
 * conexión no terminarían—, el caché las enseña al momento, y solo un fallo vuelve como aviso.
 */
class MaintenanceViewModel(
    private val authRepository: AuthRepository,
    private val observeMaintenance: ObserveMaintenanceUseCase,
    private val saveMaintenance: SaveMaintenanceUseCase,
    private val deleteMaintenance: DeleteMaintenanceUseCase,
    private val restoreMaintenance: RestoreMaintenanceUseCase,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(MaintenanceUiState())
    val uiState: StateFlow<MaintenanceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { todayFlow().collect { today -> _uiState.update { it.copy(today = today) } } }
    }

    fun onEvent(event: MaintenanceEvent) {
        when (event) {
            is MaintenanceEvent.Started -> start(event.vehicleId)
            is MaintenanceEvent.AddOpened -> openNew(event.type, event.date)
            is MaintenanceEvent.EditOpened ->
                _uiState.update { it.copy(viewing = null, form = MaintenanceForm.editing(event.record, event.costText)) }
            MaintenanceEvent.FormDismissed -> _uiState.update { it.copy(form = null) }
            is MaintenanceEvent.TypeSelected -> updateForm { it.copy(type = event.type) }
            is MaintenanceEvent.TitleChanged -> updateForm { it.copy(title = event.title.take(MaintenanceRecord.TITLE_MAX_LENGTH)) }
            is MaintenanceEvent.DateChanged -> updateForm { it.copy(date = event.date) }
            is MaintenanceEvent.KmChanged -> updateForm { it.copy(km = event.km.filter(Char::isDigit).take(7)) }
            is MaintenanceEvent.CostChanged -> updateForm { it.copy(cost = event.cost.take(12)) }
            is MaintenanceEvent.WorkshopChanged ->
                updateForm { it.copy(workshop = event.workshop.take(MaintenanceRecord.WORKSHOP_MAX_LENGTH)) }
            is MaintenanceEvent.NoteChanged -> updateForm { it.copy(note = event.note.take(MaintenanceRecord.NOTE_MAX_LENGTH)) }
            MaintenanceEvent.FormConfirmed -> save()
            is MaintenanceEvent.Viewed -> _uiState.update { it.copy(viewing = event.record) }
            MaintenanceEvent.ViewDismissed -> _uiState.update { it.copy(viewing = null) }
            is MaintenanceEvent.DeleteRequested -> delete(event.record)
            is MaintenanceEvent.Undo -> write { vehicleId -> restoreMaintenance(vehicleId, event.previous, event.memberIds) }
            MaintenanceEvent.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun start(vehicleId: String) {
        if (_uiState.value.vehicleId == vehicleId) return
        _uiState.update { it.copy(vehicleId = vehicleId) }
        viewModelScope.launch {
            observeMaintenance(vehicleId)
                // Sin sesión no es un fallo: la salida la lleva `SessionViewModel` (spec 021).
                .catchListenerFailure({ authRepository.getCurrentUser() != null }) { error ->
                    crashReporter.recordError(error, MAINTENANCE_LISTENER_CONTEXT)
                    _uiState.update { it.copy(loadFailed = true) }
                }
                .collect { records -> _uiState.update { it.copy(records = records, loadFailed = false) } }
        }
    }

    /** Nueva, hoy por defecto; o con el tipo y la fecha de un vencimiento recién hecho (criterio 8). */
    private fun openNew(type: MaintenanceType?, date: LocalDate?) {
        val day = date ?: _uiState.value.today ?: return
        _uiState.update { it.copy(form = MaintenanceForm(type = type, date = day)) }
    }

    private fun save() {
        val form = _uiState.value.form ?: return
        val createdBy = form.editing?.createdBy ?: authRepository.getCurrentUser()?.uid ?: return
        val record = form.toRecord(createdBy) ?: return
        // El formulario se cierra ya: la intervención aparece en cuanto la recoge el caché.
        _uiState.update { it.copy(form = null) }
        write { vehicleId -> saveMaintenance(vehicleId, record, isNew = form.editing == null) }
    }

    private fun delete(record: MaintenanceRecord) {
        _uiState.update { it.copy(viewing = null, message = MaintenanceMessage.Deleted(record)) }
        write { vehicleId -> deleteMaintenance(vehicleId, record.id) }
    }

    private fun write(block: suspend (vehicleId: String) -> Result<Unit>) {
        val vehicleId = _uiState.value.vehicleId ?: return
        viewModelScope.launch {
            if (block(vehicleId).isFailure) _uiState.update { it.copy(message = MaintenanceMessage.Error) }
        }
    }

    private fun updateForm(change: (MaintenanceForm) -> MaintenanceForm) =
        _uiState.update { state -> state.form?.let { state.copy(form = change(it)) } ?: state }
}

/** Agrupa en Crashlytics los fallos de la escucha del historial (spec 021). */
private const val MAINTENANCE_LISTENER_CONTEXT = "maintenance_listener"

data class MaintenanceUiState(
    val vehicleId: String? = null,
    /** La más reciente primero. */
    val records: List<MaintenanceRecord> = emptyList(),
    val loadFailed: Boolean = false,
    val today: LocalDate? = null,
    val form: MaintenanceForm? = null,
    /** La que se está viendo en su hoja, con todos sus datos. */
    val viewing: MaintenanceRecord? = null,
    val message: MaintenanceMessage? = null
) {
    /** Los últimos kilómetros conocidos, para «Datos» del vehículo. */
    val knownKm get() = records.latestKm()
}

/** El formulario de una intervención, nueva o editada. Al editar, el tipo también se puede cambiar. */
data class MaintenanceForm(
    val editing: MaintenanceRecord? = null,
    val type: MaintenanceType? = null,
    val title: String = "",
    val date: LocalDate? = null,
    val km: String = "",
    val cost: String = "",
    val workshop: String = "",
    val note: String = ""
) {
    val isCustom: Boolean get() = type == MaintenanceType.CUSTOM

    private val kmValue: Int? get() = km.toIntOrNull()?.takeIf { it <= MaintenanceRecord.KM_MAX }
    private val costValue: Int? get() = parseEuroCents(cost)

    /** Lo escrito en el coste no es un importe: se marca el campo. Vacío vale, porque es opcional. */
    val costInvalid: Boolean get() = cost.isNotBlank() && costValue == null

    val canSubmit: Boolean
        get() = type != null && date != null && (!isCustom || title.isNotBlank()) &&
            (km.isEmpty() || kmValue != null) && !costInvalid

    fun toRecord(createdBy: String): MaintenanceRecord? {
        if (!canSubmit) return null
        val type = type ?: return null
        val date = date ?: return null
        return MaintenanceRecord(
            id = editing?.id ?: "",
            type = type.code,
            title = title,
            date = date.toString(),
            km = kmValue,
            costCents = if (cost.isBlank()) null else costValue,
            workshop = workshop,
            note = note,
            createdBy = createdBy
        )
    }

    companion object {
        /** [costText] es el coste ya escrito como se teclea en ese idioma («120,50»), o `""`. */
        fun editing(record: MaintenanceRecord, costText: String) = MaintenanceForm(
            editing = record,
            type = record.maintenanceType,
            title = record.title,
            date = record.day,
            km = record.km?.toString() ?: "",
            cost = costText,
            workshop = record.workshop,
            note = record.note
        )
    }
}

sealed interface MaintenanceMessage {
    data class Deleted(val previous: MaintenanceRecord) : MaintenanceMessage
    data object Error : MaintenanceMessage
}

sealed interface MaintenanceEvent {
    data class Started(val vehicleId: String) : MaintenanceEvent
    /** Con [type] y [date], desde «Hecho» en un vencimiento; sin ellos, una nueva de hoy. */
    data class AddOpened(val type: MaintenanceType? = null, val date: LocalDate? = null) : MaintenanceEvent
    data class EditOpened(val record: MaintenanceRecord, val costText: String) : MaintenanceEvent
    data object FormDismissed : MaintenanceEvent
    data class TypeSelected(val type: MaintenanceType) : MaintenanceEvent
    data class TitleChanged(val title: String) : MaintenanceEvent
    data class DateChanged(val date: LocalDate) : MaintenanceEvent
    data class KmChanged(val km: String) : MaintenanceEvent
    data class CostChanged(val cost: String) : MaintenanceEvent
    data class WorkshopChanged(val workshop: String) : MaintenanceEvent
    data class NoteChanged(val note: String) : MaintenanceEvent
    data object FormConfirmed : MaintenanceEvent
    data class Viewed(val record: MaintenanceRecord) : MaintenanceEvent
    data object ViewDismissed : MaintenanceEvent
    data class DeleteRequested(val record: MaintenanceRecord) : MaintenanceEvent
    /** «Deshacer» un borrado; [memberIds], para saber si su autor sigue siendo miembro. */
    data class Undo(val previous: MaintenanceRecord, val memberIds: Set<String>) : MaintenanceEvent
    data object MessageShown : MaintenanceEvent
}
