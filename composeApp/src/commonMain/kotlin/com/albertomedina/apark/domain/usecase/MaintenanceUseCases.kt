package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.domain.model.sortedNewestFirst
import com.albertomedina.apark.domain.repository.MaintenanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** El historial de un vehículo, la más reciente primero (spec 027). */
class ObserveMaintenanceUseCase(private val repository: MaintenanceRepository) {
    operator fun invoke(vehicleId: String): Flow<List<MaintenanceRecord>> =
        repository.observe(vehicleId).map { it.sortedNewestFirst() }
}

/**
 * Guarda una intervención nueva o editada, con lo que exigen las reglas: el nombre solo en una «Otro»,
 * recortado y hasta 40; el taller, hasta 60; la nota, hasta 280; y los kilómetros y el coste, dentro
 * de lo admitido o fuera.
 */
class SaveMaintenanceUseCase(private val repository: MaintenanceRepository) {
    suspend operator fun invoke(vehicleId: String, record: MaintenanceRecord, isNew: Boolean): Result<Unit> {
        val clean = record.normalized()
        return if (isNew) repository.create(vehicleId, clean) else repository.update(vehicleId, clean)
    }
}

fun MaintenanceRecord.normalized(): MaintenanceRecord = copy(
    title = if (maintenanceType == MaintenanceType.CUSTOM) title.trim().take(MaintenanceRecord.TITLE_MAX_LENGTH) else "",
    workshop = workshop.trim().take(MaintenanceRecord.WORKSHOP_MAX_LENGTH),
    note = note.trim().take(MaintenanceRecord.NOTE_MAX_LENGTH),
    km = km?.takeIf { it in 0..MaintenanceRecord.KM_MAX },
    costCents = costCents?.takeIf { it in 0..MaintenanceRecord.COST_CENTS_MAX }
)

class DeleteMaintenanceUseCase(private val repository: MaintenanceRepository) {
    suspend operator fun invoke(vehicleId: String, recordId: String): Result<Unit> =
        repository.delete(vehicleId, recordId)
}

/**
 * «Deshacer» un borrado: la recrea con su id. Con su autor si sigue siendo miembro y, si no, sin
 * autor —`""`—, que es lo único que las reglas dejan escribir en su nombre (spec 027). Las dos se ven
 * igual: sin nombre.
 */
class RestoreMaintenanceUseCase(private val repository: MaintenanceRepository) {
    suspend operator fun invoke(vehicleId: String, record: MaintenanceRecord, memberIds: Set<String>): Result<Unit> =
        repository.create(vehicleId, record.forRestore(memberIds).normalized())
}

fun MaintenanceRecord.forRestore(memberIds: Set<String>): MaintenanceRecord =
    if (createdBy in memberIds) this else copy(createdBy = "")
