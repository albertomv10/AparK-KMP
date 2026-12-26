package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.notifications.DeviceRegistration
import com.albertomedina.apark.domain.notifications.NotificationRepository
import com.albertomedina.apark.domain.notifications.NotificationSettings
import com.albertomedina.apark.domain.notifications.NotificationType
import com.albertomedina.apark.domain.notifications.PushMessaging
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.settings.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

// Las notificaciones de la spec 033: lo que la persona elige y el registro de este móvil.

/** Los ajustes de la cuenta con sesión, y los de por defecto sin ella. Cambian con la cuenta. */
class ObserveNotificationSettingsUseCase(
    private val authRepository: AuthRepository,
    private val repository: NotificationRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<NotificationSettings> = authRepository.authStateChanges
        .map { it?.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid -> if (uid == null) flowOf(NotificationSettings()) else repository.observeSettings(uid) }
}

class SetNotificationEnabledUseCase(
    private val authRepository: AuthRepository,
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(type: NotificationType, enabled: Boolean): Result<Unit> {
        val uid = authRepository.getCurrentUser()?.uid ?: return Result.failure(IllegalStateException("No session"))
        return repository.setEnabled(uid, type, enabled)
    }
}

/** Silencia o vuelve a activar un vehículo **para quien lo pide**: los demás miembros no cambian. */
class SetVehicleMutedUseCase(
    private val authRepository: AuthRepository,
    private val repository: NotificationRepository
) {
    suspend operator fun invoke(vehicleId: String, muted: Boolean): Result<Unit> {
        val uid = authRepository.getCurrentUser()?.uid ?: return Result.failure(IllegalStateException("No session"))
        return repository.setMuted(uid, vehicleId, muted)
    }
}

/**
 * Apunta este móvil en `users/{uid}/devices` para que el servidor le mande los avisos.
 *
 * Se llama en cada entrada y con cada token nuevo, pero solo escribe si algo cambió —la cuenta, el
 * token o el idioma— o si hace una semana que no lo hace: eso mantiene lejos su `expiresAt`, a 60 días.
 */
class RegisterDeviceUseCase(
    private val repository: NotificationRepository,
    private val push: PushMessaging,
    private val settings: SettingsRepository,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    suspend operator fun invoke(uid: String, newToken: String? = null): Result<Unit> {
        val token = newToken ?: try {
            push.token()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        } ?: return Result.success(Unit)

        val installId = settings.installId()
        val language = push.language()
        val key = registrationKey(uid, installId, token, language)
        val at = now()
        if (!needsRegistration(settings.lastDeviceRegistration(), key, at)) return Result.success(Unit)

        return repository.registerDevice(uid, DeviceRegistration(installId, token, push.platform, language, at))
            .onSuccess { settings.setLastDeviceRegistration("$key|$at") }
    }

    companion object {
        /** Cada cuánto se reescribe aunque nada cambie, para que la política TTL no lo borre. */
        const val REFRESH_MS = 7L * 24 * 60 * 60 * 1000

        fun registrationKey(uid: String, installId: String, token: String, language: String) =
            "$uid|$installId|$token|$language"

        /** [last] es `"<clave>|<cuándo>"`, como lo guarda este caso de uso. */
        fun needsRegistration(last: String?, key: String, now: Long): Boolean {
            if (last == null) return true
            val separator = last.lastIndexOf('|')
            if (separator < 0 || last.substring(0, separator) != key) return true
            val at = last.substring(separator + 1).toLongOrNull() ?: return true
            return now - at >= REFRESH_MS || now < at
        }
    }
}

/**
 * Borra este móvil de la cuenta, antes de cerrar la sesión: las reglas solo dejan hacerlo con ella.
 * Sin red, el borrado no termina nunca, así que se espera poco: si no llega, lo arreglan
 * `claimDeviceToken`, cuando otra cuenta registre este token, y la política TTL.
 */
class UnregisterDeviceUseCase(
    private val repository: NotificationRepository,
    private val settings: SettingsRepository
) {
    suspend operator fun invoke(uid: String) {
        withTimeoutOrNull(TIMEOUT_MS) { repository.unregisterDevice(uid, settings.installId()) }
        settings.setLastDeviceRegistration(null)
    }

    private companion object {
        const val TIMEOUT_MS = 3_000L
    }
}
