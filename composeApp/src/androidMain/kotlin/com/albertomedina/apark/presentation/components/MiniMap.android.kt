package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.albertomedina.apark.ui.theme.LocalIsDarkTheme
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * El *lite mode* de Google Maps: una imagen del mapa, sin gestos ni coste de un mapa vivo. Nace donde
 * toca y con su estilo, así que se rehace si cambia el sitio o el tema.
 */
@Composable
actual fun MiniMap(location: GeoPoint, modifier: Modifier) {
    val dark = LocalIsDarkTheme.current
    key(location, dark) {
        val target = LatLng(location.latitude, location.longitude)
        val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(target, MINI_MAP_ZOOM) }
        GoogleMap(
            modifier = modifier,
            cameraPositionState = camera,
            googleMapOptionsFactory = {
                GoogleMapOptions().liteMode(true).camera(CameraPosition.fromLatLngZoom(target, MINI_MAP_ZOOM))
            },
            properties = remember(dark) {
                MapProperties(mapStyleOptions = MapStyleOptions(mapStyleJson(dark)), isBuildingEnabled = false)
            },
            // En lite mode, tocar el mapa abre Google Maps a su manera, sin marcador: el detalle pone una
            // capa encima que recoge el toque y abre la app de mapas con el marcador del vehículo.
            uiSettings = MapUiSettings(
                mapToolbarEnabled = false,
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                scrollGesturesEnabled = false,
                zoomGesturesEnabled = false,
                rotationGesturesEnabled = false,
                tiltGesturesEnabled = false
            )
        )
    }
}
