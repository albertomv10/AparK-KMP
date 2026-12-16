package com.albertomedina.apark.presentation.incidents

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import apark.composeapp.generated.resources.Res
import com.albertomedina.apark.domain.model.Fuel
import com.albertomedina.apark.domain.model.Incident
import com.albertomedina.apark.domain.model.IncidentCategory
import com.albertomedina.apark.domain.model.IncidentType
import com.albertomedina.apark.domain.model.Powertrain
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.incidentsView
import com.albertomedina.apark.presentation.components.AparKConfirmDialog
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkChoiceChip
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.DraftTextField
import com.albertomedina.apark.presentation.components.FieldCounter
import com.albertomedina.apark.presentation.components.FieldLabel
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.whenWhoText
import com.albertomedina.apark.presentation.components.whoIs
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.SnackbarMessage
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * La sección «Incidencias» del detalle (spec 019, con las filas del lienzo desde la 031): el título con
 * «Reportar», las abiertas en un grupo, y las resueltas de los últimos 30 días, plegadas.
 *
 * @param names el nombre de cada miembro por su uid, de la lista que ya carga el detalle. Quien ya no
 *   es miembro no está, y su incidencia sale solo con cuándo (criterio 2).
 * @param showSnackbar el aviso lo pinta el `Scaffold` del detalle, que es el que tiene el hueco.
 */
@Composable
fun ColumnScope.IncidentsSection(
    vehicle: Vehicle,
    isOwner: Boolean,
    names: Map<String, String>,
    showSnackbar: suspend (SnackbarMessage) -> SnackbarResult,
    viewModel: IncidentsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent

    LaunchedEffect(vehicle.id) { onEvent(IncidentsEvent.Started(vehicle.id)) }

    val resolvedText = stringResource(Res.string.incidents_resolved_snackbar)
    val undoText = stringResource(Res.string.undo)
    val errorText = stringResource(Res.string.incidents_error)
    LaunchedEffect(state.message) {
        when (val message = state.message ?: return@LaunchedEffect) {
            is IncidentsMessage.Resolved -> {
                val result = showSnackbar(SnackbarMessage.Success(resolvedText, actionLabel = undoText))
                if (result == SnackbarResult.ActionPerformed) onEvent(IncidentsEvent.Undo(message.incidentId))
            }
            IncidentsMessage.Error -> showSnackbar(SnackbarMessage.Error(errorText))
        }
        onEvent(IncidentsEvent.MessageShown)
    }

    // Las resueltas de más de 30 días se ocultan aunque la caducidad de Firestore aún no las haya
    // borrado (criterio 10). La hora se toma en cada recomposición: basta, no hace falta un reloj.
    val view = incidentsView(state.incidents, Clock.System.now().toEpochMilliseconds())
    val currentUserId = state.currentUserId

    SectionTitle(stringResource(Res.string.incidents_title), start = 20.dp) {
        AparkLink(
            text = stringResource(Res.string.incidents_report),
            onClick = { onEvent(IncidentsEvent.ReportOpened) },
            icon = Icons.Outlined.Add,
            enabled = currentUserId != null
        )
    }
    if (state.loadFailed) {
        // Sin esto, una escucha que falla se leería como «Sin incidencias abiertas».
        StatusText(stringResource(Res.string.incidents_load_error), AparKTheme.colors.danger)
    } else if (view.open.isEmpty()) {
        StatusText(stringResource(Res.string.incidents_none_open), AparKTheme.colors.textSecondary)
    } else {
        RowGroup(Modifier.padding(horizontal = 16.dp)) {
            view.open.forEachIndexed { index, incident ->
                IncidentItem(
                    incident = incident,
                    byline = whenWhoText(incident.createdAt, whoIs(incident.reportedBy, currentUserId, names), ReportedSentences),
                    canDelete = currentUserId != null && (incident.reportedBy == currentUserId || isOwner),
                    divider = index < view.open.lastIndex,
                    onResolve = { onEvent(IncidentsEvent.Resolve(incident)) },
                    onDelete = { onEvent(IncidentsEvent.DeleteRequested(incident)) }
                )
            }
        }
    }

    if (view.resolved.isNotEmpty()) {
        ResolvedHeader(count = view.resolved.size, expanded = state.showResolved) { onEvent(IncidentsEvent.ResolvedToggled) }
        if (state.showResolved) {
            RowGroup(Modifier.padding(horizontal = 16.dp)) {
                view.resolved.forEachIndexed { index, incident ->
                    IncidentItem(
                        incident = incident,
                        byline = whenWhoText(incident.resolvedAt, whoIs(incident.resolvedBy, currentUserId, names), ResolvedSentences),
                        canDelete = currentUserId != null && (incident.reportedBy == currentUserId || isOwner),
                        divider = index < view.resolved.lastIndex,
                        onResolve = null,
                        onDelete = { onEvent(IncidentsEvent.DeleteRequested(incident)) }
                    )
                }
            }
        }
    }

    state.form?.let { form ->
        ReportSheet(
            form = form,
            vehicleName = vehicle.name,
            powertrain = Powertrain.fromCode(vehicle.powertrain),
            fuel = Fuel.fromCode(vehicle.fuel),
            onEvent = onEvent
        )
    }

    if (state.pendingDelete != null) {
        AparKConfirmDialog(
            title = stringResource(Res.string.incidents_delete_title),
            text = stringResource(Res.string.incidents_delete_message),
            confirmLabel = stringResource(Res.string.incidents_delete),
            dismissLabel = stringResource(Res.string.cancel),
            onConfirm = { onEvent(IncidentsEvent.DeleteConfirmed) },
            onDismiss = { onEvent(IncidentsEvent.DeleteDismissed) },
            isDestructive = true
        )
    }
}

@Composable
private fun StatusText(text: String, color: Color) {
    Text(text, style = AparKTheme.type.bodyS, color = color, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
}

/**
 * Una incidencia, como fila del lienzo: su icono, su nombre, la nota, y quién y cuándo en una línea
 * aparte y más pequeña (criterio 1 de la spec 019: los tres se distinguen a simple vista). «Resolver»
 * al final, y borrar en el menú.
 *
 * @param onResolve `null` en las resueltas, que van atenuadas y sin «Resolver».
 */
@Composable
private fun IncidentItem(
    incident: Incident,
    byline: String,
    canDelete: Boolean,
    divider: Boolean,
    onResolve: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val c = AparKTheme.colors
    val resolved = incident.isResolved
    var menuOpen by remember { mutableStateOf(false) }
    AparkRow(
        title = incident.displayName(),
        subtitle = incident.note.ifBlank { null },
        detail = byline,
        icon = incident.icon,
        iconTint = if (resolved) c.textTertiary else c.textPrimary,
        titleColor = if (resolved) c.textSecondary else c.textPrimary,
        divider = divider,
        trailing = if (onResolve == null && !canDelete) null else {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onResolve != null) {
                        AparkLink(stringResource(Res.string.incidents_resolve_short), onClick = onResolve)
                    }
                    if (canDelete) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(
                                    Icons.Outlined.MoreHoriz,
                                    contentDescription = stringResource(Res.string.incidents_more_actions),
                                    tint = c.textSecondary
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.incidents_delete), color = c.danger) },
                                    onClick = {
                                        menuOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

/** «Resueltas (n)», que pliega y despliega la lista. */
@Composable
private fun ResolvedHeader(count: Int, expanded: Boolean, onToggle: () -> Unit) {
    val c = AparKTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = expanded, onClick = onToggle, role = Role.Button)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(Res.string.incidents_resolved_title, count),
            style = AparKTheme.type.label,
            color = c.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = c.textSecondary)
    }
}

/**
 * El formulario de reportar (spec 019, en la hoja del lienzo desde la 031). La categoría solo agrupa:
 * lo que se elige es qué le pasa, de entre los tipos que tienen sentido para este vehículo (criterio
 * 5). Lo que no encaje es «Personalizada», al final, con su nombre. La nota es opcional en los dos
 * casos.
 *
 * **Solo se desplazan los tipos**: el nombre de una personalizada, la nota y «Reportar» quedan siempre
 * a la vista, debajo. Por eso la hoja no se desplaza entera, y la columna de los tipos lleva
 * `weight(1f, fill = false)`: ocupa lo que dejan los demás, como mucho, y si cabe todo no estira la
 * hoja. Cuando hay más tipos arriba o abajo, ese borde se difumina.
 *
 * Elegir un tipo cierra el teclado.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportSheet(
    form: ReportForm,
    vehicleName: String,
    powertrain: Powertrain?,
    fuel: Fuel?,
    onEvent: (IncidentsEvent) -> Unit
) {
    val typesScroll = rememberScrollState()
    AparkFormSheet(
        onDismissRequest = { onEvent(IncidentsEvent.ReportDismissed) },
        title = stringResource(Res.string.incidents_report),
        subtitle = vehicleName,
        scrollable = false
    ) { sheet ->
        val select: (IncidentType) -> Unit = { sheet.clearFocus(); onEvent(IncidentsEvent.TypeSelected(it)) }
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fadingEdges(typesScroll, 32.dp)
                .verticalScroll(typesScroll),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Todos los tipos a la vez, separados por categorías: se toca directamente el que es.
            val groups = IncidentCategory.entries
                .map { it to it.types.filter { type -> type.appliesTo(powertrain, fuel) } }
                .filter { (_, types) -> types.isNotEmpty() }
            groups.forEachIndexed { index, (category, types) ->
                FieldLabel(stringResource(category.label))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEach { type ->
                        AparkChoiceChip(stringResource(type.label), selected = form.type == type, onClick = { select(type) })
                    }
                    // «Personalizada» cierra la última categoría, en el azul de lo que se sale de la
                    // lista, como en el lienzo.
                    if (index == groups.lastIndex) {
                        val custom = form.type == IncidentType.CUSTOM
                        AparkChoiceChip(
                            text = stringResource(IncidentType.CUSTOM.label),
                            selected = custom,
                            onClick = { select(IncidentType.CUSTOM) },
                            icon = if (custom) null else Icons.Outlined.Add,
                            accent = true
                        )
                    }
                }
            }
        }

        // Fuera del scroll: «Personalizada» es lo último de la lista, y su nombre, al final de la
        // parte que se desplaza, quedaría oculto bajo el borde. Aquí sale justo encima de la nota.
        if (form.isCustom) {
            DraftTextField(
                initial = form.title,
                onValueChange = { onEvent(IncidentsEvent.TitleChanged(it)) },
                maxLength = Incident.TITLE_MAX_LENGTH,
                label = { Text(stringResource(Res.string.incidents_form_title)) },
                supportingText = { text -> FieldCounter(text.length, Incident.TITLE_MAX_LENGTH) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = sheet.closeKeyboard,
                modifier = Modifier.fillMaxWidth()
            )
        }
        DraftTextField(
            initial = form.note,
            onValueChange = { onEvent(IncidentsEvent.NoteChanged(it)) },
            maxLength = Incident.NOTE_MAX_LENGTH,
            label = { Text(stringResource(Res.string.incidents_form_note)) },
            supportingText = { text -> FieldCounter(text.length, Incident.NOTE_MAX_LENGTH) },
            minLines = 2,
            maxLines = 5,
            // «Hecho» en vez de salto de línea: una nota es una frase o dos, y así el teclado se
            // puede cerrar desde él. El texto sigue partiéndose en varias líneas al escribir.
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = sheet.closeKeyboard,
            modifier = Modifier.fillMaxWidth()
        )
        AparkButton(
            text = stringResource(Res.string.incidents_form_submit),
            onClick = { onEvent(IncidentsEvent.ReportConfirmed) },
            variant = AparkButtonVariant.Brand,
            enabled = form.canSubmit,
            fullWidth = true
        )
    }
}

/**
 * Difumina el borde de arriba y el de abajo de algo que se desplaza, cada uno solo si hay más contenido
 * por ese lado: así se ve que la lista sigue. Se pinta la transparencia del propio contenido, no un
 * color encima, para que valga sobre cualquier fondo, en claro y en oscuro.
 */
private fun Modifier.fadingEdges(scroll: ScrollState, length: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = length.toPx().coerceAtMost(size.height / 2)
        if (scroll.canScrollBackward) {
            drawRect(
                brush = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = edge),
                size = size.copy(height = edge),
                blendMode = BlendMode.DstIn
            )
        }
        if (scroll.canScrollForward) {
            val top = size.height - edge
            drawRect(
                brush = Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = top, endY = size.height),
                topLeft = Offset(0f, top),
                size = size.copy(height = edge),
                blendMode = BlendMode.DstIn
            )
        }
    }

