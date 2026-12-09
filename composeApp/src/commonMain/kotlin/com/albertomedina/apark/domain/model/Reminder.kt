package com.albertomedina.apark.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * Los tipos de vencimiento (spec 025). Los cuatro fijos se traducen en la app y hay como mucho uno
 * de cada por vehículo —su id en Firestore **es** su código—; [CUSTOM] lleva su propio nombre y
 * puede haber varios.
 */
enum class ReminderKind(val code: String) {
    ITV("itv"), SERVICE("service"), INSURANCE("insurance"), TAX("tax"), CUSTOM("custom");

    val isFixed: Boolean get() = this != CUSTOM

    companion object {
        /** Uno desconocido, que traiga una versión más nueva, se enseña como uno personalizado. */
        fun fromCode(code: String): ReminderKind = entries.firstOrNull { it.code == code } ?: CUSTOM

        val FIXED: List<ReminderKind> = entries.filter { it.isFixed }
    }
}

/**
 * Un vencimiento de un vehículo (spec 025): la ITV, la revisión, el seguro, el impuesto o uno con
 * nombre. Las fechas son **días sin hora**, en texto `AAAA-MM-DD`, como en el documento: así el 3 de
 * marzo es el 3 de marzo en cualquier huso horario. [due] y [lastDone] las leen.
 *
 * No guarda quién lo escribió: la spec no lo enseña, y así cualquier miembro puede deshacer un
 * borrado volviendo a crearlo.
 */
data class Reminder(
    val id: String,
    val kind: String,
    /** El nombre de uno personalizado; en los fijos, `""`. */
    val title: String = "",
    val dueDate: String,
    /** Los kilómetros a los que toca una revisión, solo para leerlos. */
    val dueKm: Int? = null,
    val note: String = "",
    /** Cuándo se hizo el anterior, o `""`. */
    val lastDoneDate: String = ""
) {
    val reminderKind: ReminderKind get() = ReminderKind.fromCode(kind)
    val due: LocalDate? get() = parseDay(dueDate)
    val lastDone: LocalDate? get() = parseDay(lastDoneDate)

    companion object {
        const val TITLE_MAX_LENGTH = 40
        const val NOTE_MAX_LENGTH = 280
        const val KM_MAX = 2_000_000

        /** Lo que falta para que un vencimiento avise en «Pendiente» y en la chapita. */
        const val WARNING_DAYS = 30
    }
}

/** Un día escrito como `AAAA-MM-DD`, o `null` si no lo es. */
fun parseDay(text: String): LocalDate? =
    if (text.isBlank()) null else runCatching { LocalDate.parse(text) }.getOrNull()

/** Los días que faltan hasta que vence: `0` hoy, negativo si ya venció; `null` sin fecha válida. */
fun Reminder.daysLeft(today: LocalDate): Int? = due?.let { today.daysUntil(it) }

/** Ya venció o vence en [Reminder.WARNING_DAYS] días o menos. */
fun Reminder.isWarning(today: LocalDate): Boolean =
    daysLeft(today)?.let { it <= Reminder.WARNING_DAYS } ?: false

/** El más próximo primero; los que no tienen una fecha válida, al final. */
fun List<Reminder>.soonestFirst(): List<Reminder> =
    sortedWith(compareBy(nullsLast()) { it.due })

/**
 * La fecha que se propone para el siguiente al marcar uno como hecho el día [done] (spec 025,
 * criterio 6):
 * - la ITV, según las reglas de la DGT ([nextItvAfterInspection]) si el vehículo tiene fecha de
 *   matriculación y su tipo tiene reglas; si no, un año después de la que tenía;
 * - la revisión, el seguro y el impuesto, un año después de la que tenía;
 * - uno personalizado, ninguna: la escribe quien lo marca, o lo deja sin siguiente.
 */
fun Reminder.proposedNextDue(vehicleType: String, registrationDate: String, done: LocalDate): LocalDate? {
    val oneYearLater = (due ?: done).plus(DatePeriod(years = 1))
    return when (reminderKind) {
        ReminderKind.ITV -> nextItvAfterInspection(
            type = VehicleType.fromCode(vehicleType),
            registration = parseDay(registrationDate),
            inspected = done,
            previousDue = due
        ) ?: oneYearLater
        ReminderKind.SERVICE, ReminderKind.INSURANCE, ReminderKind.TAX -> oneYearLater
        ReminderKind.CUSTOM -> null
    }
}
