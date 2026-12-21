package com.albertomedina.apark.utils

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A dónde lleva tocar un aviso: el mapa con el vehículo delante, o su detalle (spec 033). */
enum class VehicleOpenTarget {
    MAP,
    DETAIL;

    companion object {
        /** Lo que manda el servidor en `data.target`. Sin él —el aviso local de la spec 030—, el mapa. */
        fun fromCode(code: String?): VehicleOpenTarget = if (code == "detail") DETAIL else MAP
    }
}

data class VehicleOpen(val vehicleId: String, val target: VehicleOpenTarget)

/**
 * El vehículo que hay que enseñar al abrir la app desde un aviso: el del aparcamiento regulado (spec
 * 030) y las notificaciones push (spec 033). Lo ponen Android (`MainActivity`, con los extras del aviso)
 * y Swift (el delegado de las notificaciones); lo recoge `TabShell`. Si llega antes de que haya sesión,
 * espera aquí.
 */
object PendingVehicleOpen {
    private val _request = MutableStateFlow<VehicleOpen?>(null)
    val request: StateFlow<VehicleOpen?> = _request.asStateFlow()

    fun open(vehicleId: String, target: String? = null) {
        if (vehicleId.isBlank()) return
        _request.value = VehicleOpen(vehicleId, VehicleOpenTarget.fromCode(target))
    }

    fun handled() {
        _request.value = null
    }
}
