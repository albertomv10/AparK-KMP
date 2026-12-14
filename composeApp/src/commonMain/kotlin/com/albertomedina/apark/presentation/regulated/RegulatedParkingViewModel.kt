package com.albertomedina.apark.presentation.regulated

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.regulated_channel
import apark.composeapp.generated.resources.regulated_channel_alarm
import apark.composeapp.generated.resources.regulated_notification_text
import com.albertomedina.apark.domain.model.RegulatedParking
import com.albertomedina.apark.domain.model.ScheduledReminder
import com.albertomedina.apark.domain.model.regulatedEndAt
import com.albertomedina.apark.domain.model.regulatedEndIn
import com.albertomedina.apark.domain.model.reminderOptions
import com.albertomedina.apark.domain.reminders.ParkingReminders
import com.albertomedina.apark.domain.repository.ParkingReminderStore
import com.albertomedina.apark.domain.repository.ReminderChoice
import com.albertomedina.apark.domain.usecase.SetRegulatedUntilUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * La hoja del aparcamiento regulado (spec 030): la hora de fin, cuánto antes avisa y si suena como
 * alarma. Guardar escribe la hora en el vehículo **sin esperar**, porque es para usarlo también sin
 * cobertura, y programa el aviso en este móvil.
 */
class RegulatedParkingViewModel(
    private val setRegulatedUntil: SetRegulatedUntilUseCase,
    private val store: ParkingReminderStore,
    private val reminders: ParkingReminders,
    private val clock: Clock = Clock.System
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegulatedUiState())
    val uiState: StateFlow<RegulatedUiState> = _uiState.asStateFlow()

    fun exactAvailable(): Boolean = reminders.exactAvailable()
    fun alarmSupported(): Boolean = reminders.alarmSupported()
    fun fullScreenAvailable(): Boolean = reminders.fullScreenAvailable()

    fun onEvent(event: RegulatedEvent) {
        when (event) {
            is RegulatedEvent.Started -> start(event)
            is RegulatedEvent.ShortcutChosen ->
                _uiState.update { it.copy(until = regulatedEndIn(event.duration, clock.now())) }
            is RegulatedEvent.TimePicked ->
                _uiState.update { it.copy(until = regulatedEndAt(event.time, clock.now(), TimeZone.currentSystemDefault())) }
            is RegulatedEvent.MinutesChosen -> _uiState.update { it.copy(minutesBefore = event.minutes) }
            is RegulatedEvent.AlarmToggled -> _uiState.update { it.copy(asAlarm = event.asAlarm) }
            RegulatedEvent.Saved -> save()
            RegulatedEvent.Removed -> remove()
        }
    }

    /**
     * Cada vez que se abre la hoja, desde lo que tiene **ahora** el vehículo: el ViewModel sobrevive
     * entre aperturas, y la hora puede haberla cambiado otro móvil mientras tanto.
     */
    private fun start(event: RegulatedEvent.Started) {
        val existing = event.regulatedUntil?.let(Instant::fromEpochMilliseconds)
        _uiState.value = RegulatedUiState(
            vehicleId = event.vehicleId,
            vehicleName = event.vehicleName,
            existingUntil = existing,
            // Una hora que ya pasó no se propone: hay que elegir otra.
            until = existing?.takeIf { it > clock.now() }
        )
        viewModelScope.launch {
            val scheduled = store.scheduled.first()[event.vehicleId]
            val choice = store.lastChoice.first()
            _uiState.update {
                it.copy(
                    // Si este móvil ya la había programado, lo que eligió entonces; si no, lo último.
                    minutesBefore = scheduled?.minutesBefore ?: choice.minutesBefore,
                    asAlarm = scheduled?.asAlarm ?: choice.asAlarm
                )
            }
        }
    }

    private fun save() {
        val state = _uiState.value
        val until = state.until ?: return
        val now = clock.now()
        if (until <= now) return
        viewModelScope.launch {
            val minutes = state.effectiveMinutes(now)
            if (minutes == null) {
                store.remove(state.vehicleId)
                reminders.cancel(state.vehicleId)
            } else {
                reminders.prepare(getString(Res.string.regulated_channel), getString(Res.string.regulated_channel_alarm))
                val time = until.toLocalDateTime(TimeZone.currentSystemDefault())
                val reminder = ScheduledReminder(
                    vehicleId = state.vehicleId,
                    until = until.toEpochMilliseconds(),
                    minutesBefore = minutes,
                    asAlarm = state.asAlarm && reminders.alarmSupported(),
                    title = state.vehicleName,
                    text = getString(Res.string.regulated_notification_text, clockText(LocalTime(time.hour, time.minute))),
                    createdAt = now.toEpochMilliseconds()
                )
                // Primero se apunta, y después se programa y se escribe: así la reconciliación, que
                // compara lo apuntado con la hora del vehículo, ve este aviso como recién hecho y no
                // lo confunde con el anterior cuando la hora nueva vuelve por la escucha.
                store.put(reminder)
                val asAlarm = reminders.schedule(reminder)
                if (asAlarm != reminder.asAlarm) store.put(reminder.copy(asAlarm = asAlarm))
            }
            store.rememberChoice(ReminderChoice(state.minutesBefore, state.asAlarm))
            // Sin esperar: sin conexión no vuelve nunca, y la caché ya lo enseña.
            launch { setRegulatedUntil(state.vehicleId, until) }
        }
    }

    private fun remove() {
        val vehicleId = _uiState.value.vehicleId
        viewModelScope.launch {
            store.remove(vehicleId)
            reminders.cancel(vehicleId)
            launch { setRegulatedUntil(vehicleId, null) }
        }
    }
}

data class RegulatedUiState(
    val vehicleId: String = "",
    val vehicleName: String = "",
    /** La que ya tenía el vehículo al abrir la hoja: con ella, sale «Quitar la hora». */
    val existingUntil: Instant? = null,
    val until: Instant? = null,
    val minutesBefore: Int = RegulatedParking.DEFAULT_REMINDER_MINUTES,
    val asAlarm: Boolean = false
) {
    /**
     * La antelación que se usará: la elegida si aún da tiempo, o la mayor que lo dé. `null` si termina
     * tan pronto que no da tiempo a avisar antes.
     */
    fun effectiveMinutes(now: Instant): Int? {
        val until = until ?: return null
        val options = reminderOptions(until, now)
        return minutesBefore.takeIf { it in options } ?: options.filter { it < minutesBefore }.maxOrNull()
            ?: options.minOrNull()
    }
}

sealed interface RegulatedEvent {
    data class Started(val vehicleId: String, val vehicleName: String, val regulatedUntil: Long?) : RegulatedEvent
    data class ShortcutChosen(val duration: Duration) : RegulatedEvent
    data class TimePicked(val time: LocalTime) : RegulatedEvent
    data class MinutesChosen(val minutes: Int) : RegulatedEvent
    data class AlarmToggled(val asAlarm: Boolean) : RegulatedEvent
    data object Saved : RegulatedEvent
    data object Removed : RegulatedEvent
}

/** «9:00», «21:05»: la hora como se lee en un aparcamiento. */
fun clockText(time: LocalTime): String = "${time.hour}:${time.minute.toString().padStart(2, '0')}"
