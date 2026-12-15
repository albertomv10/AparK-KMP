package com.albertomedina.apark.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.albertomedina.apark.domain.model.RegulatedParking
import com.albertomedina.apark.domain.model.ScheduledReminder
import com.albertomedina.apark.domain.repository.ParkingReminderStore
import com.albertomedina.apark.domain.repository.ReminderChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** [ParkingReminderStore] sobre el DataStore de la app, el mismo de las preferencias. */
class DataStoreParkingReminderStore(
    private val dataStore: DataStore<Preferences>
) : ParkingReminderStore {

    // Un fichero ilegible no debe impedir nada: se lee como si no hubiera avisos programados.
    private val preferences = dataStore.data.catch { emit(emptyPreferences()) }

    override val scheduled: Flow<Map<String, ScheduledReminder>> =
        preferences.map { decodeReminders(it[SCHEDULED]) }

    override suspend fun put(reminder: ScheduledReminder) {
        dataStore.edit {
            val current = decodeReminders(it[SCHEDULED]) + (reminder.vehicleId to reminder)
            it[SCHEDULED] = encodeReminders(current)
        }
    }

    override suspend fun remove(vehicleId: String) {
        dataStore.edit {
            val current = decodeReminders(it[SCHEDULED]) - vehicleId
            it[SCHEDULED] = encodeReminders(current)
        }
    }

    override val lastChoice: Flow<ReminderChoice> = preferences.map {
        ReminderChoice(
            minutesBefore = it[LAST_MINUTES]?.takeIf { m -> m in RegulatedParking.reminderMinutes }
                ?: RegulatedParking.DEFAULT_REMINDER_MINUTES,
            asAlarm = it[LAST_AS_ALARM] ?: false
        )
    }

    override suspend fun rememberChoice(choice: ReminderChoice) {
        dataStore.edit {
            it[LAST_MINUTES] = choice.minutesBefore
            it[LAST_AS_ALARM] = choice.asAlarm
        }
    }

    private companion object {
        val SCHEDULED = stringPreferencesKey("parking_reminders")
        val LAST_MINUTES = intPreferencesKey("parking_reminder_minutes")
        val LAST_AS_ALARM = booleanPreferencesKey("parking_reminder_alarm")
    }
}

private val json = Json { ignoreUnknownKeys = true }
private val listSerializer = ListSerializer(ScheduledReminder.serializer())

/** La lista guardada, por vehículo. Algo ilegible cuenta como vacío. */
internal fun decodeReminders(raw: String?): Map<String, ScheduledReminder> =
    if (raw.isNullOrBlank()) emptyMap()
    else runCatching { json.decodeFromString(listSerializer, raw) }
        .getOrDefault(emptyList())
        .associateBy { it.vehicleId }

internal fun encodeReminders(reminders: Map<String, ScheduledReminder>): String =
    json.encodeToString(listSerializer, reminders.values.toList())
