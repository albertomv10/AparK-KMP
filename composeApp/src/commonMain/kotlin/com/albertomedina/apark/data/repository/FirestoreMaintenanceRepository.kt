package com.albertomedina.apark.data.repository

import com.albertomedina.apark.data.util.FirestoreConstants
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.repository.MaintenanceRepository
import dev.gitlive.firebase.firestore.DoubleAsTimestampSerializer
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlin.coroutines.cancellation.CancellationException

class FirestoreMaintenanceRepository(
    private val firestore: FirebaseFirestore
) : MaintenanceRepository {

    private fun records(vehicleId: String) = firestore
        .collection(FirestoreConstants.CARS_COLLECTION)
        .document(vehicleId)
        .collection(FirestoreConstants.MAINTENANCE_COLLECTION)

    /**
     * La subcolección entera, sin ordenar: son unas pocas al año, y se ordenan en el móvil, así que no
     * hace falta índice. `ESTIMATE`, como en las incidencias: una apuntada sin conexión ya tiene hora.
     */
    override fun observe(vehicleId: String): Flow<List<MaintenanceRecord>> = records(vehicleId)
        .snapshots
        .map { snapshot ->
            snapshot.documents.map { doc ->
                doc.data(MaintenanceDocument.serializer(), ServerTimestampBehavior.ESTIMATE).toDomain(doc.id)
            }
        }

    /** Con `set` sobre un id que se decide aquí, y no con `add`, que sin conexión no volvería nunca. */
    override suspend fun create(vehicleId: String, record: MaintenanceRecord): Result<Unit> = write {
        val collection = records(vehicleId)
        val ref = if (record.id.isNotBlank()) collection.document(record.id) else collection.document
        // `encodeDefaults = false`, como en los vencimientos: un `km: null` escrito lo rechazan las
        // reglas, que lo quieren ausente. Solo `km` y `costCents` tienen valor por defecto.
        ref.set(
            NewMaintenanceRecord.serializer(),
            NewMaintenanceRecord(
                type = record.type,
                title = record.title,
                date = record.date,
                km = record.km,
                costCents = record.costCents,
                workshop = record.workshop,
                note = record.note,
                createdBy = record.createdBy,
                createdAt = DoubleAsTimestampSerializer.SERVER_TIMESTAMP,
                updatedAt = DoubleAsTimestampSerializer.SERVER_TIMESTAMP
            )
        ) { encodeDefaults = false }
    }

    override suspend fun update(vehicleId: String, record: MaintenanceRecord): Result<Unit> = write {
        records(vehicleId).document(record.id).update(
            TYPE to record.type,
            TITLE to record.title,
            DATE to record.date,
            KM to (record.km ?: FieldValue.delete),
            COST_CENTS to (record.costCents ?: FieldValue.delete),
            WORKSHOP to record.workshop,
            NOTE to record.note,
            UPDATED_AT to FieldValue.serverTimestamp
        )
    }

    override suspend fun delete(vehicleId: String, recordId: String): Result<Unit> = write {
        records(vehicleId).document(recordId).delete()
    }

    private suspend fun write(block: suspend () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object {
        const val TYPE = "type"
        const val TITLE = "title"
        const val DATE = "date"
        const val KM = "km"
        const val COST_CENTS = "costCents"
        const val WORKSHOP = "workshop"
        const val NOTE = "note"
        const val UPDATED_AT = "updatedAt"
    }
}

/** Lo que se lee. `createdAt` solo sirve para ordenar las del mismo día. */
@Serializable
private data class MaintenanceDocument(
    val type: String = "",
    val title: String = "",
    val date: String = "",
    val km: Long? = null,
    val costCents: Long? = null,
    val workshop: String = "",
    val note: String = "",
    val createdBy: String = "",
    @Serializable(with = DoubleAsTimestampSerializer::class) val createdAt: Double = 0.0
) {
    fun toDomain(id: String) = MaintenanceRecord(
        id = id,
        type = type,
        title = title,
        date = date,
        km = km?.toInt(),
        costCents = costCents?.toInt(),
        workshop = workshop,
        note = note,
        createdBy = createdBy,
        createdAt = createdAt.toLong()
    )
}

/**
 * Lo que se escribe al crear: exactamente los campos que aceptan las reglas, con la hora del
 * servidor, que es la que exigen.
 */
@Serializable
private data class NewMaintenanceRecord(
    val type: String,
    val title: String,
    val date: String,
    val km: Int? = null,
    val costCents: Int? = null,
    val workshop: String,
    val note: String,
    val createdBy: String,
    @Serializable(with = DoubleAsTimestampSerializer::class) val createdAt: Double,
    @Serializable(with = DoubleAsTimestampSerializer::class) val updatedAt: Double
)
