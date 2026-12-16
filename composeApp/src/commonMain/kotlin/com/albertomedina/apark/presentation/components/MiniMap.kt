package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** El zoom del mini mapa del detalle: el de calle, para que se reconozca dónde está. */
const val MINI_MAP_ZOOM = 16f

/**
 * Un mapa pequeño y quieto, centrado en [location], con el estilo apagado de la app (spec 031). Es el
 * del resumen del detalle: no se toca —tocarlo lo decide quien lo pone encima, que lleva al mapa—, y
 * no lleva marcador: el pin se pinta encima, en común, en el centro.
 *
 * Android usa el *lite mode* de Google Maps, que es una imagen fija; iOS, un `GMSMapView` sin gestos,
 * aparte de los otros dos, sin delegado ni referencia compartida (`AGENTS.md`).
 */
@Composable
expect fun MiniMap(location: GeoPoint, modifier: Modifier = Modifier)
