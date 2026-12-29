package com.albertomedina.apark.data.repository

import com.albertomedina.apark.data.util.FirestoreConstants
import com.albertomedina.apark.domain.model.User
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.VehicleDetails
import com.albertomedina.apark.domain.model.Vehicle.LocationModel
import com.albertomedina.apark.domain.repository.VehicleRepository
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

class FirestoreVehicleRepository(
    private val firestore: FirebaseFirestore
) : VehicleRepository {

    /**
     * Los vehículos salen de **una consulta**, no de recorrer una lista de ids.
     *
     * Firestore acepta esta consulta porque puede demostrar, solo con su filtro, que nunca devolverá
     * un documento que la regla prohíba. De ahí que aquí ya no haga falta el `retryWhen` que hubo
     * durante un tiempo: escuchar un vehículo inexistente devolvía `PERMISSION_DENIED` —la regla
     * desreferenciaba un `resource` nulo— y sin reintentos la app llegó a crashear. Ese caso ya no
     * puede darse: lo que no está en el resultado, sencillamente no se pide.
     *
     * Son **dos** listeners y no N+1: la consulta, y el documento propio del usuario, que solo
     * aporta el orden.
     */
    override fun getVehiclesForUser(userId: String): Flow<List<Vehicle>> {
        val vehicles = firestore.collection(FirestoreConstants.CARS_COLLECTION)
            .where { FirestoreConstants.MEMBER_IDS_FIELD contains userId }
            .snapshots
            .map { snapshot ->
                // El id autoritativo es el del documento, no el campo `id` que se copia dentro.
                snapshot.documents.map { it.data<Vehicle>().copy(id = it.id) }
            }

        val order = firestore.collection(FirestoreConstants.USERS_COLLECTION)
            .document(userId)
            .snapshots
            .map { if (it.exists) it.data<User>().userVehicles else emptyList() }

        return combine(vehicles, order, ::sortByHint)
    }

    /**
     * Ordena por la pista del usuario. Los vehículos que no aparezcan en ella van al final
     * conservando el orden de la consulta, porque `sortedBy` es estable — así, un vehículo recién
     * compartido aparece aunque su id todavía no esté en la lista de nadie.
     */
    private fun sortByHint(vehicles: List<Vehicle>, hint: List<String>): List<Vehicle> {
        val position = hint.withIndex().associate { (index, id) -> id to index }
        return vehicles.sortedBy { position[it.id] ?: Int.MAX_VALUE }
    }

    override suspend fun getLastVehicleLocation(vehicleId: String): LocationModel? {
        return try {
            val snapshot = firestore.collection(FirestoreConstants.CARS_COLLECTION)
                .document(vehicleId)
                .get()
            if (snapshot.exists) snapshot.data<Vehicle>().lastLocation else null
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun updateVehicleLocation(vehicleId: String, location: LocationModel): Result<Unit> {
        return try {
            firestore.collection(FirestoreConstants.CARS_COLLECTION)
                .document(vehicleId)
                .update(FirestoreConstants.LAST_LOCATION_FIELD to location)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createVehicle(userId: String, details: VehicleDetails): Result<String> {
        return try {
            val carRef = firestore.collection(FirestoreConstants.CARS_COLLECTION).document

            val now = Clock.System.now().toEpochMilliseconds()
            val newVehicle = Vehicle(
                id = carRef.id,
                name = details.name,
                licensePlate = details.licensePlate,
                type = details.type,
                powertrain = details.powertrain,
                fuel = details.fuel,
                make = details.make,
                model = details.model,
                color = details.color,
                avatar = details.avatar,
                emissionsLabel = details.emissionsLabel,
                registrationDate = details.registrationDate,
                ownerId = userId,
                // El dueño va dentro desde el principio: la regla `create` exige exactamente esto,
                // porque un vehículo cuyo dueño no es miembro sería ilegible para él mismo.
                memberIds = listOf(userId),
                lastLocation = null,
                createdAt = now,
                updatedAt = now
            )

            val batch = firestore.batch()
            batch.set(carRef, newVehicle)
            val userRef = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(userId)
            batch.update(userRef, FirestoreConstants.CARS_FIELD to FieldValue.arrayUnion(carRef.id))
            batch.commit()

            Result.success(carRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteVehicle(vehicleId: String, userId: String): Result<Unit> {
        return try {
            val carRef = firestore.collection(FirestoreConstants.CARS_COLLECTION).document(vehicleId)
            val userRef = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(userId)

            // Deletes the vehicle and drops it from the caller's own list atomically. Other
            // members keep a dangling id until the cleanup function (spec 002) exists; the
            // vehicle stream already discards those.
            val batch = firestore.batch()
            batch.delete(carRef)
            batch.update(userRef, FirestoreConstants.CARS_FIELD to FieldValue.arrayRemove(vehicleId))
            batch.commit()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateVehicle(vehicleId: String, details: VehicleDetails): Result<Unit> {
        return try {
            firestore.collection(FirestoreConstants.CARS_COLLECTION)
                .document(vehicleId)
                .update(
                    "name" to details.name,
                    "licensePlate" to details.licensePlate,
                    "type" to details.type,
                    "powertrain" to details.powertrain,
                    "fuel" to details.fuel,
                    "make" to details.make,
                    "model" to details.model,
                    "color" to details.color,
                    "avatar" to details.avatar,
                    "emissionsLabel" to details.emissionsLabel,
                    "registrationDate" to details.registrationDate,
                    FirestoreConstants.UPDATED_AT_FIELD to Clock.System.now().toEpochMilliseconds()
                )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun removeUserFromVehicle(vehicleId: String, userId: String): Result<Unit> {
        return try {
            val carRef = firestore.collection(FirestoreConstants.CARS_COLLECTION).document(vehicleId)
            val userRef = firestore.collection(FirestoreConstants.USERS_COLLECTION).document(userId)

            val batch = firestore.batch()
            batch.update(carRef, FirestoreConstants.MEMBER_IDS_FIELD to FieldValue.arrayRemove(userId))
            batch.update(userRef, FirestoreConstants.CARS_FIELD to FieldValue.arrayRemove(vehicleId))
            batch.commit()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * El dueño quita a otro miembro (spec 014). Solo `memberIds`: el `users` de esa persona no se
     * puede escribir desde aquí, así que su lista conserva el id. Es inocuo: la lista sale de la
     * consulta por `memberIds`, y los ids que sobran en la pista de orden se ignoran (spec 008).
     */
    override suspend fun removeMember(vehicleId: String, memberId: String): Result<Unit> {
        return try {
            firestore.collection(FirestoreConstants.CARS_COLLECTION)
                .document(vehicleId)
                .update(
                    FirestoreConstants.MEMBER_IDS_FIELD to FieldValue.arrayRemove(memberId),
                    FirestoreConstants.UPDATED_AT_FIELD to Clock.System.now().toEpochMilliseconds()
                )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Las reglas solo dejan pasar la propiedad a quien ya está en `memberIds` (spec 014). */
    override suspend fun setDefaultPlace(vehicleId: String, place: Vehicle.DefaultPlace): Result<Unit> = try {
        firestore.collection(FirestoreConstants.CARS_COLLECTION)
            .document(vehicleId)
            .update(
                FirestoreConstants.DEFAULT_PLACE_FIELD to place,
                FirestoreConstants.UPDATED_AT_FIELD to Clock.System.now().toEpochMilliseconds()
            )
        Result.success(Unit)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Result.failure(e)
    }

    override suspend fun removeDefaultPlace(vehicleId: String): Result<Unit> = try {
        firestore.collection(FirestoreConstants.CARS_COLLECTION)
            .document(vehicleId)
            .update(
                FirestoreConstants.DEFAULT_PLACE_FIELD to FieldValue.delete,
                FirestoreConstants.UPDATED_AT_FIELD to Clock.System.now().toEpochMilliseconds()
            )
        Result.success(Unit)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Result.failure(e)
    }

    override suspend fun setRegulatedUntil(vehicleId: String, until: Long?, uid: String): Result<Unit> = try {
        firestore.collection(FirestoreConstants.CARS_COLLECTION)
            .document(vehicleId)
            .update(
                FirestoreConstants.REGULATED_UNTIL_PATH to (until ?: FieldValue.delete),
                FirestoreConstants.REGULATED_BY_PATH to (if (until != null) uid else FieldValue.delete),
                FirestoreConstants.UPDATED_AT_FIELD to Clock.System.now().toEpochMilliseconds()
            )
        Result.success(Unit)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Result.failure(e)
    }

    override suspend fun transferVehicleOwnership(vehicleId: String, newOwnerId: String): Result<Unit> {
        return try {
            firestore.collection(FirestoreConstants.CARS_COLLECTION)
                .document(vehicleId)
                .update(
                    "ownerId" to newOwnerId,
                    FirestoreConstants.UPDATED_AT_FIELD to Clock.System.now().toEpochMilliseconds()
                )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

}
