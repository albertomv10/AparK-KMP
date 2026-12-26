package com.albertomedina.apark.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.notifications.NotificationSettings
import com.albertomedina.apark.domain.notifications.NotificationType
import com.albertomedina.apark.domain.notifications.PushMessaging
import com.albertomedina.apark.domain.settings.SettingsRepository
import com.albertomedina.apark.domain.usecase.ObserveNotificationSettingsUseCase
import com.albertomedina.apark.domain.usecase.SetNotificationEnabledUseCase
import com.albertomedina.apark.domain.usecase.SetVehicleMutedUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Los ajustes de notificaciones de la cuenta (spec 033): los interruptores de *Cuenta*, la campana del
 * detalle y el diálogo del permiso. Lo que se ve sale del documento `users/{uid}`, que la caché local
 * actualiza al momento: las escrituras se lanzan y no se esperan, porque sin red no terminan.
 */
class NotificationSettingsViewModel(
    observeSettings: ObserveNotificationSettingsUseCase,
    private val setEnabled: SetNotificationEnabledUseCase,
    private val setMuted: SetVehicleMutedUseCase,
    private val settingsRepository: SettingsRepository,
    private val push: PushMessaging
) : ViewModel() {

    val settings: StateFlow<NotificationSettings> = observeSettings()
        // Un error del listener —la sesión que se va— deja los de por defecto: no hay nada que enseñar.
        .catch { emit(NotificationSettings()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationSettings())

    /** Si ya se ofreció en este móvil activarlas: el diálogo sale una vez, y después se va a los ajustes. */
    val asked: StateFlow<Boolean?> = settingsRepository.notificationsAsked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setEnabled(type: NotificationType, enabled: Boolean) {
        viewModelScope.launch { setEnabled.invoke(type, enabled) }
    }

    fun setMuted(vehicleId: String, muted: Boolean) {
        viewModelScope.launch { setMuted.invoke(vehicleId, muted) }
    }

    fun markAsked() {
        viewModelScope.launch { settingsRepository.setNotificationsAsked() }
    }

    /** Los canales de Android, con su nombre traducido. Se llama al entrar en las pestañas. */
    fun prepareChannels(parking: String, incidents: String, dueDates: String) {
        push.prepare(parking, incidents, dueDates)
    }
}
