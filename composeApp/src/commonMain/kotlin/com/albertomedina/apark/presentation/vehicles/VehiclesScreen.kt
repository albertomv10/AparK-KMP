package com.albertomedina.apark.presentation.vehicles

import com.albertomedina.apark.ui.theme.isLargeFont
import com.albertomedina.apark.presentation.components.StandardAparKTextButton
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.outlined.Add
import androidx.compose.ui.semantics.heading
import com.albertomedina.apark.domain.model.parkerInitial
import com.albertomedina.apark.domain.model.parkerSlot
import com.albertomedina.apark.presentation.components.AvatarSize
import com.albertomedina.apark.presentation.components.PersonAvatar
import com.albertomedina.apark.presentation.components.VehicleAvatarImage
import com.albertomedina.apark.presentation.components.AparkSnackbar
import com.albertomedina.apark.utils.SnackbarMessage
import com.albertomedina.apark.presentation.components.RoundIconButton
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.ShortParkedText
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.presentation.components.textName
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Pending
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.avatarFor
import com.albertomedina.apark.domain.model.parkedAtPlace
import com.albertomedina.apark.presentation.components.ParkedText
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.presentation.components.SectionTitle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * La lista de vehículos: la puerta de entrada a gestionar cada uno, y el sitio donde se ordenan.
 *
 * Lo que la separa del carrusel del mapa es que enseña **cómo está** cada vehículo: arriba,
 * «Pendiente», con las incidencias abiertas de todos (spec 020). Las filas de los vehículos no llevan
 * iconos: lo pendiente ya está encima. Ver `docs/NAVIGATION.md`.
 *
 * **Ordenar** (spec 016) es un modo: «Ordenar», junto al título «Tus vehículos» (spec 020), enseña
 * un asa en cada fila, se arrastra por ella y «Hecho», en el mismo sitio, lo guarda una sola vez.
 * Mientras tanto «Pendiente» se oculta y las filas no abren el detalle, para que tocar y arrastrar no
 * se pisen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun VehiclesScreen(
    viewModel: VehiclesViewModel = koinViewModel(),
    onNavigateToDetails: (String) -> Unit,
    onNavigateToAddVehicle: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val vehicles = state.shownVehicles
    val snackbarHostState = remember { SnackbarHostState() }
    val reorderError = stringResource(Res.string.reorder_error)
    val loadError = stringResource(Res.string.vehicles_load_error)

    LaunchedEffect(state.errorKey) {
        val (text, duration) = when (state.errorKey) {
            null -> return@LaunchedEffect
            // Como en *Inicio*: es lo que explica una lista vacía, así que se queda más tiempo.
            VehiclesViewModel.ERROR_LOAD_KEY -> loadError to SnackbarDuration.Long
            else -> reorderError to SnackbarDuration.Short
        }
        snackbarHostState.showSnackbar(text, withDismissAction = true, duration = duration)
        viewModel.onEvent(VehiclesEvent.MessageShown)
    }

    // Atrás termina de ordenar, igual que «Hecho»: lo movido no se pierde.
    BackHandler(enabled = state.isReordering) {
        viewModel.onEvent(VehiclesEvent.ReorderFinished)
    }

    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        // El título grande y el «+» a su lado, como en el lienzo (spec 031), en lugar de la barra y el
        // botón flotante. Mientras se ordena, el «+» se va: no es momento de añadir.
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                    .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(Res.string.tab_vehicles),
                    style = AparKTheme.type.titleL,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                if (!state.isReordering) {
                    RoundIconButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = stringResource(Res.string.home_add_vehicle),
                        onClick = onNavigateToAddVehicle
                    )
                }
            }
        },
        // Aquí solo hay errores: de cargar o de ordenar.
        snackbarHost = { SnackbarHost(snackbarHostState) { data -> AparkSnackbar(data, SnackbarMessage.Error(data.visuals.message)) } }
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }

            vehicles.isEmpty() -> EmptyState(Modifier.fillMaxSize().padding(padding))

            else -> VehicleList(
                vehicles = vehicles,
                // Mientras se ordena no se enseña: la lista que se mueve queda sola, arriba.
                pending = state.pending?.takeUnless { state.isReordering },
                currentUserId = state.currentUserId,
                isReordering = state.isReordering,
                onOpen = onNavigateToDetails,
                onReorder = { viewModel.onEvent(VehiclesEvent.ReorderStarted) },
                onReorderDone = { viewModel.onEvent(VehiclesEvent.ReorderFinished) },
                onMove = { from, to -> viewModel.onEvent(VehiclesEvent.Moved(from, to)) },
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        }
    }
}

@Composable
private fun VehicleList(
    vehicles: List<Vehicle>,
    /** «Pendiente», delante de los vehículos; `null` mientras se ordena. */
    pending: Pending?,
    currentUserId: String?,
    isReordering: Boolean,
    onOpen: (String) -> Unit,
    onReorder: () -> Unit,
    onReorderDone: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier
) {
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    // La librería da posiciones de la lista entera, y delante de los vehículos puede haber filas de
    // «Pendiente», así que se traducen por la clave de cada fila, que es el id del vehículo.
    val currentVehicles by rememberUpdatedState(vehicles)
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = currentVehicles.indexOfFirst { it.id == from.key }
        val toIndex = currentVehicles.indexOfFirst { it.id == to.key }
        if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
        onMove(fromIndex, toIndex)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    // «Pendiente» aparece encima de los vehículos cuando ya están pintados: al llegar sus incidencias,
    // o al terminar de ordenar. `LazyColumn` mantiene a la vista la fila que estaba arriba, así que la
    // sección quedaba por encima, tapada por la barra. Si se estaba arriba del todo, se sigue arriba;
    // si no, se respeta dónde se estaba. Se pide aquí, en la composición, antes de medir las filas
    // nuevas: lo que se lee es todavía la posición de antes.
    val showsPending = pending != null && pending.isShown
    remember(showsPending) {
        Snapshot.withoutReadObservation {
            if (showsPending && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                listState.requestScrollToItem(0)
            }
        }
    }
    val moveUp = stringResource(Res.string.vehicles_move_up)
    val moveDown = stringResource(Res.string.vehicles_move_down)

    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        if (pending != null) pendingSection(pending, onOpen)

        // El título de la lista lleva «Ordenar», que es lo que se hace con ella; mientras se ordena,
        // «Hecho» en el mismo sitio. Se ve en los dos modos, así que es lo primero de la lista al
        // ordenar y el botón no se mueve de la vista al cambiar.
        item(key = "vehicles_header") {
            SectionTitle(stringResource(Res.string.vehicles_list_title), start = 20.dp) {
                if (isReordering) {
                    StandardAparKTextButton(text = stringResource(Res.string.vehicles_reorder_done), onClick = onReorderDone)
                } else if (vehicles.size >= 2) {
                    StandardAparKTextButton(text = stringResource(Res.string.vehicles_reorder), onClick = onReorder)
                }
            }
        }

        // Sin ordenar, los vehículos van juntos en un grupo, como en el lienzo (spec 031). Al ordenar, cada
        // uno es un elemento de la lista, que es lo que necesita la librería para arrastrarlos.
        if (!isReordering) {
            item(key = "vehicles_group") {
                RowGroup(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    vehicles.forEachIndexed { index, vehicle ->
                        VehicleRow(
                            vehicle = vehicle,
                            currentUserId = currentUserId,
                            onClick = { onOpen(vehicle.id) },
                            divider = index < vehicles.lastIndex,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = AparKTheme.colors.textTertiary
                                )
                            }
                        )
                    }
                }
            }
        } else items(vehicles, key = { it.id }) { vehicle ->
            ReorderableItem(reorderState, key = vehicle.id, enabled = true) { isDragging ->
                val elevation by animateDpAsState(if (isDragging) 6.dp else 0.dp)
                val index = vehicles.indexOf(vehicle)

                // Para el lector de pantalla, que no arrastra: subir y bajar de uno en uno.
                val accessibility = Modifier.semantics {
                    customActions = listOfNotNull(
                        CustomAccessibilityAction(moveUp) { onMove(index, index - 1); true }
                            .takeIf { index > 0 },
                        CustomAccessibilityAction(moveDown) { onMove(index, index + 1); true }
                            .takeIf { index < vehicles.lastIndex }
                    )
                }

                Surface(
                    shadowElevation = elevation,
                    color = AparKTheme.colors.bgBase,
                    modifier = accessibility.padding(horizontal = 16.dp)
                ) {
                    VehicleRow(
                        vehicle = vehicle,
                        currentUserId = currentUserId,
                        onClick = null,
                        divider = true,
                        trailing = {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                // Decorativa: el lector de pantalla tiene «Subir» y «Bajar».
                                contentDescription = null,
                                tint = AparKTheme.colors.textSecondary,
                                modifier = Modifier
                                    .draggableHandle(
                                        onDragStarted = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    )
                                    .padding(8.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Un vehículo de la lista (spec 031): su avatar (spec 036), su nombre, y quién lo aparcó —su inicial en
 * su color— con cuándo y la matrícula.
 */
@Composable
private fun VehicleRow(
    vehicle: Vehicle,
    currentUserId: String?,
    /** `null` mientras se ordena: la fila no se puede tocar, para que tocar y arrastrar no se pisen. */
    onClick: (() -> Unit)?,
    divider: Boolean,
    trailing: @Composable () -> Unit
) {
    val colors = AparKTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = 64.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VehicleAvatarImage(avatarFor(vehicle.avatar, vehicle.type), vehicle.color, Modifier.width(72.dp))
            // Con la letra grande, la matrícula en su propia línea y la frase en dos: al lado de la
            // matrícula, «Su plaza · hoy a las 15:32» se quedaba en «Su pla…».
            val large = isLargeFont()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = vehicle.name,
                    style = AparKTheme.type.bodyStrong,
                    maxLines = if (large) 2 else 1,
                    overflow = TextOverflow.Ellipsis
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
                        style = AparKTheme.type.rowSub,
                        color = colors.textSecondary,
                        maxLines = if (large) 2 else 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (vehicle.licensePlate.isNotBlank() && !large) {
                        Text(
                            " · ${vehicle.licensePlate}",
                            style = AparKTheme.type.rowSub,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
                if (vehicle.licensePlate.isNotBlank() && large) {
                    Text(vehicle.licensePlate, style = AparKTheme.type.rowSub, color = colors.textSecondary)
                }
            }
            trailing()
        }
        if (divider) HorizontalDivider(color = colors.borderSubtle)
    }
}

@Composable
private fun EmptyState(modifier: Modifier) {
    Column(modifier.padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(
            text = stringResource(Res.string.vehicles_empty),
            style = AparKTheme.type.bodyStrong,
            color = AparKTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
