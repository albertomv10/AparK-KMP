package com.albertomedina.apark.data.repository

import com.albertomedina.apark.data.util.FirestoreConstants
import com.albertomedina.apark.domain.notifications.DeviceRegistration
import com.albertomedina.apark.domain.notifications.NotificationRepository
import com.albertomedina.apark.domain.notifications.NotificationSettings
import com.albertomedina.apark.domain.notifications.NotificationType
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.fromMilliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlin.coroutines.cancellation.CancellationException

/**
 * Los ajustes de notificaciones viven en `users/{uid}` (spec 033), junto al nombre, y los móviles en
 * `users/{uid}/devices`. Se escribe siempre con `update` y rutas, nunca con `set`: el documento es de
 * varias specs, y una versión antigua que no conoce estos campos no los toca.
 */
class FirestoreNotificationRepository(
    private val firestore: FirebaseFirestore
) : NotificationRepository {

    private fun user(uid: String) = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(uid)

    override fun observeSettings(uid: String): Flow<NotificationSettings> =
        user(uid).snapshots.map { snapshot ->
            if (!snapshot.exists) return@map NotificationSettings()
            snapshot.data(NotificationDocument.serializer()).toSettings()
        }

    override suspend fun setEnabled(uid: String, type: NotificationType, enabled: Boolean): Result<Unit> = attempt {
        user(uid).update("$NOTIFICATIONS.${type.key}" to enabled)
    }

    override suspend fun setMuted(uid: String, vehicleId: String, muted: Boolean): Result<Unit> = attempt {
        user(uid).update(
            MUTED_VEHICLES to if (muted) FieldValue.arrayUnion(vehicleId) else FieldValue.arrayRemove(vehicleId)
        )
    }

    override suspend fun registerDevice(uid: String, device: DeviceRegistration): Result<Unit> = attempt {
        user(uid).collection(DEVICES).document(device.installId).set(
            DeviceDocument(
                token = device.token,
                platform = device.platform,
                language = device.language,
                updatedAt = device.at,
                expiresAt = Timestamp.fromMilliseconds((device.at + DEVICE_TTL_MS).toDouble())
            )
        )
    }

    override suspend fun unregisterDevice(uid: String, installId: String): Result<Unit> = attempt {
        user(uid).collection(DEVICES).document(installId).delete()
    }

    private inline fun attempt(block: () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        const val NOTIFICATIONS = "notifications"
        const val MUTED_VEHICLES = "mutedVehicles"
        const val DEVICES = "devices"

        /**
         * Un móvil que no abre la app en 60 días deja de recibir avisos: su documento lo borra la
         * política TTL de `devices`. La app lo renueva al menos cada semana (ver `RegisterDeviceUseCase`).
         */
        const val DEVICE_TTL_MS = 60L * 24 * 60 * 60 * 1000
    }
}

/** Solo los campos de `users/{uid}` que son de esta spec: el resto del documento se ignora. */
@Serializable
private data class NotificationDocument(
    val notifications: Map<String, Boolean> = emptyMap(),
    val mutedVehicles: List<String> = emptyList()
) {
    fun toSettings() = NotificationSettings(
        disabled = NotificationType.entries.filter { notifications[it.key] == false }.toSet(),
        mutedVehicles = mutedVehicles.toSet()
    )
}

@Serializable
private data class DeviceDocument(
    val token: String,
    val platform: String,
    val language: String,
    val updatedAt: Long,
    val expiresAt: Timestamp
)
