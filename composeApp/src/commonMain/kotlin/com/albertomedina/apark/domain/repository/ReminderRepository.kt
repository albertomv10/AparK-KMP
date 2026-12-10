package com.albertomedina.apark.domain.repository

import com.albertomedina.apark.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

/**
 * Los vencimientos de un vehículo (spec 025), en `vehicles/{id}/reminders`.
 *
 * **Las escrituras no terminan hasta que el servidor confirma**, y sin conexión no terminan nunca,
 * aunque el caché ya las enseñe: quien las llama no debe esperarlas para seguir.
 */
interface ReminderRepository {
    /** Todos los del vehículo, en tiempo real. Un error de la escucha se propaga. */
    fun observe(vehicleId: String): Flow<List<Reminder>>

    /**
     * Lo crea. Un tipo fijo usa su código como id —por eso hay uno de cada como mucho—; uno
     * personalizado usa [Reminder.id] si lo trae —«Deshacer» un borrado— o uno nuevo.
     */
    suspend fun create(vehicleId: String, reminder: Reminder): Result<Unit>

    /** Cambia todo menos el tipo: nombre, fechas, kilómetros y nota. */
    suspend fun update(vehicleId: String, reminder: Reminder): Result<Unit>

    suspend fun delete(vehicleId: String, reminderId: String): Result<Unit>
}
