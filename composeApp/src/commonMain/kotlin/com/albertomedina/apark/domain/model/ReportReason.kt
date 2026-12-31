package com.albertomedina.apark.domain.model

/**
 * Por qué se denuncia a otro miembro de un vehículo (spec 037), en el orden en que se ofrece.
 *
 * El [code] es lo que se guarda. El servidor tiene la misma lista en `functions/src/reportPlan.ts` y
 * rechaza los que no conoce: **uno nuevo se despliega allí antes de que salga en la app**.
 */
enum class ReportReason(val code: String) {
    /** Insultos, amenazas, odio o contenido sexual: qué es exactamente se define en las normas. */
    OFFENSIVE("offensive"),
    PRIVATE_DATA("private_data"),
    SURVEILLANCE("surveillance"),
    IMPERSONATION("impersonation"),

    /** La única que obliga a contarlo: por sí sola no dice nada. */
    OTHER("other")
}

/** Lo más largo que puede ser el comentario de una denuncia. El servidor lo comprueba también. */
const val REPORT_COMMENT_MAX = 280
