package com.albertomedina.apark.domain.repository

import com.albertomedina.apark.domain.model.MaintenanceRecord
import kotlinx.coroutines.flow.Flow

/**
 * El historial de mantenimiento de un vehículo (spec 027), en `vehicles/{id}/maintenance`.
 *
 * **Las escrituras no terminan hasta que el servidor confirma**, y sin conexión no terminan nunca,
 * aunque el caché ya las enseñe: quien las llama no debe esperarlas para seguir.
 */
interface MaintenanceRepository {
    /** Todas las del vehículo, en tiempo real. Un error de la escucha se propaga. */
    fun observe(vehicleId: String): Flow<List<MaintenanceRecord>>

    /**
     * La crea con [MaintenanceRecord.id] si lo trae —«Deshacer» un borrado— o con uno nuevo, y con
     * [MaintenanceRecord.createdBy] como autor.
     */
    suspend fun create(vehicleId: String, record: MaintenanceRecord): Result<Unit>

    /** Cambia todo menos quién la apuntó y cuándo. */
    suspend fun update(vehicleId: String, record: MaintenanceRecord): Result<Unit>

    suspend fun delete(vehicleId: String, recordId: String): Result<Unit>
}
