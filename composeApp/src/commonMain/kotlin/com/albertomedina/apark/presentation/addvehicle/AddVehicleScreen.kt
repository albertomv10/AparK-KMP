package com.albertomedina.apark.presentation.addvehicle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.AparkSnackbar
import com.albertomedina.apark.presentation.components.AparkTopBar
import com.albertomedina.apark.presentation.components.SegmentedControl
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.presentation.vehicleform.VehicleForm
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import com.albertomedina.apark.utils.SnackbarMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVehicleScreen(
    viewModel: AddVehicleViewModel = koinViewModel(),
    onBack: () -> Unit,
    /** Recién creado, a elegir su ubicación predeterminada, con su id. */
    onPickDefaultPlace: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    val notAuthenticatedMessage = stringResource(Res.string.add_vehicle_error_not_authenticated)
    val genericErrorMessage = stringResource(Res.string.add_vehicle_error_generic)
    val joinInvalidMessage = stringResource(Res.string.join_vehicle_error_invalid)
    val joinUsedMessage = stringResource(Res.string.join_vehicle_error_used)
    val joinExpiredMessage = stringResource(Res.string.join_vehicle_error_expired)
    val joinAlreadyMemberMessage = stringResource(Res.string.join_vehicle_error_already_member)
    val joinGenericMessage = stringResource(Res.string.join_vehicle_error)

    LaunchedEffect(state.shouldNavigateBack) {
        if (state.shouldNavigateBack) {
            onBack()
            viewModel.onEvent(AddVehicleEvent.NavigationHandled)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            activeSnackbarMessage = msg
            val text = when (msg.message) {
                AddVehicleViewModel.ERROR_NOT_AUTHENTICATED_KEY -> notAuthenticatedMessage
                AddVehicleViewModel.ERROR_GENERIC_KEY -> genericErrorMessage
                AddVehicleViewModel.ERROR_JOIN_INVALID_KEY -> joinInvalidMessage
                AddVehicleViewModel.ERROR_JOIN_USED_KEY -> joinUsedMessage
                AddVehicleViewModel.ERROR_JOIN_EXPIRED_KEY -> joinExpiredMessage
                AddVehicleViewModel.ERROR_JOIN_ALREADY_MEMBER_KEY -> joinAlreadyMemberMessage
                AddVehicleViewModel.ERROR_JOIN_KEY -> joinGenericMessage
                else -> msg.message
            }
            snackbarHostState.showSnackbar(
                message = text,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            viewModel.onEvent(AddVehicleEvent.SnackBarDismissed)
        }
    }

    state.createdVehicleId?.let { vehicleId ->
        DefaultPlacePrompt(
            vehicleName = state.form.details.name,
            onChoose = { onPickDefaultPlace(vehicleId) },
            onLater = onBack
        )
    }

    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data -> AparkSnackbar(data, activeSnackbarMessage) }
        },
        // Cerrar a la izquierda y el título en medio, como una hoja a pantalla completa (spec 031).
        topBar = {
            AparkTopBar(
                title = stringResource(Res.string.add_vehicle_title),
                navigationIcon = Icons.Outlined.Close,
                navigationDescription = stringResource(Res.string.add_vehicle_back),
                onNavigate = onBack
            )
        },
        // El botón, siempre a la vista y encima del teclado.
        bottomBar = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator()
                } else {
                    val joining = state.selectedTab == 1
                    AparkButton(
                        text = stringResource(if (joining) Res.string.join_vehicle_action else Res.string.add_vehicle_create),
                        onClick = {
                            keyboardController?.hide()
                            viewModel.onEvent(if (joining) AddVehicleEvent.JoinClicked else AddVehicleEvent.SaveClicked)
                        },
                        fullWidth = true
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Las dos formas de tener un vehículo, juntas: crear el tuyo, o unirte al de otro.
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.add_vehicle_tab_create),
                    stringResource(Res.string.add_vehicle_tab_join)
                ),
                selected = state.selectedTab,
                onSelect = { viewModel.onEvent(AddVehicleEvent.TabSelected(it)) }
            )

            if (state.selectedTab == 1) {
                JoinContent(
                    code = state.code,
                    codeError = state.codeError,
                    enabled = !state.isLoading,
                    onCodeChange = { viewModel.onEvent(AddVehicleEvent.CodeChanged(it)) },
                    onDone = {
                        keyboardController?.hide()
                        viewModel.onEvent(AddVehicleEvent.JoinClicked)
                    }
                )
            } else {
                // Crear y editar comparten formulario (spec 015): marca y modelo primero, y el nombre
                // se rellena solo.
                VehicleForm(
                    state = state.form,
                    catalog = state.catalog,
                    onEvent = { viewModel.onEvent(AddVehicleEvent.Form(it)) },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Recién creado el vehículo, dónde se deja normalmente (spec 031): es el momento natural de poner la
 * ubicación predeterminada, que si no se queda escondida en «Datos». «Ahora no», o cerrar la hoja,
 * vuelve como antes.
 */
@Composable
private fun DefaultPlacePrompt(vehicleName: String, onChoose: () -> Unit, onLater: () -> Unit) {
    AparkFormSheet(
        onDismissRequest = onLater,
        title = stringResource(Res.string.place_prompt_title),
        subtitle = vehicleName
    ) {
        Text(stringResource(Res.string.place_prompt_body), style = AparKTheme.type.bodyL, color = AparKTheme.colors.textSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AparkButton(
                text = stringResource(Res.string.place_prompt_choose),
                onClick = onChoose,
                icon = Icons.Outlined.Home,
                fullWidth = true
            )
            AparkButton(
                text = stringResource(Res.string.place_prompt_later),
                onClick = onLater,
                variant = AparkButtonVariant.Ghost,
                fullWidth = true
            )
        }
    }
}

/** Lo que tienen las invitaciones (spec 007): ocho letras y números. */
private const val CODE_LENGTH = 8

/**
 * «Tengo un código», como en el lienzo: qué es y de dónde sale, y el código en ocho casillas. Las
 * minúsculas pasan a mayúsculas y lo que no sea letra o número no entra; el servidor tampoco distingue.
 */
@Composable
private fun JoinContent(
    code: String,
    codeError: Boolean,
    enabled: Boolean,
    onCodeChange: (String) -> Unit,
    onDone: () -> Unit
) {
    val c = AparKTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(88.dp).clip(RoundedCornerShape(28.dp)).background(c.brandSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.GroupAdd, contentDescription = null, tint = c.brand, modifier = Modifier.size(40.dp))
        }
        Text(
            stringResource(Res.string.join_vehicle_title),
            style = AparKTheme.type.titleL,
            color = c.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(Res.string.join_vehicle_body),
            style = AparKTheme.type.bodyL,
            color = c.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        CodeCells(code, onCodeChange, isError = codeError, enabled = enabled, onDone = onDone)
    }
}

/**
 * Un campo de texto de verdad, escondido, debajo de las ocho casillas que lo dibujan: el teclado, pegar
 * y el lector de pantalla funcionan como en cualquier campo. La casilla que toca escribir va en azul.
 *
 * **El nombre y la ayuda van dentro del campo**, como la etiqueta de Material: lo que se dibuja en su
 * `decorationBox` es parte de él para el lector de pantalla. Un `contentDescription` puesto en el campo
 * no llegaba a TalkBack, y la ayuda dibujada aparte era un texto suelto.
 */
@Composable
private fun CodeCells(code: String, onCodeChange: (String) -> Unit, isError: Boolean, enabled: Boolean, onDone: () -> Unit) {
    val c = AparKTheme.colors
    val label = stringResource(Res.string.join_vehicle_code_label)
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = code,
        onValueChange = { onCodeChange(it.filter(Char::isLetterOrDigit).uppercase().take(CODE_LENGTH)) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { innerTextField ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(contentAlignment = Alignment.Center) {
                // Solo para el lector de pantalla: el título de encima ya dice qué es.
                Text(label, modifier = Modifier.size(1.dp), color = Color.Transparent, maxLines = 1)
                // El campo de verdad, invisible: recibe el texto y el cursor.
                Box(Modifier.alpha(0f)) { innerTextField() }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    repeat(CODE_LENGTH) { index ->
                        // Un hueco en medio: el código se lee en dos bloques de cuatro.
                        if (index == CODE_LENGTH / 2) Spacer(Modifier.width(6.dp))
                        val active = focused && index == code.length.coerceAtMost(CODE_LENGTH - 1)
                        val shape = RoundedCornerShape(AparkRadius.sm)
                        Box(
                            Modifier
                                .weight(1f)
                                .widthIn(max = 40.dp)
                                .height(52.dp)
                                .clip(shape)
                                .background(c.bgSurface)
                                .border(
                                    width = if (active || isError) 2.dp else 1.5.dp,
                                    color = when {
                                        isError -> c.danger
                                        active -> c.brand
                                        else -> c.borderStrong
                                    },
                                    shape = shape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                code.getOrNull(index)?.toString() ?: "",
                                style = AparKTheme.type.plate.copy(fontSize = 20.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold),
                                color = c.textPrimary
                            )
                        }
                    }
                }
            }
            Text(
                stringResource(if (isError) Res.string.join_vehicle_code_error else Res.string.join_vehicle_code_hint),
                style = AparKTheme.type.bodyS,
                color = if (isError) c.danger else c.textTertiary,
                textAlign = TextAlign.Center
            )
            }
        }
    )
}
