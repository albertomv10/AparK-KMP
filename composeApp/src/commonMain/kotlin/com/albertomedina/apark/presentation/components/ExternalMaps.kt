package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Abrir el vehículo en una app de mapas del teléfono, con un marcador con su nombre. Desde ahí, «Cómo
 * llegar» da el camino andando: para cuando se aparca en una ciudad que no se conoce.
 *
 * - **Android** abre `geo:`, y el sistema ofrece las apps de mapas que haya (Google Maps entre ellas).
 * - **iOS** no tiene ese selector: si además de Apple Maps están Google Maps o Waze, pregunta con una
 *   hoja de acciones, como hacen otras apps; si no, abre Apple Maps directamente.
 *
 * Devuelve la función que lo hace, porque en iOS necesita los textos de la hoja.
 */
@Composable
expect fun rememberOpenInMaps(): (location: GeoPoint, label: String) -> Unit

/**
 * `geo:0,0?q=lat,lng(Nombre)`: el formato con el que Google Maps pone un marcador con nombre. Con
 * `geo:lat,lng` solo centraría el mapa, sin marcador.
 */
fun geoUri(location: GeoPoint, label: String): String {
    val point = "${coordinate(location.latitude)},${coordinate(location.longitude)}"
    val name = label.trim()
    return if (name.isEmpty()) "geo:0,0?q=$point" else "geo:0,0?q=$point(${percentEncode(name)})"
}

/** Google Maps en iOS, por su esquema propio: `q` con coordenadas pone el marcador (sin nombre). */
fun googleMapsAppUrl(location: GeoPoint): String {
    val point = "${coordinate(location.latitude)},${coordinate(location.longitude)}"
    return "comgooglemaps://?q=$point&center=$point&zoom=17"
}

/** Waze: el punto, sin empezar a navegar; quien quiera ir, pulsa «Ir». */
fun wazeUrl(location: GeoPoint): String =
    "waze://?ll=${coordinate(location.latitude)},${coordinate(location.longitude)}"

/** `ll` pone el marcador y `q`, con coordenadas presentes, es solo su nombre. */
fun appleMapsUrl(location: GeoPoint, label: String): String {
    val point = "${coordinate(location.latitude)},${coordinate(location.longitude)}"
    val name = label.trim().ifEmpty { point }
    return "https://maps.apple.com/?ll=$point&q=${percentEncode(name)}"
}

/**
 * Seis decimales, unos 10 cm, siempre en notación normal: `Double.toString` escribe `5.0E-4` por debajo
 * de una milésima, y el meridiano de Greenwich pasa por Castellón.
 */
internal fun coordinate(value: Double): String {
    val micro = (value * 1_000_000).roundToLong()
    val sign = if (micro < 0) "-" else ""
    val whole = abs(micro) / 1_000_000
    val fraction = (abs(micro) % 1_000_000).toString().padStart(6, '0')
    return "$sign$whole.$fraction"
}

/** Todo lo que no sea letra o cifra ASCII, en `%XX` sobre UTF-8: los paréntesis y la `ñ` también. */
internal fun percentEncode(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
            append(c)
        } else {
            append('%')
            append(HEX[b shr 4])
            append(HEX[b and 0x0F])
        }
    }
}

private const val HEX = "0123456789ABCDEF"
