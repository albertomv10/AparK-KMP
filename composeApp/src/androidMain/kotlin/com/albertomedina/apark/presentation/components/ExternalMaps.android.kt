package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler

@Composable
actual fun rememberOpenInMaps(): (location: GeoPoint, label: String) -> Unit {
    val uriHandler = LocalUriHandler.current
    return remember(uriHandler) {
        { location, label ->
            // Sin ninguna app que abra `geo:`, no hay nada que hacer: mejor nada que cerrarse.
            runCatching { uriHandler.openUri(geoUri(location, label)) }
        }
    }
}
