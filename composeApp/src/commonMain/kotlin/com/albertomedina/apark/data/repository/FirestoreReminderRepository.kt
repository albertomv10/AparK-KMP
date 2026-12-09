package com.albertomedina.apark.data.repository

import com.albertomedina.apark.data.util.FirestoreConstants
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.repository.ReminderRepository
import dev.gitlive.firebase.firestore.DoubleAsTimestampSerializer
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlin.coroutines.cancellation.CancellationException

class FirestoreReminderRepository(
    private val firestore: FirebaseFirestore
) : ReminderRepository {

    private fun reminders(vehicleId: String) = firestore
        .collection(FirestoreConstants.CARS_COLLECTION)
        .document(vehicleId)
        .collection(FirestoreConstants.REMINDERS_COLLECTION)

    /**
     * La subcolección entera: son unos pocos por vehículo. Un error de la escucha se propaga, como en
     * las incidencias: lo recoge quien escucha (spec 021).
     */
    override fun observe(vehicleId: String): Flow<List<Reminder>> = reminders(vehicleId)
        .snapshots
        .map { snapshot ->
            snapshot.documents.map { doc -> doc.data(ReminderDocument.serializer()).toDomain(doc.id) }
        }

    /**
     * Con `set` sobre un id que se decide aquí, y no con `add`, que espera al servidor y sin conexión
     * no volvería nunca.
     */
    override suspend fun create(vehicleId: String, reminder: Reminder): Result<Unit> = write {
        val collection = reminders(vehicleId)
        val ref = when {
            reminder.reminderKind.isFixed -> collection.document(reminder.kind)
            reminder.id.isNotBlank() -> collection.document(reminder.id)
            else -> collection.document
        }
        // `encodeDefaults = false`, explícito: gitlive escribe por defecto también los valores por
        // defecto, y un `dueKm: null` escrito lo rechazan las reglas, que lo quieren ausente. Solo
        // `dueKm` tiene valor por defecto; lo demás se escribe siempre.
        ref.set(
            NewReminder.serializer(),
            NewReminder(
                kind = reminder.kind,
                title = reminder.title,
                dueDate = reminder.dueDate,
                dueKm = reminder.dueKm,
                note = reminder.note,
                lastDoneDate = reminder.lastDoneDate,
                createdAt = DoubleAsTimestampSerializer.SERVER_TIMESTAMP,
                updatedAt = DoubleAsTimestampSerializer.SERVER_TIMESTAMP
            )
        ) { encodeDefaults = false }
    }

    override suspend fun update(vehicleId: String, reminder: Reminder): Result<Unit> = write {
        reminders(vehicleId).document(reminder.id).update(
            TITLE to reminder.title,
            DUE_DATE to reminder.dueDate,
            DUE_KM to (reminder.dueKm ?: FieldValue.delete),
            NOTE to reminder.note,
            LAST_DONE_DATE to reminder.lastDoneDate,
            UPDATED_AT to FieldValue.serverTimestamp
        )
    }

    override suspend fun delete(vehicleId: String, reminderId: String): Result<Unit> = write {
        reminders(vehicleId).document(reminderId).delete()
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
        const val TITLE = "title"
        const val DUE_DATE = "dueDate"
        const val DUE_KM = "dueKm"
        const val NOTE = "note"
        const val LAST_DONE_DATE = "lastDoneDate"
        const val UPDATED_AT = "updatedAt"
    }
}

/** Lo que se lee. Las horas no se usan en la app, así que no se leen. */
@Serializable
private data class ReminderDocument(
    val kind: String = "",
    val title: String = "",
    val dueDate: String = "",
    val dueKm: Long? = null,
    val note: String = "",
    val lastDoneDate: String = ""
) {
    fun toDomain(id: String) = Reminder(
        id = id,
        kind = kind,
        title = title,
        dueDate = dueDate,
        dueKm = dueKm?.toInt(),
        note = note,
        lastDoneDate = lastDoneDate
    )
}

/**
 * Lo que se escribe al crear: exactamente los campos que aceptan las reglas, con la hora del
 * servidor, que es la que exigen.
 */
@Serializable
private data class NewReminder(
    val kind: String,
    val title: String,
    val dueDate: String,
    val dueKm: Int? = null,
    val note: String,
    val lastDoneDate: String,
    @Serializable(with = DoubleAsTimestampSerializer::class) val createdAt: Double,
    @Serializable(with = DoubleAsTimestampSerializer::class) val updatedAt: Double
)
