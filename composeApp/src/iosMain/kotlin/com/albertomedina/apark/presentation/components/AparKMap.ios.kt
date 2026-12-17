package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.domain.model.parkedAtPlace
import com.albertomedina.apark.domain.model.parkerInitial
import com.albertomedina.apark.domain.model.parkerSlot
import com.albertomedina.apark.ui.theme.LocalIsDarkTheme
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import platform.UIKit.UIImage
import platform.UIKit.UIScreen
import platform.UIKit.UIView

/**
 * Un marcador para Swift. Trae ya su imagen (spec 031): el pin se dibuja en común, el mismo que el de
 * Android, y Swift solo lo coloca, con [anchorY] —la punta— como ancla vertical. [selected] es el
 * vehículo elegido: el único que se arrastra, y el que va por encima de los demás.
 */
data class IosMapMarker(
    val id: String,
    val lat: Double,
    val lng: Double,
    val title: String,
    val selected: Boolean,
    val icon: UIImage,
    val anchorY: Double
)
var iosMapViewFactory: (() -> UIView)? = null
var updateMapPadding: ((Double) -> Unit)? = null

/**
 * El JSON del estilo y si es el oscuro (spec 031: siempre hay estilo, también en claro). Lo aplica
 * Swift, que es quien tiene el `GMSMapView`: aquí no hay un equivalente a `MapProperties` de
 * maps-compose. El tema hace falta aparte porque Swift fija con él el rasgo del mapa.
 */
var updateMapStyle: ((String, Boolean) -> Unit)? = null

/**
 * Mueve la cámara: latitud, longitud, zoom —`null` para conservar el que haya— y si se anima. Lo
 * decide la regla común (spec 017); Swift solo lo ejecuta, y si el mapa aún no existe lo guarda para
 * que nazca ya ahí.
 */
var iosMapUpdateCamera: ((Double, Double, Double?, Boolean) -> Unit)? = null
var iosMapUpdateMarkers: ((List<IosMapMarker>) -> Unit)? = null

var iosOnMarkerDragged: ((String, Double, Double) -> Unit)? = null
var iosOnMarkerTapped: ((String) -> Unit)? = null
var iosOnMapLongPressed: ((Double, Double) -> Unit)? = null
var iosOnMapReleased: ((UIView) -> Unit)? = null
@OptIn(ExperimentalForeignApi::class)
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
    // El tema de la app, no el del sistema — igual que en Android, porque el selector de Cuenta
    // puede tenerlos en desacuerdo.
    val isDarkTheme = LocalIsDarkTheme.current
    val pinPainter = rememberVehiclePinPainter()
    // Las imágenes ya dibujadas, por pin y tema: al deslizar el carrusel solo cambian dos.
    val pinImages = remember(pinPainter) { mutableMapOf<VehiclePinSpec, PinImage>() }
    val scale = UIScreen.mainScreen.scale.toFloat()

    // Avisar a Swift de los marcadores, con su imagen ya hecha.
    LaunchedEffect(vehicles, selectedVehicleIndex, pinPainter) {
        val markers = vehicles.mapIndexedNotNull { index, vehicle ->
            vehicle.lastLocation?.let { loc ->
                val selected = index == selectedVehicleIndex
                val spec = VehiclePinSpec(
                    selected = selected,
                    atPlace = vehicle.parkedAtPlace != null,
                    type = VehicleType.fromCode(vehicle.type),
                    label = if (selected) vehicle.name else null,
                    initial = if (selected) vehicle.parkerInitial else null,
                    personSlot = vehicle.parkerSlot
                )
                val pin = pinImages.getOrPut(spec) { pinPainter.renderImage(spec, scale) }
                IosMapMarker(vehicle.id, loc.latitude, loc.longitude, vehicle.name, selected, pin.image, pin.anchorY)
            }
        }
        iosMapUpdateMarkers?.invoke(markers)
    }

    // La cámara solo hace lo que le mandan (spec 017): la regla vive en código común.
    LaunchedEffect(cameraRequests) {
        cameraRequests.collect { request ->
            iosMapUpdateCamera?.invoke(
                request.point.latitude,
                request.point.longitude,
                request.zoom?.toDouble(),
                request.animated
            )
        }
    }

    // El estilo se manda por LaunchedEffect, como todo lo demás que este fichero le dice a Swift.
    // Ponerlo solo en el `update` de UIKitView aplicaba bien el oscuro al crearse el mapa, pero no
    // lo retiraba al pasar a claro: esa lambda captura `isDarkTheme` por valor, y que se reejecute
    // al recomponer no es algo en lo que convenga confiar. La llamada del `update` se queda, porque
    // cubre el caso contrario —el mapa puede crearse durante la medición, después de que este
    // efecto ya haya corrido—; mandar dos veces el mismo estilo no hace nada.
    LaunchedEffect(isDarkTheme) {
        updateMapStyle?.invoke(mapStyleJson(isDarkTheme), isDarkTheme)
    }

    LaunchedEffect(onMarkerDragged, onMarkerTapped, onMapLongPressed) {
        iosOnMarkerDragged = { id, lat, lng -> onMarkerDragged(id, lat, lng) }
        iosOnMarkerTapped = { id -> onMarkerTapped(id) }
        iosOnMapLongPressed = { lat, lng -> onMapLongPressed(lat, lng) }
    }

    UIKitView(
        factory = {
            // Llamamos a la función que Swift nos proporcionó
            iosMapViewFactory?.invoke() ?: UIView()
        },
        update = {
            updateMapStyle?.invoke(mapStyleJson(isDarkTheme), isDarkTheme)

            // Sin restarle nada, igual que Android: `bottomPadding` ya es la altura del bloque
            // de tarjetas medida con su propio padding, así que es justo lo que hay que dejar
            // libre. El -30.0 que había compensaba que el mapa se dibujaba por detrás de la barra
            // de pestañas, cuando la barra vivía dentro de esta pantalla; desde la spec 009 la
            // barra está fuera y el mapa ya no llega hasta ahí, así que restar tapaba el logo.
            updateMapPadding?.invoke(bottomPadding.value.toDouble())
        },
        // Al irse el mapa —al cambiar de pestaña—, Swift lo suelta. Si no, una orden de cámara que
        // llegue antes de que exista el siguiente iría al viejo y se perdería; sin mapa, se guarda
        // para que el nuevo nazca ya en su sitio (spec 017).
        onRelease = { view -> iosOnMapReleased?.invoke(view) },
        modifier = modifier
    )
}