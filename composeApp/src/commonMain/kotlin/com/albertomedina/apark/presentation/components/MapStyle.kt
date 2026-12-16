package com.albertomedina.apark.presentation.components

/*
 * El mapa apagado del rediseño (spec 031), en claro y en oscuro: manzanas grises, calles blancas,
 * parques en verde gris y nada que compita con los pines —ni comercios, ni transporte, ni iconos—.
 * Los colores son los tokens `map-*` del lienzo.
 *
 * El paisaje y las áreas de los puntos de interés llevan color propio, y a estos se les quitan solo las
 * etiquetas, para que no quede ninguna zona con el sombreado de Google.
 *
 * **Los edificios no se pueden apagar desde aquí**: en iOS los pinta el SDK por su cuenta, sin hacer
 * caso del estilo, y en el centro de una ciudad teñían manzanas enteras de crema en claro y de azul en
 * oscuro (se vio en el simulador, en San Francisco). Por eso los dos mapas los desactivan, en las dos
 * plataformas: `isBuildingsEnabled` en Swift e `isBuildingEnabled` en Android.
 *
 * Viven en común porque las dos plataformas pintan el mismo mapa y tienen que verse igual. Android
 * se los pasa a `MapStyleOptions`; iOS se los manda a Swift, que construye un `GMSMapStyle`.
 */

/** El estilo del mapa para el tema de la app. */
internal fun mapStyleJson(dark: Boolean): String = if (dark) darkMapStyleJson else lightMapStyleJson

private fun mutedStyle(
    ground: String,
    builtUp: String,
    street: String,
    avenue: String,
    park: String,
    water: String,
    text: String,
    textStroke: String,
    border: String,
) = """
    [
      { "elementType": "geometry", "stylers": [{ "color": "$ground" }] },
      { "elementType": "labels.icon", "stylers": [{ "visibility": "off" }] },
      { "elementType": "labels.text.fill", "stylers": [{ "color": "$text" }] },
      { "elementType": "labels.text.stroke", "stylers": [{ "color": "$textStroke" }] },
      { "featureType": "administrative", "elementType": "geometry.stroke", "stylers": [{ "color": "$border" }] },
      { "featureType": "landscape", "elementType": "geometry", "stylers": [{ "color": "$ground" }] },
      { "featureType": "landscape.man_made", "elementType": "geometry", "stylers": [{ "color": "$builtUp" }] },
      { "featureType": "poi", "elementType": "geometry", "stylers": [{ "color": "$builtUp" }] },
      { "featureType": "poi", "elementType": "labels", "stylers": [{ "visibility": "off" }] },
      { "featureType": "poi.park", "elementType": "geometry", "stylers": [{ "color": "$park" }] },
      { "featureType": "road", "elementType": "geometry.fill", "stylers": [{ "color": "$street" }] },
      { "featureType": "road", "elementType": "geometry.stroke", "stylers": [{ "color": "$border" }] },
      { "featureType": "road.arterial", "elementType": "geometry.fill", "stylers": [{ "color": "$avenue" }] },
      { "featureType": "road.highway", "elementType": "geometry.fill", "stylers": [{ "color": "$avenue" }] },
      { "featureType": "transit", "stylers": [{ "visibility": "off" }] },
      { "featureType": "water", "elementType": "geometry", "stylers": [{ "color": "$water" }] }
    ]
""".trimIndent()

internal val lightMapStyleJson = mutedStyle(
    ground = "#ECEDEF",
    builtUp = "#E6E7EA",
    street = "#FFFFFF",
    avenue = "#FAFAFB",
    park = "#E1E6E0",
    water = "#D6DDE4",
    text = "#5B5F66",
    textStroke = "#FFFFFF",
    border = "#D3D5DA",
)

internal val darkMapStyleJson = mutedStyle(
    ground = "#1A1B1E",
    builtUp = "#1F2023",
    street = "#2A2B30",
    avenue = "#33353B",
    park = "#1E2421",
    water = "#121519",
    text = "#A1A4AB",
    textStroke = "#000000",
    border = "#2E2F33",
)
