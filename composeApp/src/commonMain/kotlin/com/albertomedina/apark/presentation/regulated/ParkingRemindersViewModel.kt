package com.albertomedina.apark.presentation.regulated

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.model.remindersToCancel
import com.albertomedina.apark.domain.reminders.ParkingReminders
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.repository.ParkingReminderStore
import com.albertomedina.apark.domain.usecase.GetVehicleListUseCase
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.utils.catchListenerFailure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Cancela los avisos del aparcamiento regulado que ya no valen (spec 030): los de vehículos que ya
 * no están, y los de los que alguien ha vuelto a aparcar o cuya hora se ha cambiado o quitado, desde
 * este móvil o desde otro. Vive en `TabShell`, como la chapita, así que trabaja mientras la app está
 * abierta; con ella cerrada, un aviso viejo puede llegar, y por eso lleva la hora en el texto.
 *
 * Sin sesión no hace nada: al arrancar, la sesión puede tardar un instante, y una lista vacía en ese
 * momento lo cancelaría todo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ParkingRemindersViewModel(
    authRepository: AuthRepository,
    getVehicleListUseCase: GetVehicleListUseCase,
    private val store: ParkingReminderStore,
    private val reminders: ParkingReminders,
    private val crashReporter: CrashReporter
) : ViewModel() {

    init {
        val isSignedIn = { authRepository.getCurrentUser() != null }
        viewModelScope.launch {
            authRepository.authStateChanges
                .map { it?.uid }
                .distinctUntilChanged()
                .flatMapLatest { uid ->
                    if (uid.isNullOrBlank()) emptyFlow()
                    else getVehicleListUseCase(uid).catchListenerFailure(isSignedIn) { error ->
                        crashReporter.recordError(error, LISTENER_CONTEXT)
                    }
                }
                .collect { vehicles ->
                    val scheduled = store.scheduled.first().values
                    remindersToCancel(scheduled, vehicles, Clock.System.now().toEpochMilliseconds())
                        .forEach { vehicleId ->
                            reminders.cancel(vehicleId)
                            store.remove(vehicleId)
                        }
                }
        }
    }

    private companion object {
        const val LISTENER_CONTEXT = "parking reminders: vehicles listener"
    }
}
