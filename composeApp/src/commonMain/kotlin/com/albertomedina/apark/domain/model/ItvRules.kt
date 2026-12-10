package com.albertomedina.apark.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/*
 * Los plazos de la ITV (spec 025), del Real Decreto 920/2017, artículo 6, en el texto consolidado
 * del BOE (BOE-A-2017-12841) con la modificación del 18/09/2024:
 *
 * - Turismo de uso privado (M1): exento hasta los 4 años; bienal de 4 a 10; anual con más de 10.
 * - Motos y demás categoría L: exenta hasta los 4 años; bienal después. Los ciclomotores (L1e)
 *   pasan la primera a los 3, pero la app no los distingue de las motos: se queda la regla de la
 *   moto.
 * - La antigüedad se cuenta desde la primera matriculación (art. 6.1).
 * - La siguiente es la fecha de la inspección favorable más la frecuencia (art. 6.5); si se pasa en
 *   los 30 días naturales antes de que caduque la anterior, se cuenta desde esa caducidad.
 *
 * Las furgonetas y las autocaravanas pasan como turismo o como mercancías (N1, con plazos muy
 * distintos) según su ficha, que la app no conoce; y «otro» no dice nada. Esos no tienen reglas aquí:
 * proponer mal es peor que no proponer.
 *
 * Una inspección pasada a los 10 años ya es anual: 4, 6, 8, 10, 11, 12…
 */

private val FIRST_ITV_AGE = DatePeriod(years = 4)
private val CAR_ANNUAL_FROM_AGE = DatePeriod(years = 10)
private val BIENNIAL = DatePeriod(years = 2)
private val ANNUAL = DatePeriod(years = 1)
private const val EARLY_WINDOW_DAYS = 30

/** Si la app sabe los plazos de la ITV de este tipo de vehículo. */
fun hasItvRules(type: VehicleType?): Boolean = type == VehicleType.CAR || type == VehicleType.MOTORCYCLE

/**
 * Cada cuánto toca la ITV de un vehículo de [type] matriculado el [registration] que la pasa el
 * [inspected]. `null` si el tipo no tiene reglas, o si un turismo no tiene fecha de matriculación: su
 * frecuencia depende de la edad.
 */
fun itvFrequency(type: VehicleType?, registration: LocalDate?, inspected: LocalDate): DatePeriod? = when (type) {
    VehicleType.MOTORCYCLE -> BIENNIAL
    VehicleType.CAR -> registration?.let {
        if (inspected >= it.plus(CAR_ANNUAL_FROM_AGE)) ANNUAL else BIENNIAL
    }
    else -> null
}

/**
 * Cuándo vence la siguiente ITV si se pasó el [inspected] y la anterior vencía el [previousDue]. Si
 * se pasó en los 30 días antes de esa fecha, cuenta desde ella, y no se pierde el adelanto. `null`
 * sin reglas para este vehículo.
 */
fun nextItvAfterInspection(
    type: VehicleType?,
    registration: LocalDate?,
    inspected: LocalDate,
    previousDue: LocalDate?
): LocalDate? {
    val frequency = itvFrequency(type, registration, inspected) ?: return null
    val early = previousDue != null &&
        inspected <= previousDue &&
        inspected >= previousDue.minus(DatePeriod(days = EARLY_WINDOW_DAYS))
    val from = if (early) previousDue!! else inspected
    return from.plus(frequency)
}

/**
 * La fecha que se propone al añadir la ITV por primera vez (spec 025, criterio 9): la primera que
 * toca desde [today] en adelante, contando que todas las anteriores se pasaron el día que tocaban.
 * Es una estimación —una pasada tarde mueve el calendario—, y la app lo dice. `null` sin reglas o sin
 * fecha de matriculación.
 */
fun firstItvEstimate(type: VehicleType?, registration: LocalDate?, today: LocalDate): LocalDate? {
    if (!hasItvRules(type) || registration == null) return null
    var due = registration.plus(FIRST_ITV_AGE)
    while (due < today) {
        due = due.plus(itvFrequency(type, registration, due) ?: return null)
    }
    return due
}
