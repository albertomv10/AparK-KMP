package com.albertomedina.apark.presentation.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.domain.model.firstItvEstimate
import com.albertomedina.apark.domain.model.hasItvRules
import com.albertomedina.apark.domain.model.parseDay
import com.albertomedina.apark.domain.model.proposedNextDue
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.usecase.CompleteReminderUseCase
import com.albertomedina.apark.domain.usecase.DeleteReminderUseCase
import com.albertomedina.apark.domain.usecase.ObserveRemindersUseCase
import com.albertomedina.apark.domain.usecase.SaveReminderUseCase
import com.albertomedina.apark.utils.catchListenerFailure
import com.albertomedina.apark.utils.todayFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Los vencimientos del detalle de un vehículo (spec 025), con el formulario y el diálogo de «Hecho».
 * Como `IncidentsViewModel`: las escrituras se lanzan y no se esperan —sin conexión no terminarían—,
 * el caché las enseña al momento, y solo un fallo vuelve como aviso.
 */
class RemindersViewModel(
    private val authRepository: AuthRepository,
    private val observeReminders: ObserveRemindersUseCase,
    private val saveReminder: SaveReminderUseCase,
    private val completeReminder: CompleteReminderUseCase,
    private val deleteReminder: DeleteReminderUseCase,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemindersUiState())
    val uiState: StateFlow<RemindersUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { todayFlow().collect { today -> _uiState.update { it.copy(today = today) } } }
    }

    fun onEvent(event: RemindersEvent) {
        when (event) {
            is RemindersEvent.Started -> start(event.vehicleId)
            is RemindersEvent.VehicleChanged ->
                _uiState.update { it.copy(vehicleType = event.type, registrationDate = event.registrationDate) }
            RemindersEvent.AddOpened -> _uiState.update { it.copy(form = ReminderForm()) }
            is RemindersEvent.EditOpened -> _uiState.update { it.copy(form = ReminderForm.editing(event.reminder)) }
            RemindersEvent.FormDismissed -> _uiState.update { it.copy(form = null) }
            is RemindersEvent.KindSelected -> updateForm { state, form -> form.withKind(event.kind, state.itvProposal()) }
            is RemindersEvent.TitleChanged -> updateForm { _, form -> form.copy(title = event.title.take(Reminder.TITLE_MAX_LENGTH)) }
            is RemindersEvent.DateChanged -> updateForm { _, form -> form.copy(dueDate = event.date, proposed = false) }
            is RemindersEvent.KmChanged -> updateForm { _, form -> form.copy(km = event.km.filter(Char::isDigit).take(7)) }
            is RemindersEvent.NoteChanged -> updateForm { _, form -> form.copy(note = event.note.take(Reminder.NOTE_MAX_LENGTH)) }
            RemindersEvent.FormConfirmed -> save()
            is RemindersEvent.DoneRequested -> openDone(event.reminder)
            is RemindersEvent.DoneDateChanged -> updateDone { state, done -> done.withDone(event.date, state) }
            is RemindersEvent.NextDateChanged -> updateDone { _, done -> done.copy(next = event.date, nextEdited = true) }
            RemindersEvent.NoNextSelected -> updateDone { _, done -> done.copy(next = null, nextEdited = true) }
            is RemindersEvent.AddToHistoryChanged -> updateDone { _, done -> done.copy(addToHistory = event.checked) }
            RemindersEvent.HistoryRequestHandled -> _uiState.update { it.copy(historyRequest = null) }
            RemindersEvent.DoneDismissed -> _uiState.update { it.copy(done = null) }
            RemindersEvent.DoneConfirmed -> complete()
            is RemindersEvent.DeleteRequested -> delete(event.reminder)
            is RemindersEvent.Undo -> undo(event.previous)
            RemindersEvent.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun start(vehicleId: String) {
        if (_uiState.value.vehicleId == vehicleId) return
        _uiState.update { it.copy(vehicleId = vehicleId) }
        viewModelScope.launch {
            observeReminders(vehicleId)
                // Sin sesión no es un fallo: la salida la lleva `SessionViewModel` (spec 021).
                .catchListenerFailure({ authRepository.getCurrentUser() != null }) { error ->
                    crashReporter.recordError(error, REMINDERS_LISTENER_CONTEXT)
                    _uiState.update { it.copy(loadFailed = true) }
                }
                .collect { reminders -> _uiState.update { it.copy(reminders = reminders, loadFailed = false) } }
        }
    }

    private fun save() {
        val form = _uiState.value.form ?: return
        val reminder = form.toReminder() ?: return
        // El formulario se cierra ya: el vencimiento aparece en cuanto lo recoge el caché.
        _uiState.update { it.copy(form = null) }
        write { vehicleId -> saveReminder(vehicleId, reminder, isNew = form.editing == null) }
    }

    private fun openDone(reminder: Reminder) {
        val state = _uiState.value
        val today = state.today ?: return
        _uiState.update { it.copy(done = DoneForm(reminder, today, null, nextEdited = false).withDone(today, state)) }
    }

    private fun complete() {
        val done = _uiState.value.done ?: return
        if (!done.canConfirm) return
        val history = done.historyType?.takeIf { done.addToHistory }?.let { HistoryRequest(it, done.done) }
        _uiState.update { it.copy(done = null, message = RemindersMessage.Completed(done.reminder), historyRequest = history) }
        write { vehicleId -> completeReminder(vehicleId, done.reminder, done.done, done.next) }
    }

    private fun delete(reminder: Reminder) {
        _uiState.update { it.copy(message = RemindersMessage.Deleted(reminder)) }
        write { vehicleId -> deleteReminder(vehicleId, reminder.id) }
    }

    /**
     * «Deshacer»: si aún existe —se marcó como hecho—, vuelve a sus fechas de antes; si no —se borró, o
     * era uno sin siguiente—, se crea otra vez con su id.
     */
    private fun undo(previous: Reminder) {
        val exists = _uiState.value.reminders.any { it.id == previous.id }
        write { vehicleId -> saveReminder(vehicleId, previous, isNew = !exists) }
    }

    private fun write(block: suspend (vehicleId: String) -> Result<Unit>) {
        val vehicleId = _uiState.value.vehicleId ?: return
        viewModelScope.launch {
            if (block(vehicleId).isFailure) _uiState.update { it.copy(message = RemindersMessage.Error) }
        }
    }

    private fun updateForm(change: (RemindersUiState, ReminderForm) -> ReminderForm) =
        _uiState.update { state -> state.form?.let { state.copy(form = change(state, it)) } ?: state }

    private fun updateDone(change: (RemindersUiState, DoneForm) -> DoneForm) =
        _uiState.update { state -> state.done?.let { state.copy(done = change(state, it)) } ?: state }
}

/** Agrupa en Crashlytics los fallos de la escucha de vencimientos (spec 021). */
private const val REMINDERS_LISTENER_CONTEXT = "reminders_listener"

/** Lo que hay que completar en los datos del vehículo para que la app proponga la ITV. */
enum class ItvMissing { TYPE, REGISTRATION, TYPE_AND_REGISTRATION }

data class RemindersUiState(
    val vehicleId: String? = null,
    /** El tipo y la matrícula del vehículo, para proponer la ITV. Los manda la sección. */
    val vehicleType: String = "",
    val registrationDate: String = "",
    val reminders: List<Reminder> = emptyList(),
    val loadFailed: Boolean = false,
    val today: LocalDate? = null,
    val form: ReminderForm? = null,
    val done: DoneForm? = null,
    val message: RemindersMessage? = null,
    val historyRequest: HistoryRequest? = null
) {
    /** Los tipos fijos que ya tiene: el formulario no los vuelve a ofrecer. */
    val existingKinds: Set<ReminderKind>
        get() = reminders.map { it.reminderKind }.filter { it.isFixed }.toSet()

    /**
     * Qué le falta al vehículo para proponer la ITV (spec 026), o `null` si no le falta nada o si su
     * tipo no tiene reglas: una furgoneta no tendría propuesta aunque se completara.
     */
    val itvMissing: ItvMissing?
        get() {
            val noDate = registrationDate.isBlank()
            return when {
                vehicleType.isBlank() -> if (noDate) ItvMissing.TYPE_AND_REGISTRATION else ItvMissing.TYPE
                hasItvRules(VehicleType.fromCode(vehicleType)) && noDate -> ItvMissing.REGISTRATION
                else -> null
            }
        }

    /** La ITV que se propone al añadirla: según la matriculación, si la hay y hay reglas. */
    fun itvProposal(): LocalDate? = today?.let {
        firstItvEstimate(VehicleType.fromCode(vehicleType), parseDay(registrationDate), it)
    }
}

/**
 * El formulario de un vencimiento, nuevo o editado. Al editar no cambia el tipo.
 *
 * @property proposed la fecha la puso la app —la propuesta de la ITV—; se dice al lado.
 */
data class ReminderForm(
    val editing: Reminder? = null,
    val kind: ReminderKind? = null,
    val title: String = "",
    val dueDate: LocalDate? = null,
    val proposed: Boolean = false,
    val km: String = "",
    val note: String = ""
) {
    val isCustom: Boolean get() = kind == ReminderKind.CUSTOM

    val canSubmit: Boolean
        get() = kind != null && dueDate != null && (!isCustom || title.isNotBlank()) &&
            (km.isEmpty() || (km.toIntOrNull() ?: Int.MAX_VALUE) <= Reminder.KM_MAX)

    /**
     * Elegir el tipo. Si es la ITV y aún no hay fecha —o la que hay es la propuesta de antes—, viene
     * con [itvProposal] ya escrita.
     */
    fun withKind(kind: ReminderKind, itvProposal: LocalDate?): ReminderForm {
        val proposal = if (kind == ReminderKind.ITV) itvProposal else null
        return when {
            proposal != null && (dueDate == null || proposed) -> copy(kind = kind, dueDate = proposal, proposed = true)
            proposed -> copy(kind = kind, dueDate = null, proposed = false)
            else -> copy(kind = kind)
        }
    }

    fun toReminder(): Reminder? {
        if (!canSubmit) return null
        val kind = kind ?: return null
        val date = dueDate ?: return null
        return Reminder(
            id = editing?.id ?: "",
            kind = editing?.kind ?: kind.code,
            title = title,
            dueDate = date.toString(),
            dueKm = km.toIntOrNull(),
            note = note,
            lastDoneDate = editing?.lastDoneDate ?: ""
        )
    }

    companion object {
        fun editing(reminder: Reminder) = ReminderForm(
            editing = reminder,
            kind = reminder.reminderKind,
            title = reminder.title,
            dueDate = reminder.due,
            km = reminder.dueKm?.toString() ?: "",
            note = reminder.note
        )
    }
}

/**
 * El diálogo de «Hecho» (spec 025, criterio 6): cuándo se hizo y la fecha del siguiente, con una
 * propuesta. Cambiar el día de «Hecho» recalcula la propuesta, salvo que ya se haya tocado a mano.
 * [next] `null` es «Sin siguiente», que solo vale en uno personalizado.
 */
data class DoneForm(
    val reminder: Reminder,
    val done: LocalDate,
    val next: LocalDate?,
    val nextEdited: Boolean,
    /** «Apuntarlo en el historial» (spec 027): marcada, si es la ITV o la revisión. */
    val addToHistory: Boolean = MaintenanceType.forReminder(reminder.reminderKind) != null
) {
    /** Con qué tipo iría al historial; `null` si no es mantenimiento, y entonces no hay casilla. */
    val historyType: MaintenanceType? get() = MaintenanceType.forReminder(reminder.reminderKind)

    val allowsNoNext: Boolean get() = reminder.reminderKind == ReminderKind.CUSTOM
    val canConfirm: Boolean get() = next != null || allowsNoNext

    fun withDone(date: LocalDate, state: RemindersUiState): DoneForm {
        val proposal = reminder.proposedNextDue(state.vehicleType, state.registrationDate, date)
        return copy(done = date, next = if (nextEdited) next else proposal)
    }
}

sealed interface RemindersMessage {
    /** Se marcó como hecho; «Deshacer» lo devuelve a como estaba. */
    data class Completed(val previous: Reminder) : RemindersMessage
    data class Deleted(val previous: Reminder) : RemindersMessage
    data object Error : RemindersMessage
}

/** Abrir el formulario del historial con lo que se acaba de hacer (spec 027, criterio 8). */
data class HistoryRequest(val type: MaintenanceType, val date: LocalDate)

sealed interface RemindersEvent {
    data class Started(val vehicleId: String) : RemindersEvent
    data class VehicleChanged(val type: String, val registrationDate: String) : RemindersEvent
    data object AddOpened : RemindersEvent
    data class EditOpened(val reminder: Reminder) : RemindersEvent
    data object FormDismissed : RemindersEvent
    data class KindSelected(val kind: ReminderKind) : RemindersEvent
    data class TitleChanged(val title: String) : RemindersEvent
    data class DateChanged(val date: LocalDate) : RemindersEvent
    data class KmChanged(val km: String) : RemindersEvent
    data class NoteChanged(val note: String) : RemindersEvent
    data object FormConfirmed : RemindersEvent
    data class DoneRequested(val reminder: Reminder) : RemindersEvent
    data class DoneDateChanged(val date: LocalDate) : RemindersEvent
    data class NextDateChanged(val date: LocalDate) : RemindersEvent
    data object NoNextSelected : RemindersEvent
    data object DoneDismissed : RemindersEvent
    data object DoneConfirmed : RemindersEvent
    data class DeleteRequested(val reminder: Reminder) : RemindersEvent
    data class Undo(val previous: Reminder) : RemindersEvent
    data object MessageShown : RemindersEvent
    data class AddToHistoryChanged(val checked: Boolean) : RemindersEvent
    data object HistoryRequestHandled : RemindersEvent
}
