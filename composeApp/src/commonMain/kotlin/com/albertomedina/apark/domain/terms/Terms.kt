package com.albertomedina.apark.domain.terms

/**
 * La versión de las normas de uso que hay que haber aceptado (spec 037). **Subirla hace que la pantalla
 * vuelva a salirle a todo el mundo** con la siguiente versión de la app, así que solo se sube cuando las
 * normas cambian de forma importante, no al corregir una errata en la web.
 *
 * La semilla de los emuladores tiene la suya, en `tools/seed-emulators.ts`.
 */
const val TERMS_VERSION = 1

/** Lo que se sabe de una cuenta y las normas. */
enum class TermsStatus {
    ACCEPTED,
    PENDING,

    /** Ni el móvil ni el servidor han podido decirlo: se deja pasar y se vuelve a preguntar. */
    UNKNOWN
}

/** [accepted] es la versión que aceptó la cuenta, 0 si ninguna, o `null` si no se ha podido saber. */
fun termsStatus(accepted: Int?): TermsStatus = when {
    accepted == null -> TermsStatus.UNKNOWN
    accepted >= TERMS_VERSION -> TermsStatus.ACCEPTED
    else -> TermsStatus.PENDING
}
