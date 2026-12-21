package com.albertomedina.apark.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.albertomedina.apark.domain.logging.CrashReporter
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.pendingCount
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.usecase.GetVehicleListUseCase
import com.albertomedina.apark.domain.usecase.ObserveOpenIncidentsUseCase
import com.albertomedina.apark.domain.usecase.ObserveVehicleRemindersUseCase
import com.albertomedina.apark.utils.todayFlow
import kotlinx.coroutines.flow.combine
import com.albertomedina.apark.utils.catchListenerFailure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/**
 * La chapita de la pestaña *Vehículos*: cuántas incidencias abiertas tienen tus vehículos (spec 020)
 * y cuántos vencimientos avisan, vencidos o a 30 días o menos (spec 025). Vive en `TabShell`, como
 * `SessionViewModel`, así que se ve desde cualquier pestaña y desde un detalle.
 *
 * Cuenta **lo que está pendiente, no lo que no has visto**: entrar en la pestaña no la borra; solo
 * baja al resolver una incidencia o al marcar como hecho un vencimiento. Y sube sola el día que un
 * vencimiento entra en los 30 días.
 *
 * Abre sus propias escuchas —la de los vehículos y dos por vehículo—, pero son las mismas consultas
 * que *Inicio*, *Vehículos* y el detalle, y el SDK de Firestore las comparte.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PendingCountViewModel(
    private val authRepository: AuthRepository,
    getVehicleListUseCase: GetVehicleListUseCase,
    observeOpenIncidents: ObserveOpenIncidentsUseCase,
    observeVehicleReminders: ObserveVehicleRemindersUseCase,
    private val crashReporter: CrashReporter
) : ViewModel() {

    private val isSignedIn = { authRepository.getCurrentUser() != null }

    private val vehicleIds = authRepository.authStateChanges
        .map { it?.uid }
        // También emite al refrescarse el token, cada hora más o menos; eso no es un cambio.
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                // Dentro del `flatMapLatest`, para que un fallo no corte la escucha de la sesión
                // (spec 021). Si falla, la chapita se queda con lo último que supo.
                getVehicleListUseCase(uid).catchListenerFailure(isSignedIn) { error ->
                    crashReporter.recordError(error, VEHICLES_LISTENER_CONTEXT)
                }
            }
        }
        .map { vehicles -> vehicles.mapTo(mutableSetOf(), Vehicle::id) }
        // Las escuchas de cada vehículo solo se reabren si cambia el conjunto de vehículos.
        .distinctUntilChanged()
        .shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

    /**
     * Si hay algún vehículo: hasta entonces no se ofrece activar las notificaciones (spec 033), porque
     * no habría de qué avisar.
     */
    val hasVehicles: StateFlow<Boolean> = vehicleIds
        .map { it.isNotEmpty() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = false)

    /** `0` sin nada pendiente, sin sesión, o mientras carga: entonces no hay chapita. */
    val pendingCount: StateFlow<Int> = vehicleIds
        .flatMapLatest { ids ->
            combine(
                observeOpenIncidents(ids, isSignedIn) { error ->
                    crashReporter.recordError(error, INCIDENTS_LISTENER_CONTEXT)
                },
                observeVehicleReminders(ids, isSignedIn) { error ->
                    crashReporter.recordError(error, REMINDERS_LISTENER_CONTEXT)
                },
                todayFlow()
            ) { open, reminders, today -> pendingCount(ids, open, reminders, today) }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = 0)

    private companion object {
        const val VEHICLES_LISTENER_CONTEXT = "pending_count_vehicles_listener"
        const val INCIDENTS_LISTENER_CONTEXT = "pending_count_incidents_listener"
        const val REMINDERS_LISTENER_CONTEXT = "pending_count_reminders_listener"
    }
}
