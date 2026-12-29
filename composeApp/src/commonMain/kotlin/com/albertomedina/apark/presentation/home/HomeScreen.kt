package com.albertomedina.apark.presentation.home

import com.albertomedina.apark.presentation.regulated.RegulatedChip
import com.albertomedina.apark.presentation.regulated.RegulatedParkingSheet
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import com.albertomedina.apark.presentation.components.FitOneLine
import com.albertomedina.apark.presentation.components.ButtonLabel
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.drop
import androidx.compose.ui.zIndex
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.parkedAtPlace
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.presentation.components.AparKMap
import com.albertomedina.apark.presentation.components.LocationPermissionHandler
import com.albertomedina.apark.presentation.components.ShortParkedText
import com.albertomedina.apark.presentation.components.mapLocation
import com.albertomedina.apark.presentation.vehicleform.icon
import com.albertomedina.apark.utils.OpenAppSettingsHandler
import com.albertomedina.apark.utils.SnackbarMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.albertomedina.apark.domain.model.parkerInitial
import com.albertomedina.apark.domain.model.parkerSlot
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkChip
import com.albertomedina.apark.presentation.components.AparkMark
import com.albertomedina.apark.presentation.components.AvatarSize
import com.albertomedina.apark.presentation.components.ChipTone
import com.albertomedina.apark.presentation.components.PersonAvatar
import com.albertomedina.apark.domain.model.avatarFor
import com.albertomedina.apark.presentation.components.VehicleAvatarImage
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.isLargeFont
import com.albertomedina.apark.presentation.components.textName
import com.albertomedina.apark.ui.theme.AparkRadius
import org.jetbrains.compose.resources.pluralStringResource

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel(),
    onNavigateToDetails: (String) -> Unit,
    onNavigateToAddVehicle: () -> Unit,
    /** Poner la ubicación predeterminada de un vehículo que aún no la tiene (spec 031). */
    onAddDefaultPlace: (String) -> Unit,
    /** El vehículo de un aviso que se ha tocado (specs 030 y 033): el que hay que poner delante. */
    focusVehicleId: String? = null,
    onFocusHandled: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }
    var pagerHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    // El vehículo cuya hora de fin se está poniendo (spec 030), por id: la hoja lee siempre el de la lista.
    var regulatedVehicleId by remember { mutableStateOf<String?>(null) }

    var hasLocationPermission by remember { mutableStateOf(false) }

    OpenAppSettingsHandler(
        trigger = state.openSettingsTrigger,
        onSettingsOpened = {  }
    )

    LocationPermissionHandler(
        onPermissionGranted = {
            hasLocationPermission = true
        },
        onPermissionDenied = {
            hasLocationPermission = false
            // Opcional: Aquí podrías disparar un evento a tu ViewModel
            // para mostrar un Snackbar que diga: "Necesitamos tu ubicación para aparcar"
        }
    )

    // Traducción dinámica de mensajes del ViewModel
    val translatedText = when (state.snackbarMessage?.message) {
        "error_location_save" -> stringResource(Res.string.error_location_save)
        "error_gps_permissions" -> stringResource(Res.string.error_gps_permissions)
        "error_undo_failed" -> stringResource(Res.string.error_undo_failed)
        "error_vehicles_load" -> stringResource(Res.string.vehicles_load_error)
        else -> state.snackbarMessage?.message
    }

    val settingsLabel = stringResource(Res.string.open_settings)

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            activeSnackbarMessage = msg
            
            // Aparcar ya no saca aviso: lo dice la tarjeta (spec 031). Aquí quedan los errores, y el del
            // permiso del GPS, que lleva a los ajustes.
            val result = if (msg.message == "error_gps_permissions") {
                snackbarHostState.showSnackbar(
                    message = translatedText ?: msg.message,
                    actionLabel = settingsLabel,
                    withDismissAction = false,
                    duration = SnackbarDuration.Long
                )
            } else {
                snackbarHostState.showSnackbar(
                    message = translatedText ?: msg.message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Long
                )
            }

            if (result == SnackbarResult.ActionPerformed && msg.message == "error_gps_permissions") {
                viewModel.onEvent(HomeEvent.OpenSettingsClicked)
            }
            viewModel.onEvent(HomeEvent.SnackBarDismissed)
        }
    }
    
    // Se ha abierto la app desde un aviso: su vehículo, delante, y el mapa lo sigue porque se centra en el
    // elegido. Lo decide el ViewModel, que sabe si la lista ha llegado ya (spec 036).
    LaunchedEffect(focusVehicleId) {
        focusVehicleId?.let {
            viewModel.onEvent(HomeEvent.NoticeOpened(it))
            onFocusHandled()
        }
    }

    // El mapa acaba de aparecer, al arrancar o al volver a esta pestaña: lo siguiente es un salto, no
    // un vuelo (spec 017). Va antes que el mapa, para que la orden esté puesta cuando empiece a
    // escucharlas.
    LaunchedEffect(Unit) {
        viewModel.onEvent(HomeEvent.MapShown)
    }

    val haptics = LocalHapticFeedback.current
    val selectedVehicle = state.vehicles.getOrNull(state.selectedVehicleIndex)

    Scaffold(contentWindowInsets = TabShellDefaults.contentWindowInsets) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {

            AparKMap(
                modifier = Modifier.fillMaxSize(),
                bottomPadding = pagerHeight,
                vehicles = state.vehicles,
                selectedVehicleIndex = state.selectedVehicleIndex.coerceIn(0, maxOf(0, state.vehicles.lastIndex)),
                cameraRequests = viewModel.cameraRequests,
                onMarkerDragged = { id, latitude, longitude ->
                    viewModel.onEvent(HomeEvent.ManualLocationChosen(id, latitude, longitude))
                },
                onMarkerTapped = { viewModel.onEvent(HomeEvent.MarkerTapped(it)) },
                onMapLongPressed = { latitude, longitude ->
                    // Con la tarjeta «+» no hay vehículo que mover: ni vibra.
                    if (selectedVehicle != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.onEvent(HomeEvent.MapLongPressed(latitude, longitude))
                    }
                }
            )

            // La marca, arriba a la izquierda (spec 031). Solo decorativa: no se enfoca ni se anuncia.
            AparkMark(
                size = 40.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = paddingValues.calculateTopPadding() + 12.dp, start = 20.dp)
                    .shadow(AparKTheme.elevation.float, RoundedCornerShape(12.dp))
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = pagerHeight + 8.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Volver al vehículo elegido, de cerca (spec 017). Con su icono, para que no se
                // confunda con el de centrar en ti, y del mismo tamaño: los dos se usan con una mano,
                // a menudo en la calle. Sin aparcar, no hay adónde volver.
                if (selectedVehicle?.mapLocation != null) {
                    MapFab(
                        icon = VehicleType.fromCode(selectedVehicle.type).icon,
                        contentDescription = stringResource(Res.string.map_go_to_vehicle),
                        onClick = { viewModel.onEvent(HomeEvent.GoToVehicleClicked) }
                    )
                }
                MapFab(
                    icon = Icons.Outlined.MyLocation,
                    contentDescription = stringResource(Res.string.home_center_map),
                    onClick = {
                        if (hasLocationPermission) {
                            viewModel.onEvent(HomeEvent.CenterMapOnUserClicked)
                        } else {
                            viewModel.onEvent(HomeEvent.PermisionsDenied)
                        }
                    }
                )
            }

            SnackbarHost(
                snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = paddingValues.calculateTopPadding())
                    .zIndex(1f)
            ) { snackbarData ->
                val customMsg = activeSnackbarMessage
                Snackbar(
                    snackbarData = snackbarData,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = customMsg?.backgroundColor() ?: AparKTheme.colors.action,
                    contentColor = customMsg?.contentColor() ?: AparKTheme.colors.onAction,
                    actionColor = AparKTheme.colors.snackAction,
                    dismissActionContentColor = customMsg?.contentColor() ?: AparKTheme.colors.onAction
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .onGloballyPositioned { coordinates ->
                        pagerHeight = with(density) { coordinates.size.height.toDp() }
                    }
                    .padding(bottom = paddingValues.calculateBottomPadding() + 12.dp)
            ) {
                // Hasta que llega la lista no se sabe con qué vehículo se abre (spec 036): el carrusel espera, y
                // nace ya en su página, en vez de enseñar el primero y saltar. Su hueco se reserva, para que el
                // mapa no se mueva cuando aparezca.
                if (state.vehiclesLoaded) {
                    VehicleCarousel(
                        vehicleCount = state.vehicles.size,
                        selectedIndex = state.selectedVehicleIndex,
                        onPageChanged = { page -> viewModel.onEvent(HomeEvent.OnVehicleSwiped(page)) }
                    ) { page ->
                        // getOrNull: while the list shrinks after a delete, the pager can
                        // briefly render a page index that no longer exists.
                        val vehicle = state.vehicles.getOrNull(page)

                        if (vehicle == null) {
                            AddVehicleCard(onClick = onNavigateToAddVehicle)
                        } else {
                            VehicleCard(
                                vehicle = vehicle,
                                position = page + 1,
                                total = state.vehicles.size,
                                pendingCount = state.pendingCountOf(vehicle.id),
                                justParked = state.justParked?.takeIf { it.vehicleId == vehicle.id },
                                currentUserId = state.currentUserId,
                                isLoading = state.isLoading,
                                isSpecificLoading = state.updatingVehicleId == vehicle.id,
                                onClick = { onNavigateToDetails(vehicle.id) },
                                onParkAtPlace = { viewModel.onEvent(HomeEvent.ParkAtPlaceClicked(vehicle.id)) },
                                onAddPlace = { onAddDefaultPlace(vehicle.id) },
                                onRegulated = {
                                    viewModel.onEvent(HomeEvent.JustParkedDismissed)
                                    regulatedVehicleId = vehicle.id
                                },
                                onUndo = { previous -> viewModel.onEvent(HomeEvent.UndoLocationClicked(vehicle.id, previous)) },
                                onUpdateLocation = {
                                    if (hasLocationPermission) {
                                        viewModel.onEvent(HomeEvent.UpdateLocationClicked(vehicle.id))
                                    } else {
                                        viewModel.onEvent(HomeEvent.PermisionsDenied)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(cardHeight() + CarouselGap + PageDotSize))
                }
            }
        }
    }

    regulatedVehicleId?.let { id ->
        state.vehicles.firstOrNull { it.id == id }?.let { vehicle ->
            RegulatedParkingSheet(vehicle, onDismiss = { regulatedVehicleId = null })
        }
    }
}

/**
 * Las tarjetas y sus puntos. La selección es del ViewModel, y el carrusel la sigue; lo único que le cuenta
 * son los cambios de página.
 */
@Composable
private fun VehicleCarousel(
    vehicleCount: Int,
    selectedIndex: Int,
    onPageChanged: (Int) -> Unit,
    page: @Composable (index: Int) -> Unit
) {
    val pages by rememberUpdatedState(vehicleCount + 1)
    // Con `remember` y no con `rememberPagerState`, que recupera la página guardada: al volver del detalle o
    // al recrearse la pantalla podía ser vieja, y se veía un instante antes de saltar a la buena.
    val pagerState = remember { PagerState(currentPage = selectedIndex) { pages } }

    // La página con la que nace no se comunica, solo los cambios: pisaría la selección que el ViewModel ya
    // hubiera movido con su vehículo (spec 016).
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect { onPageChanged(it) }
    }

    // El carrusel sigue al vehículo que enseñaba cuando la lista cambia de orden (spec 016): el
    // ViewModel mueve la selección con él, y aquí el pager va detrás. Sin animar, para que parezca que
    // la tarjeta no se ha movido. Al deslizar, la selección ya es la página actual y esto no hace nada.
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in 0..vehicleCount && pagerState.currentPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    // Deleting shrinks the list: pull the current page back into range, otherwise the pager
    // keeps pointing past the end (and the map would render a stale selection).
    LaunchedEffect(vehicleCount) {
        if (pagerState.currentPage > vehicleCount) {
            pagerState.scrollToPage(vehicleCount)
            onPageChanged(vehicleCount)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CarouselGap)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 8.dp
        ) { index -> page(index) }
        PageDots(count = vehicleCount + 1, current = pagerState.currentPage)
    }
}

/** Entre las tarjetas y los puntos, y lo que miden los puntos. */
private val CarouselGap = 10.dp
private val PageDotSize = 6.dp

/**
 * El alto de las tarjetas del carrusel (spec 016, rehecho en la 031), el mismo para todas, para que el
 * carrusel no cambie de alto al deslizar: 20 de margen, el nombre (28) y la frase de quién aparcó (20)
 * con 4 entre medias, 14, la fila de chips (32, aunque esté vacía), 14, los botones (52) y 20. Con la
 * letra normal, 204.
 *
 * Con la letra grande crecen lo que crecen las líneas de texto, y nada más: cada fila sigue siendo una
 * línea, y lo que no cabe se acorta (los chips, ver [AdaptiveChips]). Así todas las tarjetas miden lo
 * mismo por construcción; cuando el nombre o la frase pasaban a dos líneas, unas medían más que otras
 * y el carrusel daba un salto al deslizar.
 */
@Composable
private fun cardHeight(): Dp {
    val type = AparKTheme.type
    return with(LocalDensity.current) {
        20.dp + maxOf(28.dp, type.titleM.lineHeight.toDp()) + 4.dp + maxOf(20.dp, type.bodyS.lineHeight.toDp()) +
            14.dp + chipRowHeight() + 14.dp + maxOf(52.dp, type.button.lineHeight.toDp()) + 20.dp
    }
}

/** La fila de chips mide un chip, haya chips o no: 32, o lo que mida su línea de texto si es más. */
@Composable
private fun chipRowHeight(): Dp =
    with(LocalDensity.current) { maxOf(32.dp, AparKTheme.type.chip.lineHeight.toDp()) }

private val CardShape = RoundedCornerShape(AparkRadius.media)

/**
 * El contenedor de las tarjetas del carrusel: la superficie, el radio del lienzo y su sombra. El toque
 * va dentro de la superficie, que ya recorta a su forma: recortar por fuera se llevaba la sombra.
 */
@Composable
private fun CarouselCard(
    onClick: () -> Unit,
    onClickLabel: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = cardHeight()),
        shape = CardShape,
        color = AparKTheme.colors.bgSurface,
        contentColor = AparKTheme.colors.textPrimary,
        shadowElevation = AparKTheme.elevation.card
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = cardHeight())
                // La etiqueta es lo que anuncia el lector de pantalla al llegar a la tarjeta.
                .clickable(onClickLabel = onClickLabel, onClick = onClick)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            content = content
        )
    }
}

/**
 * La tarjeta de un vehículo (spec 016, 022 y 031): quién es y quién lo aparcó, lo que tiene pendiente,
 * y aparcarlo. Toda la tarjeta abre el detalle, y el lector de pantalla lo anuncia.
 *
 * Justo después de aparcar ([justParked]), la misma tarjeta pasa a «Aparcado aquí», con «Deshacer» y
 * «Hora de fin», en lugar de un aviso aparte.
 */
@Composable
fun VehicleCard(
    vehicle: Vehicle,
    /** Su posición en el carrusel, desde 1, y cuántos vehículos hay: «1 de 3». */
    position: Int,
    total: Int,
    /** Sus incidencias abiertas y los vencimientos que avisan (spec 031). */
    pendingCount: Int,
    justParked: JustParked?,
    currentUserId: String?,
    /** Hay una operación en marcha, de este vehículo o de otro: aparcar queda deshabilitado. */
    isLoading: Boolean,
    /** La operación en marcha es la de este vehículo: el botón enseña que está trabajando. */
    isSpecificLoading: Boolean,
    onClick: () -> Unit,
    /** Aparcar en su ubicación predeterminada, si la tiene (spec 024). */
    onParkAtPlace: () -> Unit,
    /** Ponerla, si no la tiene (spec 031). */
    onAddPlace: () -> Unit,
    /** Poner, cambiar o quitar la hora de fin del aparcamiento regulado (spec 030). */
    onRegulated: () -> Unit,
    onUndo: (previous: Vehicle.LocationModel) -> Unit,
    onUpdateLocation: () -> Unit
) {
    CarouselCard(onClick = onClick, onClickLabel = stringResource(Res.string.vehicle_card_open_details)) {
        if (justParked != null) {
            JustParkedContent(vehicle, justParked, onRegulated, onUndo)
        } else {
            VehicleContent(
                vehicle, position, total, pendingCount, currentUserId, isLoading, isSpecificLoading,
                onClick, onParkAtPlace, onAddPlace, onRegulated, onUpdateLocation
            )
        }
    }
}

@Composable
private fun VehicleContent(
    vehicle: Vehicle,
    position: Int,
    total: Int,
    pendingCount: Int,
    currentUserId: String?,
    isLoading: Boolean,
    isSpecificLoading: Boolean,
    onOpenDetail: () -> Unit,
    onParkAtPlace: () -> Unit,
    onAddPlace: () -> Unit,
    onRegulated: () -> Unit,
    onUpdateLocation: () -> Unit
) {
    val colors = AparKTheme.colors
    // Quién es y quién lo aparcó, con su inicial en su color, y el avatar a la derecha (spec 036). «1 de 3»
    // ya no se ve —lo dicen los puntos—, pero se sigue anunciando.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // El nombre encoge un poco antes de cortarse: es lo que dice qué vehículo es.
            BasicText(
                text = vehicle.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = AparKTheme.type.titleM.copy(color = LocalContentColor.current),
                autoSize = FitOneLine(min = 16.sp, max = AparKTheme.type.titleM.fontSize)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                vehicle.parkerInitial?.let { initial ->
                    PersonAvatar(initial, colors.person(vehicle.parkerSlot), size = AvatarSize.XS)
                    Spacer(Modifier.width(6.dp))
                }
                ShortParkedText(
                    location = vehicle.lastLocation,
                    currentUserId = currentUserId,
                    placeName = vehicle.parkedAtPlace?.textName(),
                    style = AparKTheme.type.bodyS,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        val pageOf = stringResource(Res.string.home_page_of, position, total)
        CardAvatar(vehicle, Modifier.semantics { contentDescription = pageOf })
    }

    // Lo que hay que saber de él: hasta cuándo puede estar ahí y lo que tiene pendiente. La fila mide
    // lo mismo con chips y sin ellos, para que todas las tarjetas midan igual, y nunca baja de línea:
    // si no cabe, los chips se acortan.
    val parked = (vehicle.lastLocation?.timestamp ?: 0L) != 0L
    val pendingDescription = pluralStringResource(Res.plurals.home_pending, pendingCount, pendingCount)
    AdaptiveChips(Modifier.fillMaxWidth().height(chipRowHeight())) { level ->
        if (parked) {
            RegulatedChip(vehicle.lastLocation?.regulatedUntil, onClick = onRegulated, compact = level >= 2)
        }
        if (pendingCount > 0) {
            AparkChip(
                text = when {
                    level == 0 -> pendingDescription
                    level == 1 || level == 2 -> pendingCount.toString()
                    else -> ""
                },
                tone = ChipTone.Warn,
                icon = Icons.Outlined.ErrorOutline,
                onClick = onOpenDetail,
                modifier = Modifier.semantics { contentDescription = pendingDescription }
            )
        }
    }

    // Aparcar: con el GPS, y en su ubicación predeterminada si la tiene (spec 024). Mientras aparca, el
    // indicador va dentro del botón, para que la tarjeta no cambie de alto.
    val place = vehicle.defaultPlace
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val hereLabel = stringResource(Res.string.home_park_vehicle, vehicle.name)
        AparkButton(
            onClick = onUpdateLocation,
            modifier = Modifier.weight(1f),
            enabled = !isLoading
        ) {
            if (isLoading && isSpecificLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current
                )
            } else {
                Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                ButtonLabel(hereLabel)
            }
        }
        if (place != null) {
            // La casa sola, tenga nombre o no (spec 031, y sin nombre desde la revisión de letra grande):
            // con el nombre, «Aparcar aquí» no cabía a su lado. El nombre lo dice el lector de pantalla.
            val placeDescription = if (place.name.isNotBlank()) {
                stringResource(Res.string.home_park_at_place_description, place.name)
            } else {
                stringResource(Res.string.home_park_at_place_unnamed)
            }
            AparkButton(
                onClick = onParkAtPlace,
                modifier = Modifier.semantics { contentDescription = placeDescription },
                variant = AparkButtonVariant.Tonal,
                enabled = !isLoading
            ) {
                Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        } else {
            // Sin ubicación predeterminada, el mismo hueco invita a ponerla, solo con la casa: es aquí
            // donde sirve, y al ponerla este botón pasa a ser el de aparcar allí (spec 031).
            val addDescription = stringResource(Res.string.home_add_place_description)
            AparkButton(
                onClick = onAddPlace,
                modifier = Modifier.semantics { contentDescription = addDescription },
                variant = AparkButtonVariant.Tonal,
                enabled = !isLoading
            ) {
                Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/**
 * El avatar en la tarjeta (spec 036). Ocupa el alto del nombre y la frase, y el dibujo sobresale hacia
 * los márgenes: así se ve más grande sin que la tarjeta crezca. Con la letra grande encoge, para dejarle
 * sitio al nombre.
 *
 * Recién aparcado ([parked]) lleva encima la marca de confirmación, y no se mueve de sitio.
 */
@Composable
private fun CardAvatar(vehicle: Vehicle, modifier: Modifier = Modifier, parked: Boolean = false) {
    val colors = AparKTheme.colors
    val width = if (isLargeFont()) 74.dp else 94.dp
    Box(modifier.size(width = width, height = 52.dp), contentAlignment = Alignment.Center) {
        VehicleAvatarImage(
            avatarFor(vehicle.avatar, vehicle.type),
            vehicle.color,
            Modifier.requiredWidth(width + 24.dp).offset(y = (-2).dp)
        )
        if (parked) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .size(24.dp)
                    .background(colors.bgSurface, CircleShape)
                    .padding(2.dp)
                    .background(colors.brandFill, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onBrand, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/**
 * Los chips de la tarjeta en una sola fila, acortándose hasta caber: [content] recibe el nivel, de 0
 * (todo el texto) a [ChipLevels] - 1 (lo más corto), y se usa el primero que cabe en el ancho. Con la
 * letra grande, «Hasta las 10:00» y «1 pendiente» no caben juntos: primero «1», luego el reloj con
 * «10:00», y al final el aviso solo con su icono.
 */
@Composable
private fun AdaptiveChips(modifier: Modifier, content: @Composable (level: Int) -> Unit) {
    SubcomposeLayout(modifier) { constraints ->
        val gap = 8.dp.roundToPx()
        var chosen = emptyList<Placeable>()
        for (level in 0 until ChipLevels) {
            val placeables = subcompose(level) { content(level) }
                .map { it.measure(Constraints(maxHeight = constraints.maxHeight)) }
            chosen = placeables
            val width = placeables.sumOf { it.width } + gap * (placeables.size - 1).coerceAtLeast(0)
            if (width <= constraints.maxWidth) break
        }
        val height = constraints.maxHeight.takeIf { it != Constraints.Infinity } ?: (chosen.maxOfOrNull { it.height } ?: 0)
        layout(constraints.maxWidth, height) {
            var x = 0
            chosen.forEach {
                it.place(x, (height - it.height) / 2)
                x += it.width + gap
            }
        }
    }
}

/** Cuántas formas de los chips hay, de la más larga a la más corta: ver [AdaptiveChips]. */
private const val ChipLevels = 4

/**
 * «Aparcado aquí» (spec 031): la confirmación de aparcar, en la propia tarjeta. Se anuncia sola al
 * aparecer, como lo hacía el aviso al que sustituye.
 */
@Composable
private fun JustParkedContent(
    vehicle: Vehicle,
    justParked: JustParked,
    onRegulated: () -> Unit,
    onUndo: (previous: Vehicle.LocationModel) -> Unit
) {
    val colors = AparKTheme.colors
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(Res.string.home_parked_title),
                style = AparKTheme.type.titleM,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                stringResource(Res.string.home_parked_subtitle, vehicle.name),
                style = AparKTheme.type.bodyS,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CardAvatar(vehicle, parked = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        justParked.undo?.let { previous ->
            AparkButton(
                text = stringResource(Res.string.undo),
                onClick = { onUndo(previous) },
                modifier = Modifier.weight(1f),
                variant = AparkButtonVariant.Outline,
                icon = Icons.AutoMirrored.Outlined.Undo
            )
        }
        AparkButton(
            text = stringResource(Res.string.regulated_end_time),
            onClick = onRegulated,
            modifier = Modifier.weight(1f),
            variant = AparkButtonVariant.Tonal,
            icon = Icons.Outlined.Timer
        )
    }
}

@Composable
fun AddVehicleCard(onClick: () -> Unit) {
    val colors = AparKTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = cardHeight()),
        shape = CardShape,
        color = colors.bgSurface,
        contentColor = colors.textPrimary,
        border = BorderStroke(1.5.dp, colors.borderStrong),
        shadowElevation = AparKTheme.elevation.card
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = cardHeight()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(colors.brandSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.brand, modifier = Modifier.size(26.dp))
            }
            Text(
                text = stringResource(Res.string.home_add_vehicle),
                style = AparKTheme.type.bodyStrong,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Los botones redondos sobre el mapa: 44 dp, la superficie y la sombra de lo que flota. */
@Composable
private fun MapFab(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).padding(2.dp),
        shape = CircleShape,
        color = AparKTheme.colors.bgSurface,
        contentColor = AparKTheme.colors.textPrimary,
        shadowElevation = AparKTheme.elevation.float
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Por qué página va el carrusel: la actual, alargada. Es solo para la vista; el lector de pantalla ya
 * oye «1 de 3» en la tarjeta.
 */
@Composable
private fun PageDots(count: Int, current: Int) {
    val colors = AparKTheme.colors
    Row(
        modifier = Modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val active = index == current
            Box(
                Modifier
                    .size(width = if (active) 18.dp else PageDotSize, height = PageDotSize)
                    .clip(CircleShape)
                    .background(if (active) colors.action else colors.textTertiary)
            )
        }
    }
}
