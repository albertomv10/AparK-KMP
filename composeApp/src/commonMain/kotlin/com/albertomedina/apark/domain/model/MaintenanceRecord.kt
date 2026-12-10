package com.albertomedina.apark.domain.model

import kotlinx.datetime.LocalDate

/**
 * Los tipos de intervención del historial (spec 027). Se guardan como código, nunca como el `enum`
 * (la regla de la spec 015): uno que traiga una versión más nueva se enseña como [CUSTOM].
 */
enum class MaintenanceType(val code: String) {
    SERVICE("service"),
    OIL("oil"),
    TYRES("tyres"),
    BRAKES("brakes"),
    BATTERY("battery"),
    ITV("itv"),
    REPAIR("repair"),
    CUSTOM("custom");

    companion object {
        fun fromCode(code: String): MaintenanceType = entries.firstOrNull { it.code == code } ?: CUSTOM

        /**
         * El tipo con el que se apunta en el historial un vencimiento hecho (spec 027, criterio 8):
         * solo la ITV y la revisión son mantenimiento; el seguro, el impuesto y los personalizados no.
         */
        fun forReminder(kind: ReminderKind): MaintenanceType? = when (kind) {
            ReminderKind.ITV -> ITV
            ReminderKind.SERVICE -> SERVICE
            ReminderKind.INSURANCE, ReminderKind.TAX, ReminderKind.CUSTOM -> null
        }
    }
}

/**
 * Una intervención del historial de un vehículo (spec 027). La fecha es un día sin hora, en texto
 * `AAAA-MM-DD`, como los vencimientos; el coste, en **céntimos**, para no redondear nunca.
 *
 * @property createdBy quién la apuntó, solo el uid; el nombre sale de los miembros (`whoIs`). `""`
 *   si se desconoce: una recreada con «Deshacer» cuyo autor ya no es miembro.
 * @property createdAt la hora del servidor, en milisegundos; solo para ordenar las del mismo día.
 */
data class MaintenanceRecord(
    val id: String = "",
    val type: String,
    /** El nombre de una «Otro»; en las demás, `""`. */
    val title: String = "",
    val date: String,
    val km: Int? = null,
    val costCents: Int? = null,
    val workshop: String = "",
    val note: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L
) {
    val maintenanceType: MaintenanceType get() = MaintenanceType.fromCode(type)
    val day: LocalDate? get() = parseDay(date)

    companion object {
        const val TITLE_MAX_LENGTH = 40
        const val WORKSHOP_MAX_LENGTH = 60
        const val NOTE_MAX_LENGTH = 280
        const val KM_MAX = 2_000_000
        const val COST_CENTS_MAX = 9_999_999
    }
}

/** La más reciente primero; las del mismo día, la última apuntada primero. */
fun List<MaintenanceRecord>.sortedNewestFirst(): List<MaintenanceRecord> =
    sortedWith(compareByDescending<MaintenanceRecord> { it.date }.thenByDescending { it.createdAt })

/** Los últimos kilómetros conocidos y el día en que se anotaron, o `null` si ninguna los tiene. */
data class KnownKm(val km: Int, val date: LocalDate)

fun List<MaintenanceRecord>.latestKm(): KnownKm? =
    sortedNewestFirst().firstNotNullOfOrNull { record ->
        val km = record.km ?: return@firstNotNullOfOrNull null
        record.day?.let { KnownKm(km, it) }
    }

/**
 * Lo que se escribe en el campo del coste, en céntimos: «120», «120,5», «120.50» o «1.234,56».
 * `null` si no es un importe válido —letras, más de dos decimales, negativo o por encima de
 * [MaintenanceRecord.COST_CENTS_MAX]—; un campo vacío también da `null`, y quien llama lo distingue.
 *
 * El último separador, coma o punto, es el decimal si le siguen uno o dos dígitos; los demás se
 * entienden como de miles y se ignoran.
 */
fun parseEuroCents(text: String): Int? {
    val clean = text.trim().removeSuffix("€").trim().replace(" ", "")
    if (clean.isEmpty() || clean.any { !it.isDigit() && it != ',' && it != '.' }) return null
    val lastSeparator = clean.indexOfLast { it == ',' || it == '.' }
    val decimals = if (lastSeparator >= 0) clean.substring(lastSeparator + 1) else ""
    val (whole, fraction) = when {
        lastSeparator < 0 -> clean to ""
        decimals.length in 1..2 -> clean.substring(0, lastSeparator) to decimals
        decimals.length == 3 -> clean to "" // «1.234»: separador de miles
        else -> return null
    }
    val digits = whole.filter { it.isDigit() }
    if (digits.isEmpty() || digits.length > 7) return null
    val cents = digits.toLong() * 100 + fraction.padEnd(2, '0').toLong()
    return cents.takeIf { it <= MaintenanceRecord.COST_CENTS_MAX }?.toInt()
}
