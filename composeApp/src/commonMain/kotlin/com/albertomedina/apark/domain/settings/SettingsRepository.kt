package com.albertomedina.apark.domain.settings

import kotlinx.coroutines.flow.Flow

/**
 * Preferencias que viven **en el dispositivo**, no en Firestore.
 *
 * Aquí solo va lo que es de este móvil y de nadie más: el tema, el idioma, quién es este móvil para
 * las notificaciones. Qué avisos quiere cada uno no: eso lo lee una Cloud Function, así que vive en
 * `users/{uid}` (spec 033).
 */
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)

    /**
     * Si en este móvil ya se vio el carrusel de bienvenida (spec 031). Es del móvil y no de la
     * cuenta: quien instala la app en otro teléfono lo vuelve a ver, y quien cierra sesión, no.
     */
    val welcomeSeen: Flow<Boolean>
    suspend fun setWelcomeSeen()

    /**
     * El id de esta instalación (spec 033): el del documento `users/{uid}/devices/{id}`. Se crea la
     * primera vez que se pide y no cambia hasta reinstalar o borrar los datos de la app.
     */
    suspend fun installId(): String

    /** Si ya se ofreció en este móvil activar las notificaciones (spec 033). Se ofrece una vez. */
    val notificationsAsked: Flow<Boolean>
    suspend fun setNotificationsAsked()

    /**
     * Lo último que este móvil registró en `devices`, para no reescribirlo en cada arranque: una
     * clave opaca que construye `RegisterDeviceUseCase`, o `null`.
     */
    suspend fun lastDeviceRegistration(): String?
    suspend fun setLastDeviceRegistration(value: String?)

    /**
     * El último vehículo que [userId] aparcó **con este móvil** (spec 036), o `null`: con el que se abre
     * el mapa. Uno por cuenta, para que quien entre después en el mismo móvil no herede el de otro.
     */
    suspend fun lastParkedVehicle(userId: String): String?
    suspend fun setLastParkedVehicle(userId: String, vehicleId: String?)

    /**
     * Qué versión de las normas de uso sabe **este móvil** que aceptó [userId] (spec 037), 0 si no lo sabe.
     * Lo que cuenta es lo guardado en su cuenta; esto es para no preguntarlo en cada arranque.
     */
    suspend fun acceptedTerms(userId: String): Int
    suspend fun setAcceptedTerms(userId: String, version: Int)
}
