package com.albertomedina.apark.domain.repository

import com.albertomedina.apark.domain.model.ScheduledReminder
import kotlinx.coroutines.flow.Flow

/**
 * Lo que este móvil ha programado para el aparcamiento regulado, y lo último que se eligió en la hoja
 * (spec 030). Es del móvil, no de la cuenta: vive en el DataStore, no en Firestore.
 */
interface ParkingReminderStore {
    val scheduled: Flow<Map<String, ScheduledReminder>>
    suspend fun put(reminder: ScheduledReminder)
    suspend fun remove(vehicleId: String)

    /** La antelación y «Como alarma» de la última vez, para proponerlos la siguiente. */
    val lastChoice: Flow<ReminderChoice>
    suspend fun rememberChoice(choice: ReminderChoice)
}

data class ReminderChoice(val minutesBefore: Int, val asAlarm: Boolean)
