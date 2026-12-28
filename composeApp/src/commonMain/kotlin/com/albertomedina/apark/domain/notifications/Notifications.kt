package com.albertomedina.apark.domain.notifications

import kotlinx.coroutines.flow.Flow

/**
 * Los cinco interruptores de *Cuenta* (specs 033 y 035). Los tres avisos de un vencimiento —una semana antes,
 * el día anterior y vencido— comparten [DUE_DATES]. El [key] es el nombre del campo en
 * `users/{uid}.notifications`, el mismo que lee el servidor.
 */
enum class NotificationType(val key: String) {
    PARKING("parking"),
    REGULATED("regulated"),
    INCIDENT_OPENED("incidentOpened"),
    INCIDENT_RESOLVED("incidentResolved"),
    DUE_DATES("dueDates")
}

/**
 * Qué avisos quiere esta persona y qué vehículos ha silenciado. Lo que no ha apagado expresamente
 * está encendido: una cuenta de antes de la spec 033 no tiene ningún campo, y lo recibe todo.
 */
data class NotificationSettings(
    val disabled: Set<NotificationType> = emptySet(),
    val mutedVehicles: Set<String> = emptySet()
) {
    fun isEnabled(type: NotificationType): Boolean = type !in disabled
    fun isMuted(vehicleId: String): Boolean = vehicleId in mutedVehicles
}

/**
 * Las notificaciones push de este móvil: el token de FCM y lo que la plataforma necesite. Cada una
 * tiene la suya, con el SDK nativo de Firebase Messaging, que gitlive no cubre en iOS.
 */
interface PushMessaging {
    /** `android` o `ios`, como lo guardan las reglas. */
    val platform: String

    /** El token de este móvil, o `null` si aún no lo hay: en iOS llega tras el de APNs. */
    suspend fun token(): String?

    /** Cada token nuevo que da FCM: al instalar, al restaurar un móvil o cuando FCM lo rota. */
    val tokenChanges: Flow<String>

    /** `es`, `en` o `fr`: el idioma en que el servidor escribirá los avisos. */
    fun language(): String

    /** Los canales de Android, con su nombre traducido. En iOS no hace nada. */
    fun prepare(parking: String, incidents: String, dueDates: String) {}
}

/** Los idiomas de la app; cualquier otro recibe español, como el resto de la app. */
fun appLanguageOf(code: String?): String = when (code?.lowercase()?.take(2)) {
    "en" -> "en"
    "fr" -> "fr"
    else -> "es"
}

/** Los ajustes de notificaciones de una cuenta y sus móviles, en Firestore. */
interface NotificationRepository {
    fun observeSettings(uid: String): Flow<NotificationSettings>
    suspend fun setEnabled(uid: String, type: NotificationType, enabled: Boolean): Result<Unit>
    suspend fun setMuted(uid: String, vehicleId: String, muted: Boolean): Result<Unit>
    suspend fun registerDevice(uid: String, device: DeviceRegistration): Result<Unit>
    suspend fun unregisterDevice(uid: String, installId: String): Result<Unit>
}

/** Un móvil, como se guarda en `users/{uid}/devices/{installId}`. */
data class DeviceRegistration(
    val installId: String,
    val token: String,
    val platform: String,
    val language: String,
    val at: Long
)
