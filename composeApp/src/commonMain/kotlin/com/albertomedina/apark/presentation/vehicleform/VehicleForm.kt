package com.albertomedina.apark.presentation.vehicleform

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.catalog.VehicleCatalog
import com.albertomedina.apark.domain.catalog.searchNames
import com.albertomedina.apark.domain.model.EmissionsLabel
import com.albertomedina.apark.domain.model.Powertrain
import com.albertomedina.apark.domain.model.VehicleAvatar
import com.albertomedina.apark.domain.model.VehicleColor
import com.albertomedina.apark.domain.model.VehicleDetails
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.domain.model.avatarFor
import com.albertomedina.apark.domain.model.parseDay
import com.albertomedina.apark.presentation.components.AparkChoiceChip
import com.albertomedina.apark.presentation.components.AparkTextField
import com.albertomedina.apark.presentation.components.DateField
import com.albertomedina.apark.presentation.components.FieldLabel
import com.albertomedina.apark.presentation.components.VehicleAvatarImage
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import com.albertomedina.apark.ui.theme.isLargeFont
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource

/**
 * El formulario de un vehículo, compartido por crear y editar (spec 015, con los componentes del lienzo
 * desde la 031). Primero el tipo, la marca y el modelo, porque con ellos se rellena el nombre; después
 * la matrícula y la matriculación, el avatar y el color (spec 036), y lo demás plegado en «Más datos».
 *
 * No se desplaza solo: lo pone dentro de su pantalla quien lo usa, con lo que haga falta alrededor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleForm(
    state: VehicleFormState,
    catalog: VehicleCatalog,
    onEvent: (VehicleFormEvent) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val d = state.details
    val type = VehicleType.fromCode(d.type)
    val focusManager = LocalFocusManager.current
    val brands = remember(catalog, type) { catalog.brandsFor(type) }
    val models = remember(catalog, d.make, type) { catalog.modelsOf(d.make, type) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel(stringResource(Res.string.vehicle_form_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VehicleType.entries.forEach { option ->
                    val selected = type == option
                    AparkChoiceChip(
                        text = stringResource(option.label),
                        selected = selected,
                        onClick = { onEvent(VehicleFormEvent.TypeSelected(option.code)) },
                        icon = if (selected) option.icon else null,
                        large = true,
                        enabled = enabled
                    )
                }
            }
            TypeHint(state)
        }

        // Marca y modelo, uno al lado del otro: son cortos, y van juntos.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SuggestionField(
                value = d.make,
                onValueChange = { onEvent(VehicleFormEvent.MakeChanged(it)) },
                label = stringResource(Res.string.vehicle_form_make),
                names = brands,
                enabled = enabled,
                // Elegida la marca, lo siguiente es el modelo.
                onPicked = { focusManager.moveFocus(FocusDirection.Next) },
                modifier = Modifier.weight(1f)
            )
            SuggestionField(
                value = d.model,
                onValueChange = { onEvent(VehicleFormEvent.ModelChanged(it)) },
                label = stringResource(Res.string.vehicle_form_model),
                names = models,
                enabled = enabled,
                // Elegido el modelo, el nombre ya está escrito: se cierra el teclado para que se vea.
                onPicked = { focusManager.clearFocus() },
                modifier = Modifier.weight(1f)
            )
        }

        val nameIsAutomatic = d.name.isBlank() || d.name.trim() == generatedName(d.make, d.model)
        AparkTextField(
            value = d.name,
            onValueChange = { onEvent(VehicleFormEvent.NameChanged(it)) },
            label = stringResource(Res.string.add_vehicle_name_label),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            isError = state.nameError,
            supportingText = when {
                state.nameError -> stringResource(Res.string.add_vehicle_name_error)
                nameIsAutomatic -> stringResource(Res.string.vehicle_form_name_auto)
                else -> null
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next)
        )

        AparkTextField(
            value = d.licensePlate,
            onValueChange = { onEvent(VehicleFormEvent.PlateChanged(it)) },
            label = stringResource(Res.string.add_vehicle_plate_label),
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done)
        )

        // De ella salen los plazos de la ITV (spec 025). Opcional, y se puede quitar.
        // Va a la vista, no en «Más datos», para que se ponga al crear (spec 026).
        DateField(
            label = stringResource(Res.string.vehicle_form_registration),
            date = parseDay(d.registrationDate),
            onChange = { onEvent(VehicleFormEvent.RegistrationDateChanged(it)) },
            onClear = { onEvent(VehicleFormEvent.RegistrationDateChanged(null)) },
            supportingText = { Text(stringResource(Res.string.vehicle_form_registration_hint)) },
            enabled = enabled,
            latest = Clock.System.todayIn(TimeZone.currentSystemDefault()),
            modifier = Modifier.fillMaxWidth()
        )

        // El avatar y el color, a la vista y juntos (spec 036): se elige uno viendo el otro. Van después de
        // lo obligatorio, que está arriba, para no retrasar el alta.
        AvatarPicker(d, onEvent, enabled)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(Res.string.vehicle_form_color))
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                VehicleColor.entries.forEach { option ->
                    ColorSwatch(
                        color = option,
                        selected = d.color == option.code,
                        enabled = enabled,
                        onClick = { onEvent(VehicleFormEvent.ColorSelected(option.code)) }
                    )
                }
            }
        }

        MoreToggle(expanded = state.showMore, onClick = { onEvent(VehicleFormEvent.MoreToggled) })

        if (state.showMore) {
            MoreDetails(state, onEvent, enabled)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreDetails(state: VehicleFormState, onEvent: (VehicleFormEvent) -> Unit, enabled: Boolean) {
    val d = state.details
    val powertrain = Powertrain.fromCode(d.powertrain)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ChoiceGroup(stringResource(Res.string.vehicle_form_powertrain)) {
            Powertrain.entries.forEach { option ->
                AparkChoiceChip(
                    text = stringResource(option.label),
                    selected = powertrain == option,
                    onClick = { onEvent(VehicleFormEvent.PowertrainSelected(option.code)) },
                    enabled = enabled
                )
            }
        }

        // El combustible depende del sistema (criterio 3): un eléctrico no se reposta, uno de pila
        // de combustible solo lleva hidrógeno, y sin sistema elegido se ofrece todo.
        when (powertrain) {
            Powertrain.ELECTRIC, Powertrain.FUEL_CELL -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(stringResource(Res.string.vehicle_form_fuel))
                Hint(stringResource(if (powertrain == Powertrain.ELECTRIC) Res.string.vehicle_form_fuel_electric else Res.string.vehicle_form_fuel_hydrogen))
            }
            else -> ChoiceGroup(stringResource(Res.string.vehicle_form_fuel)) {
                (powertrain ?: Powertrain.OTHER).allowedFuels.forEach { option ->
                    AparkChoiceChip(
                        text = stringResource(option.label),
                        selected = d.fuel == option.code,
                        onClick = { onEvent(VehicleFormEvent.FuelSelected(option.code)) },
                        enabled = enabled
                    )
                }
            }
        }

        ChoiceGroup(stringResource(Res.string.vehicle_form_emissions)) {
            EmissionsLabel.entries.forEach { option ->
                AparkChoiceChip(
                    text = stringResource(option.label),
                    selected = d.emissionsLabel == option.code,
                    onClick = { onEvent(VehicleFormEvent.EmissionsLabelSelected(option.code)) },
                    enabled = enabled
                )
            }
        }
    }
}

/**
 * Los avatares (spec 036), ya en el color del vehículo. Siempre hay uno elegido: el que se tocó o, si no,
 * el del tipo. De tres en tres, y de dos en dos con la letra grande, para que quepan sus nombres.
 */
@Composable
private fun AvatarPicker(d: VehicleDetails, onEvent: (VehicleFormEvent) -> Unit, enabled: Boolean) {
    val current = avatarFor(d.avatar, d.type)
    val columns = if (isLargeFont()) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FieldLabel(stringResource(Res.string.vehicle_form_avatar))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VehicleAvatar.entries.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { option ->
                        AvatarOption(
                            avatar = option,
                            color = d.color,
                            selected = option == current,
                            enabled = enabled,
                            onClick = { onEvent(VehicleFormEvent.AvatarSelected(option.code)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Los huecos de la última fila, para que sus casillas midan lo mismo que las demás.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun AvatarOption(
    avatar: VehicleAvatar,
    color: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val c = AparKTheme.colors
    val shape = RoundedCornerShape(AparkRadius.field)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) c.bgSurface else c.bgSubtle)
            // El borde está siempre, transparente, para que elegir no mueva nada.
            .border(2.dp, if (selected) c.action else Color.Transparent, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        VehicleAvatarImage(avatar, color, Modifier.fillMaxWidth())
        Text(
            stringResource(avatar.label),
            style = AparKTheme.type.caption,
            color = if (selected) c.textPrimary else c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Una etiqueta y sus opciones en chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceGroup(label: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(label)
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

/**
 * Un campo de texto con sugerencias **debajo, en línea**, y no en un menú emergente: así se comporta
 * igual en las dos plataformas y con el teclado abierto (diseño de la spec 015). Lo escrito vale
 * siempre, esté o no en la lista (criterio 5): las sugerencias solo ayudan.
 */
@Composable
private fun SuggestionField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    names: List<String>,
    enabled: Boolean,
    onPicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AparKTheme.colors
    var focused by remember { mutableStateOf(false) }
    // Si ya pone exactamente uno de la lista, porque se ha elegido o se ha escrito igual, no hay nada
    // más que sugerir. «skoda» sí sigue sugiriendo «Škoda», por si se quiere bien escrito.
    val suggestions = remember(value, names) {
        if (names.any { it == value.trim() }) emptyList() else searchNames(value, names)
    }

    Column(modifier) {
        AparkTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
        )
        if (focused && suggestions.isNotEmpty()) {
            val shape = RoundedCornerShape(AparkRadius.field)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(shape)
                    .background(c.bgSurface)
                    .border(1.dp, c.borderSubtle, shape)
            ) {
                suggestions.forEachIndexed { index, suggestion ->
                    if (index > 0) HorizontalDivider(color = c.borderSubtle)
                    Text(
                        text = suggestion,
                        style = AparKTheme.type.body,
                        color = c.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                onValueChange(suggestion)
                                onPicked()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Una muestra de la paleta, como en el lienzo: el círculo del color con su borde fino —el del tema,
 * para que el blanco se vea en claro y el negro en oscuro—, y la elegida con un aro. El lector de
 * pantalla dice su nombre y si está elegida (criterio 10).
 */
@Composable
private fun ColorSwatch(color: VehicleColor, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = AparKTheme.colors
    val name = stringResource(color.label)
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(40.dp)
                .then(if (selected) Modifier.border(2.dp, c.textPrimary, CircleShape) else Modifier)
                .padding(4.dp)
                .background(color.swatch, CircleShape)
                .border(1.dp, c.borderStrong, CircleShape)
        )
    }
}

/** «Más datos»: el motor, el combustible y la etiqueta, plegados en una tarjeta gris. */
@Composable
private fun MoreToggle(expanded: Boolean, onClick: () -> Unit) {
    val c = AparKTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AparkRadius.card))
            .background(c.bgSubtle)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(Res.string.vehicle_form_more), style = AparKTheme.type.bodyStrong, color = c.textPrimary)
            Text(stringResource(Res.string.vehicle_form_more_hint), style = AparKTheme.type.bodyS, color = c.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            contentDescription = null,
            tint = c.textSecondary
        )
    }
}

/**
 * Bajo los chips del tipo (spec 026): para qué sirve, mientras no hay ninguno elegido, o el error si
 * se intentó guardar sin él. Si el tipo no es obligatorio —un vehículo antiguo al editar—, nada.
 */
@Composable
private fun TypeHint(state: VehicleFormState) {
    when {
        state.typeError -> {
            val message = stringResource(Res.string.vehicle_form_type_error)
            Text(
                message,
                style = AparKTheme.type.caption,
                color = AparKTheme.colors.danger,
                modifier = Modifier.semantics { error(message) }
            )
        }
        state.typeRequired && state.details.type.isBlank() -> Text(
            stringResource(Res.string.vehicle_form_type_required),
            style = AparKTheme.type.caption,
            color = AparKTheme.colors.textSecondary
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = AparKTheme.type.bodyS, color = AparKTheme.colors.textSecondary)
}
