package com.albertomedina.apark.presentation.home

import com.albertomedina.apark.domain.model.Vehicle
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.time.Clock

/**
 * El vehículo con el que se abre el mapa (spec 036): el primero que siga en la lista de
 * 1. [requested], el del aviso que se ha tocado;
 * 2. [shown], el que se estaba viendo;
 * 3. [lastParked], el último que se aparcó con este móvil.
 *
 * Si no hay ninguno, el que tenga el aparcamiento más reciente de [userId]; y si no, el primero.
 */
fun vehicleToOpen(
    vehicles: List<Vehicle>,
    requested: String?,
    shown: String?,
    lastParked: String?,
    userId: String
): String? =
    listOf(requested, shown, lastParked).firstOrNull { id -> id != null && vehicles.any { it.id == id } }
        ?: vehicles.filter { it.lastLocation?.user?.uid == userId }.maxByOrNull { it.lastLocation?.timestamp ?: 0L }?.id
        ?: vehicles.firstOrNull()?.id

/**
 * El vehículo que se está viendo en el mapa (spec 036). Es uno solo para toda la app, y no vive en
 * `HomeViewModel` porque ese ViewModel se destruye al cambiar de pestaña (ver `TabShell`): sin esto, al
 * volver a *Mapa* salía otra vez el primero.
 *
 * Solo en memoria, y de la cuenta que lo estaba viendo. Pasados [AWAY_MILLIS] con la app en segundo plano
 * se olvida, y [expired] lo dice: quien vuelve a su coche horas después espera ver el que aparcó, no el
 * que se quedó mirando.
 */
class MapSelection(private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }) {

    private var userId: String? = null
    private var vehicleId: String? = null
    private var hiddenAt: Long? = null

    // Con sitio para uno: quien avisa no puede esperar a que alguien escuche.
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    fun shownTo(userId: String): String? = vehicleId.takeIf { this.userId == userId }

    fun show(userId: String, vehicleId: String?) {
        this.userId = userId
        this.vehicleId = vehicleId
    }

    /** Se ha tocado un aviso: manda su vehículo, aunque la app llevara horas en segundo plano. */
    fun openedFromNotice() {
        hiddenAt = null
    }

    fun onAppHidden() {
        hiddenAt = now()
    }

    fun onAppShown() {
        val since = hiddenAt ?: return
        hiddenAt = null
        if (now() - since < AWAY_MILLIS) return
        vehicleId = null
        _expired.tryEmit(Unit)
    }

    companion object {
        const val AWAY_MILLIS = 30 * 60 * 1000L
    }
}
