package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.albertomedina.apark.ui.theme.LocalIsDarkTheme
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIView

/**
 * La fábrica del mini mapa (spec 031): latitud, longitud, el JSON del estilo y si es el oscuro. La pone
 * Swift (`iOSApp.swift`): un `GMSMapView` propio, sin gestos y sin delegado, que no se entera de los
 * otros dos.
 */
var iosMiniMapFactory: ((Double, Double, String, Boolean) -> UIView)? = null

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun MiniMap(location: GeoPoint, modifier: Modifier) {
    val dark = LocalIsDarkTheme.current
    // Nace donde toca y con su estilo: si cambia el sitio o el tema, se rehace.
    key(location, dark) {
        UIKitView(
            factory = {
                iosMiniMapFactory?.invoke(location.latitude, location.longitude, mapStyleJson(dark), dark) ?: UIView()
            },
            modifier = modifier,
            // Sin interacción: el toque lo recoge la capa que el detalle pone encima, que abre Apple Maps.
            properties = UIKitInteropProperties(interactionMode = null)
        )
    }
}
