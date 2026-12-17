package com.albertomedina.apark.presentation.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.albertomedina.apark.ui.theme.LocalIsDarkTheme
import androidx.compose.ui.unit.Dp
import androidx.core.content.ContextCompat
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.parkedAtPlace
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.domain.model.parkerSlot
import com.albertomedina.apark.domain.model.parkerInitial
import com.albertomedina.apark.domain.model.VehicleType
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest


@Composable
actual fun AparKMap(
    modifier: Modifier,
    bottomPadding: Dp,
    vehicles: List<Vehicle>,
    selectedVehicleIndex: Int,
    cameraRequests: Flow<CameraRequest>,
    onMarkerDragged: (vehicleId: String, latitude: Double, longitude: Double) -> Unit,
    onMarkerTapped: (vehicleId: String) -> Unit,
    onMapLongPressed: (latitude: Double, longitude: Double) -> Unit
) {

    val context = LocalContext.current
    val density = LocalDensity.current
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(DefaultMapCenter.latitude, DefaultMapCenter.longitude),
            DEFAULT_MAP_ZOOM
        )
    }

    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    // La cámara solo hace lo que le mandan (spec 017): la regla vive en código común. `collectLatest`
    // corta el vuelo anterior si llega otra orden, que es lo que se quiere al deslizar rápido.
    LaunchedEffect(cameraRequests) {
        cameraRequests.collectLatest { request ->
            val target = LatLng(request.point.latitude, request.point.longitude)
            val update = request.zoom?.let { CameraUpdateFactory.newLatLngZoom(target, it) }
                ?: CameraUpdateFactory.newLatLng(target)
            if (request.animated) {
                try {
                    cameraPositionState.animate(update, durationMs = 800)
                } catch (e: CancellationException) {
                    // Tocar el mapa a mitad de vuelo lo interrumpe con una cancelación que no es
                    // nuestra: sin capturarla, terminaría este recolector y la cámara dejaría de
                    // obedecer. Si la cancelación sí es nuestra —otra orden, o el mapa se va—, sigue.
                    currentCoroutineContext().ensureActive()
                }
            } else {
                cameraPositionState.move(update)
            }
        }
    }

    val uiSettings = MapUiSettings(myLocationButtonEnabled = false, zoomControlsEnabled = false)
    // El tema de la app, no el del sistema: con el selector de Cuenta los dos pueden discrepar.
    val isDarkMode = LocalIsDarkTheme.current

    val mapProperties = remember(isDarkMode, hasFine) {
        MapProperties(
            isMyLocationEnabled = hasFine,
            // Siempre con estilo (spec 031): el apagado claro o el oscuro, nunca el de Google tal cual.
            mapStyleOptions = MapStyleOptions(mapStyleJson(isDarkMode)),
            // Sin edificios, como en iOS, donde el SDK los pinta sin hacer caso del estilo (spec 031).
            isBuildingEnabled = false
        )
    }

    // Al volver a la pestaña del mapa, Android **reconstruye el MapView**: es una View nativa que
    // se destruye al salir de la composición, y rehacerla reinicia la superficie GL y vuelve a
    // pedir teselas. iOS no lo enseña porque su estado vive en Swift, fuera de Compose, en
    // `MapLocationController.shared`. La diferencia es de plataforma y está en apps ajenas también.
    //
    // La cámara no es el problema —al volver, el ViewModel manda un salto al vehículo
    // (`HomeEvent.MapShown`)—, así que izar su estado no arreglaría nada. Lo único que se ve es el
    // hueco mientras el mapa dibuja su primer fotograma, y lo que se hace con eso es taparlo.
    var isMapLoaded by remember { mutableStateOf(false) }
    val pinPainter = rememberVehiclePinPainter()

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = uiSettings,
            contentPadding = PaddingValues(bottom = bottomPadding),
            onMapLoaded = { isMapLoaded = true },
            // Mantener pulsado un pin no es «aparcar aquí» (spec 024): el del elegido se arrastra, y el
            // de otro no se mueve. Sin esto, mantener pulsado el pin de otro vehículo llevaba el
            // elegido encima de él, porque en Android esa pulsación también llega al mapa.
            onMapLongClick = { latLng ->
                val projection = cameraPositionState.projection
                val pressed = projection?.toScreenLocation(latLng)
                val onPin = pressed != null && vehicles.any { vehicle ->
                    val loc = vehicle.lastLocation ?: return@any false
                    val pin = projection.toScreenLocation(LatLng(loc.latitude, loc.longitude))
                    isOnPin(pin.x.toFloat(), pin.y.toFloat(), pressed.x.toFloat(), pressed.y.toFloat(), density.density)
                }
                if (!onPin) onMapLongPressed(latLng.latitude, latLng.longitude)
            }
        ) {
            vehicles.forEachIndexed { index, vehicle ->
                vehicle.lastLocation?.let { loc ->

                    val markerState = remember(vehicle.id) {
                        MarkerState(position = LatLng(loc.latitude, loc.longitude))
                    }

                    LaunchedEffect(loc) {
                        if (!markerState.isDragging) {
                            markerState.position = LatLng(loc.latitude, loc.longitude)
                        }
                    }

                    LaunchedEffect(markerState.isDragging) {
                        if (!markerState.isDragging) {
                            val hasMoved = markerState.position.latitude != loc.latitude ||
                                    markerState.position.longitude != loc.longitude

                            if (hasMoved) {
                                onMarkerDragged(
                                    vehicle.id,
                                    markerState.position.latitude,
                                    markerState.position.longitude
                                )
                            }
                        }
                    }

                    val selected = index == selectedVehicleIndex
                    // El pin del rediseño (spec 031), dibujado en común: el mismo que recibe iOS como
                    // imagen. El elegido lleva su nombre y el avatar de quien lo aparcó.
                    val spec = VehiclePinSpec(
                        selected = selected,
                        atPlace = vehicle.parkedAtPlace != null,
                        type = VehicleType.fromCode(vehicle.type),
                        label = if (selected) vehicle.name else null,
                        initial = if (selected) vehicle.parkerInitial else null,
                        personSlot = vehicle.parkerSlot
                    )
                    val geometry = remember(spec, pinPainter, density) { pinPainter.geometry(spec, density) }

                    // Las claves rehacen la imagen del marcador cuando cambia algo de lo que dibuja.
                    MarkerComposable(
                        spec, pinPainter.colors,
                        state = markerState,
                        title = vehicle.name,
                        anchor = geometry.anchor,
                        // El elegido, por encima de los demás.
                        zIndex = if (selected) 1f else 0f,
                        // Solo se arrastra el del vehículo elegido (spec 024): para mover otro, se
                        // elige antes, en el carrusel o tocando su pin.
                        draggable = selected,
                        // Tocarlo elige el vehículo. `true` evita lo de por defecto —centrarlo y abrir
                        // un globo—: la cámara ya va a él por la regla común.
                        onClick = {
                            onMarkerTapped(vehicle.id)
                            true
                        }
                    ) {
                        VehiclePin(spec, pinPainter, geometry)
                    }
                }
            }
        }


        AnimatedVisibility(
            visible = !isMapLoaded,
            // Aparece de golpe y se va con un fundido: el velo tiene que estar ya puesto en el
            // primer fotograma, que es justo el que queremos tapar.
            enter = EnterTransition.None,
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AparKTheme.colors.mapGround),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}
