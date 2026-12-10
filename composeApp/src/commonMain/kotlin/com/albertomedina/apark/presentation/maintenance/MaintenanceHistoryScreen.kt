package com.albertomedina.apark.presentation.maintenance

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.presentation.vehicledetail.MembersState
import com.albertomedina.apark.presentation.vehicledetail.VehicleDetailEvent
import com.albertomedina.apark.presentation.vehicledetail.VehicleDetailViewModel
import com.albertomedina.apark.utils.SnackbarMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * El historial de mantenimiento completo de un vehículo (spec 027), agrupado por año, con el mismo
 * formulario y la misma hoja que la sección del detalle.
 *
 * El vehículo y sus miembros los trae un `VehicleDetailViewModel` propio, el mismo que el detalle: los
 * nombres de quién apuntó cada una, y saber si ya no se tiene acceso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceHistoryScreen(
    vehicleId: String,
    onBack: () -> Unit,
    viewModel: MaintenanceViewModel = koinViewModel(),
    vehicleViewModel: VehicleDetailViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent
    val snackbarHostState = remember { SnackbarHostState() }
    var activeMessage by remember { mutableStateOf<SnackbarMessage?>(null) }

    LaunchedEffect(vehicleId) {
        vehicleViewModel.onEvent(VehicleDetailEvent.Load(vehicleId))
        onEvent(MaintenanceEvent.Started(vehicleId))
    }
    // Te han quitado o se ha borrado: aquí ya no hay nada que ver, como en el detalle.
    LaunchedEffect(vehicleState.isGone) { if (vehicleState.isGone) onBack() }

    val showSnackbar: suspend (SnackbarMessage) -> SnackbarResult = { message ->
        activeMessage = message
        snackbarHostState.showSnackbar(
            message.message,
            actionLabel = message.actionLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
    }
    val names = (vehicleState.members as? MembersState.Loaded)?.members.orEmpty().associate { it.uid to it.displayName }
    val memberIds = vehicleState.vehicle?.memberIds.orEmpty().toSet()
    MaintenanceMessages(state, onEvent, memberIds, showSnackbar)

    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                activeMessage?.let {
                    Snackbar(snackbarData = data, containerColor = it.backgroundColor(), contentColor = it.contentColor(), actionColor = it.contentColor())
                } ?: Snackbar(snackbarData = data)
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.maintenance_history_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.today != null) {
                ExtendedFloatingActionButton(
                    onClick = { onEvent(MaintenanceEvent.AddOpened()) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.maintenance_add)) }
                )
            }
        }
    ) { padding ->
        val byYear = state.records.groupBy { it.day?.year }
        when {
            state.loadFailed -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
                Text(stringResource(Res.string.maintenance_load_error), color = MaterialTheme.colorScheme.error)
            }
            state.records.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
                Text(stringResource(Res.string.maintenance_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                byYear.forEach { (year, records) ->
                    item(key = "year-$year") {
                        Text(
                            year?.toString() ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp)
                                .semantics { heading() }
                        )
                    }
                    items(records, key = { it.id }) { record ->
                        Column { MaintenanceItem(record, onClick = { onEvent(MaintenanceEvent.Viewed(record)) }) }
                    }
                }
                // Que el botón flotante no tape la última.
                item { Box(Modifier.padding(bottom = 88.dp)) }
            }
        }
    }

    MaintenanceSheets(state, onEvent, names, vehicleState.currentUserId)
}
