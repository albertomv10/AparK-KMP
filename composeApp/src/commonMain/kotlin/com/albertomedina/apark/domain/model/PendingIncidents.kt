package com.albertomedina.apark.domain.model

import kotlinx.datetime.LocalDate

/**
 * Lo que se sabe de las incidencias abiertas de un vehículo (spec 020): lo que tiene, o que no se
 * han podido cargar. Mientras no hay respuesta, el vehículo simplemente no está en el mapa.
 */
sealed interface OpenIncidents {
    /** Las abiertas, la más reciente primero. */
    data class Loaded(val incidents: List<Incident>) : OpenIncidents

    data object Failed : OpenIncidents
}

/** Una fila de «Pendiente»: la incidencia y de qué vehículo es. */
data class PendingIncident(val vehicleId: String, val vehicleName: String, val incident: Incident)

/**
 * Lo que se sabe de los vencimientos de un vehículo (spec 025): los que tiene, o que no se han podido
 * cargar. Como [OpenIncidents]: mientras no hay respuesta, el vehículo no está en el mapa.
 */
sealed interface VehicleReminders {
    /** Todos los del vehículo, el más próximo primero. */
    data class Loaded(val reminders: List<Reminder>) : VehicleReminders

    data object Failed : VehicleReminders
}

/** Una fila de vencimiento en «Pendiente»: el vencimiento, de qué vehículo es y cuántos días faltan. */
data class PendingReminder(
    val vehicleId: String,
    val vehicleName: String,
    val reminder: Reminder,
    /** Negativo si ya venció. */
    val daysLeft: Int
)

/**
 * Lo pendiente de todos los vehículos, para la sección de *Vehículos*.
 *
 * @property reminders los vencimientos que avisan —vencidos o a 30 días o menos—, el más próximo
 *   primero. Van arriba: tienen fecha límite.
 * @property incidents las incidencias abiertas, la más reciente primero.
 * @property complete todos los vehículos tienen ya respuesta de las dos cosas. Hasta entonces no se
 *   puede decir «Todo en orden»: no se sabe.
 * @property failed algo de algún vehículo no se ha podido cargar, así que lo que hay puede no ser
 *   todo.
 */
data class Pending(
    val reminders: List<PendingReminder>,
    val incidents: List<PendingIncident>,
    val complete: Boolean,
    val failed: Boolean
) {
    val isEmpty: Boolean get() = reminders.isEmpty() && incidents.isEmpty()
}

/**
 * Lo pendiente de [vehicles], con lo que se sabe de cada uno en [open] y [reminders], el día [today].
 * Solo cuentan los vehículos de la lista: lo de uno que ya no está —porque te sacaron, o porque se
 * borró— se ignora aunque sus escuchas aún no se hayan cerrado (spec 020, criterio 13).
 */
fun pendingOf(
    vehicles: List<Vehicle>,
    open: Map<String, OpenIncidents>,
    reminders: Map<String, VehicleReminders>,
    today: LocalDate
): Pending {
    val incidents = vehicles
        .flatMap { vehicle ->
            val loaded = open[vehicle.id] as? OpenIncidents.Loaded ?: return@flatMap emptyList()
            loaded.incidents.map { PendingIncident(vehicle.id, vehicle.name, it) }
        }
        .sortedByDescending { it.incident.createdAt }
    val dueReminders = vehicles
        .flatMap { vehicle ->
            val loaded = reminders[vehicle.id] as? VehicleReminders.Loaded ?: return@flatMap emptyList()
            loaded.reminders.mapNotNull { reminder ->
                val daysLeft = reminder.daysLeft(today) ?: return@mapNotNull null
                if (daysLeft > Reminder.WARNING_DAYS) null
                else PendingReminder(vehicle.id, vehicle.name, reminder, daysLeft)
            }
        }
        .sortedBy { it.daysLeft }
    return Pending(
        reminders = dueReminders,
        incidents = incidents,
        complete = vehicles.all { it.id in open && it.id in reminders },
        failed = vehicles.any { open[it.id] == OpenIncidents.Failed || reminders[it.id] == VehicleReminders.Failed }
    )
}

/**
 * Lo que cuenta la chapita de *Vehículos*: las incidencias abiertas y los vencimientos que avisan de
 * los vehículos de [vehicleIds].
 */
fun pendingCount(
    vehicleIds: Set<String>,
    open: Map<String, OpenIncidents>,
    reminders: Map<String, VehicleReminders>,
    today: LocalDate
): Int = vehicleIds.sumOf { id ->
    val incidents = (open[id] as? OpenIncidents.Loaded)?.incidents?.size ?: 0
    val due = (reminders[id] as? VehicleReminders.Loaded)?.reminders?.count { it.isWarning(today) } ?: 0
    incidents + due
}

/** Una cosa pendiente de un vehículo: un vencimiento que avisa o una incidencia abierta. */
sealed interface PendingItem {
    val vehicleId: String

    data class Due(val row: PendingReminder) : PendingItem {
        override val vehicleId: String get() = row.vehicleId
    }

    data class Open(val row: PendingIncident) : PendingItem {
        override val vehicleId: String get() = row.vehicleId
    }
}

/**
 * Lo pendiente de un vehículo, como lo enseña «Pendiente» en *Vehículos* (spec 031): cuántas cosas
 * tiene y las más urgentes, [shown]; las demás se cuentan en [more].
 */
data class PendingGroup(
    val vehicleId: String,
    val vehicleName: String,
    val total: Int,
    val shown: List<PendingItem>
) {
    val more: Int get() = total - shown.size
}

/**
 * [pending] agrupado por vehículo (spec 031). Dentro de cada grupo, el orden de siempre: los
 * vencimientos, el más próximo primero, y después las incidencias, la más reciente primero (spec 025).
 * Los grupos van por lo más urgente que tengan: primero el vehículo cuya primera cosa sale antes en ese
 * mismo orden. Se enseñan como mucho [max] cosas de cada uno.
 */
fun groupPending(pending: Pending, max: Int = 3): List<PendingGroup> {
    val items = pending.reminders.map { PendingItem.Due(it) } + pending.incidents.map { PendingItem.Open(it) }
    val names = pending.reminders.associate { it.vehicleId to it.vehicleName } +
        pending.incidents.associate { it.vehicleId to it.vehicleName }
    // `groupBy` conserva el orden en que aparece cada clave: el de la primera cosa de cada vehículo.
    return items.groupBy { it.vehicleId }.map { (vehicleId, ofVehicle) ->
        PendingGroup(
            vehicleId = vehicleId,
            vehicleName = names[vehicleId].orEmpty(),
            total = ofVehicle.size,
            shown = ofVehicle.take(max)
        )
    }
}
