package com.albertomedina.apark.presentation.defaultplace

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkFieldDefaults
import com.albertomedina.apark.presentation.components.VehiclePin
import com.albertomedina.apark.presentation.components.VehiclePinSpec
import com.albertomedina.apark.presentation.components.rememberVehiclePinPainter
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.presentation.components.PlacePickerMap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Elegir la ubicación predeterminada de un vehículo (spec 024): se mueve el mapa hasta que la plaza
 * queda bajo el marcador del centro, se le pone nombre y se guarda. Si ya la tiene, también se quita.
 *
 * El mapa ocupa todo lo que deja el panel de abajo, y no queda debajo de él: así el centro del mapa es
 * el centro de lo que se ve, que es donde está el marcador.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultPlaceScreen(
    vehicleId: String,
    viewModel: DefaultPlaceViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent

    LaunchedEffect(vehicleId) { onEvent(DefaultPlaceEvent.Load(vehicleId)) }
    LaunchedEffect(state.closeRequested) { if (state.closeRequested) onBack() }

    val defaultName = stringResource(Res.string.default_place_default_name)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.default_place_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val initial = state.initial
                if (initial == null) {
                    CircularProgressIndicator()
                } else {
                    // Nace una vez, donde dice el ViewModel; después lo mueve quien mira.
                    key(initial) {
                        PlacePickerMap(
                            modifier = Modifier.fillMaxSize(),
                            initial = initial,
                            initialZoom = state.initialZoom,
                            onCenterChanged = { onEvent(DefaultPlaceEvent.CenterChanged(it)) }
                        )
                    }
                    CenterPin()
                    Surface(
                        shape = RoundedCornerShape(AparkRadius.chip),
                        color = AparKTheme.colors.bgSurface,
                        contentColor = AparKTheme.colors.textPrimary,
                        shadowElevation = AparKTheme.elevation.float,
                        modifier = Modifier.align(Alignment.TopCenter).padding(12.dp)
                    ) {
                        Text(
                            stringResource(Res.string.default_place_hint),
                            style = AparKTheme.type.chip,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // El panel de abajo, como una hoja del sistema (spec 031): el nombre, y guardar o quitar.
            Surface(
                shape = RoundedCornerShape(topStart = AparkRadius.sheet, topEnd = AparkRadius.sheet),
                color = AparKTheme.colors.bgSurface,
                shadowElevation = AparKTheme.elevation.sheet
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val name = state.name ?: defaultName
                    OutlinedTextField(
                        value = name,
                        onValueChange = { onEvent(DefaultPlaceEvent.NameChanged(it)) },
                        label = { Text(stringResource(Res.string.default_place_name)) },
                        singleLine = true,
                        supportingText = { Text("${name.length} / ${Vehicle.DefaultPlace.NAME_MAX_LENGTH}") },
                        shape = AparkFieldDefaults.shape,
                        colors = AparkFieldDefaults.colors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.existing != null) {
                            AparkButton(
                                text = stringResource(Res.string.default_place_remove),
                                onClick = { onEvent(DefaultPlaceEvent.RemoveClicked) },
                                variant = AparkButtonVariant.Danger
                            )
                        }
                        AparkButton(
                            text = stringResource(Res.string.default_place_save),
                            onClick = { onEvent(DefaultPlaceEvent.SaveClicked(defaultName)) },
                            enabled = state.center != null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * El marcador fijo del centro: el pin de la ubicación predeterminada, el mismo dibujo que el del mapa
 * (spec 031). Dibujado aquí, encima del mapa, y no dentro de él: así es el mismo en Android y en iOS.
 * Se sube lo justo para que su punta, y no su centro, caiga en el centro del mapa.
 */
@Composable
private fun CenterPin() {
    val painter = rememberVehiclePinPainter()
    val density = LocalDensity.current
    val spec = remember {
        VehiclePinSpec(selected = true, atPlace = true, type = null, label = null, initial = null, personSlot = null)
    }
    val geometry = remember(painter, density) { painter.geometry(spec, density) }
    val lift = with(density) { (geometry.anchor.y * geometry.size.height - geometry.size.height / 2).toDp() }
    Box(Modifier.offset(y = -lift)) {
        VehiclePin(spec, painter, geometry)
    }
}
