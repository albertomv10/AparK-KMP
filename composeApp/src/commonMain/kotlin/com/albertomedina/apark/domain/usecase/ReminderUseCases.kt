package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.domain.model.VehicleReminders
import com.albertomedina.apark.domain.model.soonestFirst
import com.albertomedina.apark.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Los vencimientos de un vehículo, el más próximo primero (spec 025). Para el detalle. */
class ObserveRemindersUseCase(private val repository: ReminderRepository) {
    operator fun invoke(vehicleId: String): Flow<List<Reminder>> =
        repository.observe(vehicleId).map { it.soonestFirst() }
}

/**
 * Los vencimientos de varios vehículos a la vez, por su id: para «Pendiente» y la chapita. Calcado de
 * [ObserveOpenIncidentsUseCase]: **una escucha por vehículo**, que el SDK comparte con la del detalle;
 * **cada una recoge su propio error**, y con la sesión viva llama a [onFailure] y ese vehículo pasa a
 * [VehicleReminders.Failed]. Emite cuando todos han respondido una vez.
 */
class ObserveVehicleRemindersUseCase(private val repository: ReminderRepository) {
    operator fun invoke(
        vehicleIds: Set<String>,
        isSignedIn: () -> Boolean,
        onFailure: (Throwable) -> Unit
    ): Flow<Map<String, VehicleReminders>> {
        if (vehicleIds.isEmpty()) return flowOf(emptyMap())
        val perVehicle = vehicleIds.map { id ->
            repository.observe(id)
                .map<_, VehicleReminders> { VehicleReminders.Loaded(it.soonestFirst()) }
                .catch { error ->
                    if (isSignedIn()) {
                        onFailure(error)
                        emit(VehicleReminders.Failed)
                    }
                }
                .map { id to it }
        }
        return combine(perVehicle) { it.toMap() }.distinctUntilChanged()
    }
}

/**
 * Guarda un vencimiento nuevo o editado, con lo que exigen las reglas: el nombre solo en uno
 * personalizado, recortado y hasta 40; la nota, hasta 280; y los kilómetros solo en una revisión, y
 * dentro de lo razonable. Crear con el [Reminder.id] de uno borrado es su «Deshacer».
 */
class SaveReminderUseCase(private val repository: ReminderRepository) {
    suspend operator fun invoke(vehicleId: String, reminder: Reminder, isNew: Boolean): Result<Unit> {
        val clean = reminder.normalized()
        return if (isNew) repository.create(vehicleId, clean) else repository.update(vehicleId, clean)
    }
}

fun Reminder.normalized(): Reminder {
    val kind = reminderKind
    return copy(
        title = if (kind == ReminderKind.CUSTOM) title.trim().take(Reminder.TITLE_MAX_LENGTH) else "",
        note = note.trim().take(Reminder.NOTE_MAX_LENGTH),
        dueKm = dueKm?.takeIf { kind == ReminderKind.SERVICE && it in 0..Reminder.KM_MAX }
    )
}

/**
 * Lo marca como hecho el día [done] (spec 025, criterio 6). Con [next], pasa a esa fecha y recuerda
 * cuándo se hizo; sin ella —solo uno personalizado puede quedarse sin siguiente— se borra.
 */
class CompleteReminderUseCase(private val repository: ReminderRepository) {
    suspend operator fun invoke(vehicleId: String, reminder: Reminder, done: LocalDate, next: LocalDate?): Result<Unit> =
        if (next != null) {
            repository.update(vehicleId, reminder.copy(dueDate = next.toString(), lastDoneDate = done.toString()))
        } else {
            repository.delete(vehicleId, reminder.id)
        }
}

class DeleteReminderUseCase(private val repository: ReminderRepository) {
    suspend operator fun invoke(vehicleId: String, reminderId: String): Result<Unit> =
        repository.delete(vehicleId, reminderId)
}
