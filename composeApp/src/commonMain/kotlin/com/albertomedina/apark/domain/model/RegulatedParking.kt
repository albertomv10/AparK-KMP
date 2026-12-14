package com.albertomedina.apark.domain.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * El aparcamiento regulado (spec 030): la hora a la que termina, y cuánto antes avisa el móvil de
 * quien la puso. Todo lo que no toca la plataforma vive aquí, sin estado, para poder probarlo.
 */
object RegulatedParking {
    /** Los minutos de antelación que se ofrecen, en orden. */
    val reminderMinutes = listOf(5, 10, 15, 30)

    const val DEFAULT_REMINDER_MINUTES = 10

    /** Los atajos de la hoja: desde ahora. */
    val shortcuts = listOf(30.minutes, 1.hours, 2.hours)

    /** Lo que admiten las reglas: una hora a más de esto no se guarda. */
    val maxAhead: Duration = (8 * 24).hours

    /** Una hora que terminó hace más que esto ya no se enseña: no hay que arrastrar avisos viejos. */
    val endedVisibleFor: Duration = 12.hours
}

/**
 * La hora de fin para [time]: hoy, o **mañana** si esa hora ya ha pasado. Es el caso de aparcar de
 * noche y tener que mover el coche antes de que empiece el horario de pago por la mañana.
 */
fun regulatedEndAt(time: LocalTime, now: Instant, timeZone: TimeZone): Instant {
    val today = now.toLocalDateTime(timeZone).date
    val candidate = LocalDateTime(today, time).toInstant(timeZone)
    return if (candidate > now) candidate
    else LocalDateTime(today.plus(1, DateTimeUnit.DAY), time).toInstant(timeZone)
}

/**
 * La hora de fin de un atajo: [duration] desde ahora, sin segundos, para que se lea redonda («9:37»)
 * y el aviso caiga en el minuto que se ve.
 */
fun regulatedEndIn(duration: Duration, now: Instant): Instant {
    val end = now + duration
    return Instant.fromEpochMilliseconds(end.toEpochMilliseconds() / 60_000 * 60_000)
}

/** Las antelaciones que aún dan tiempo: con la hora a 20 minutos, avisar 30 antes ya no sirve. */
fun reminderOptions(until: Instant, now: Instant): List<Int> =
    RegulatedParking.reminderMinutes.filter { until - it.minutes > now }

/** Cuándo suena el aviso. */
fun reminderTrigger(until: Instant, minutesBefore: Int): Instant = until - minutesBefore.minutes

/** Cómo se enseña una hora de fin, respecto a ahora. [dayOffset] es 0 hoy, 1 mañana, -1 ayer. */
sealed interface RegulatedStatus {
    val time: LocalTime
    val dayOffset: Int

    data class Until(override val time: LocalTime, override val dayOffset: Int) : RegulatedStatus
    data class Ended(override val time: LocalTime, override val dayOffset: Int) : RegulatedStatus
}

/**
 * El estado de [until], o `null` si no hay hora o terminó hace demasiado
 * ([RegulatedParking.endedVisibleFor]).
 */
fun regulatedStatus(until: Long?, now: Instant, timeZone: TimeZone): RegulatedStatus? {
    until ?: return null
    val end = Instant.fromEpochMilliseconds(until)
    if (end <= now && now - end > RegulatedParking.endedVisibleFor) return null
    val endAt = end.toLocalDateTime(timeZone)
    val dayOffset = now.toLocalDateTime(timeZone).date.daysUntil(endAt.date)
    val time = LocalTime(endAt.hour, endAt.minute)
    return if (end > now) RegulatedStatus.Until(time, dayOffset) else RegulatedStatus.Ended(time, dayOffset)
}

/**
 * Un aviso que este móvil ha programado (spec 030). Lo guarda el propio móvil, porque solo él sabe
 * lo que programó: al volver a abrir la app se compara con los vehículos y se cancela lo que ya no
 * vale ([remindersToCancel]).
 */
@kotlinx.serialization.Serializable
data class ScheduledReminder(
    val vehicleId: String,
    /** La hora de fin, en milisegundos: la misma que se escribió en `regulatedUntil`. */
    val until: Long,
    val minutesBefore: Int,
    val asAlarm: Boolean,
    /** El aviso ya hecho, con sus textos, para poder volver a programarlo tras reiniciar el móvil. */
    val title: String = "",
    val text: String = "",
    /** Cuándo se programó: la reconciliación deja en paz lo recién programado ([RECONCILE_GRACE_MS]). */
    val createdAt: Long = 0L
) {
    val triggerAt: Long get() = until - minutesBefore * 60_000L
}

/**
 * Los avisos que hay que cancelar: los de vehículos que ya no están, y los de los que ya no tienen esa
 * hora de fin —porque alguien volvió a aparcar, o la cambió o la quitó desde otro móvil—.
 */
fun remindersToCancel(
    scheduled: Collection<ScheduledReminder>,
    vehicles: List<Vehicle>,
    nowMillis: Long = Long.MAX_VALUE
): List<String> {
    val untilById = vehicles.associate { it.id to it.lastLocation?.regulatedUntil }
    return scheduled
        // Lo recién programado puede llegar antes que la escritura a la lista de vehículos: no se toca.
        .filter { nowMillis - it.createdAt > RECONCILE_GRACE_MS }
        .filter { !untilById.containsKey(it.vehicleId) || untilById[it.vehicleId] != it.until }
        .map { it.vehicleId }
}

/** Lo que tarda como mucho la hora recién escrita en volver por la escucha de los vehículos. */
const val RECONCILE_GRACE_MS = 30_000L
