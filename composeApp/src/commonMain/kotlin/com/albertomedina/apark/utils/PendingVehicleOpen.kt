package com.albertomedina.apark.utils

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * El vehículo que hay que enseñar al abrir la app desde un aviso (spec 030). Lo ponen Android
 * (`MainActivity`, con el extra del aviso) y Swift (el delegado de las notificaciones); lo recoge
 * `TabShell`, que lo enseña en el mapa como «Ver en el mapa». Si llega antes de que haya sesión,
 * espera aquí.
 */
object PendingVehicleOpen {
    private val _vehicleId = MutableStateFlow<String?>(null)
    val vehicleId: StateFlow<String?> = _vehicleId.asStateFlow()

    fun open(vehicleId: String) {
        _vehicleId.value = vehicleId
    }

    fun handled() {
        _vehicleId.value = null
    }
}
