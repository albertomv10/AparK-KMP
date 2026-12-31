package com.albertomedina.apark.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.albertomedina.apark.domain.settings.SettingsRepository
import com.albertomedina.apark.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val themeMode: Flow<ThemeMode> = dataStore.data
        // Un fichero corrupto o ilegible no debe impedir que la app arranque: se cae al valor por
        // defecto, que es exactamente cómo se comportaba antes de que existieran las preferencias.
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { ThemeMode.from(it[THEME_MODE]) }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override val welcomeSeen: Flow<Boolean> = dataStore.data
        // Ilegible, se enseña el carrusel otra vez: es lo que menos daño hace.
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { it[WELCOME_SEEN] ?: false }

    override suspend fun setWelcomeSeen() {
        dataStore.edit { it[WELCOME_SEEN] = true }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun installId(): String {
        dataStore.data.catch { emit(emptyPreferences()) }.first()[INSTALL_ID]?.let { return it }
        var id = ""
        // Dentro de `edit`, por si dos llamadas llegan a la vez: la segunda ve la primera.
        dataStore.edit { prefs ->
            id = prefs[INSTALL_ID] ?: Uuid.random().toString().also { prefs[INSTALL_ID] = it }
        }
        return id
    }

    override val notificationsAsked: Flow<Boolean> = dataStore.data
        // Ilegible, no se vuelve a preguntar: es la opción que menos molesta.
        .catch { emit(emptyPreferences()) }
        .map { it[NOTIFICATIONS_ASKED] ?: false }

    override suspend fun setNotificationsAsked() {
        dataStore.edit { it[NOTIFICATIONS_ASKED] = true }
    }

    override suspend fun lastDeviceRegistration(): String? =
        dataStore.data.catch { emit(emptyPreferences()) }.first()[DEVICE_REGISTRATION]

    override suspend fun setLastDeviceRegistration(value: String?) {
        dataStore.edit { prefs ->
            if (value == null) prefs.remove(DEVICE_REGISTRATION) else prefs[DEVICE_REGISTRATION] = value
        }
    }

    override suspend fun lastParkedVehicle(userId: String): String? =
        dataStore.data.catch { emit(emptyPreferences()) }.first()[lastParkedKey(userId)]

    override suspend fun setLastParkedVehicle(userId: String, vehicleId: String?) {
        dataStore.edit { prefs ->
            if (vehicleId == null) prefs.remove(lastParkedKey(userId)) else prefs[lastParkedKey(userId)] = vehicleId
        }
    }

    override suspend fun acceptedTerms(userId: String): Int =
        dataStore.data.catch { emit(emptyPreferences()) }.first()[acceptedTermsKey(userId)] ?: 0

    override suspend fun setAcceptedTerms(userId: String, version: Int) {
        dataStore.edit { it[acceptedTermsKey(userId)] = version }
    }

    private fun acceptedTermsKey(userId: String) = intPreferencesKey("terms_accepted_$userId")

    private fun lastParkedKey(userId: String) = stringPreferencesKey("last_parked_$userId")

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")
        val INSTALL_ID = stringPreferencesKey("install_id")
        val NOTIFICATIONS_ASKED = booleanPreferencesKey("notifications_asked")
        val DEVICE_REGISTRATION = stringPreferencesKey("device_registration")
    }
}
