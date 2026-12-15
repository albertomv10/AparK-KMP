package com.albertomedina.apark.presentation.maintenance

import androidx.compose.material.icons.outlined.Add
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.Tile
import com.albertomedina.apark.presentation.components.TileRow
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.presentation.components.euroText
import com.albertomedina.apark.presentation.components.groupedNumber
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.presentation.components.DraftTextField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.presentation.components.DateField
import com.albertomedina.apark.presentation.components.StandardAparKButton
import com.albertomedina.apark.presentation.components.Who
import com.albertomedina.apark.presentation.components.euroInput
import com.albertomedina.apark.presentation.components.whoIs
import com.albertomedina.apark.utils.SnackbarMessage
import com.albertomedina.apark.utils.sheetShrinksAboveKeyboard
import org.jetbrains.compose.resources.stringResource

/**
 * La sección «Historial» del detalle (spec 027, rehecha en la 031): lo gastado este año y los últimos
 * kilómetros, «Añadir intervención», y todas las intervenciones, por años y la más reciente primero. Ya
 * no hay una pantalla aparte con el historial completo: está aquí.
 *
 * Arrancar la escucha, los avisos y las hojas no van aquí, sino en el detalle: «Hecho» en un
 * vencimiento abre el formulario desde otra sección, y tiene que poder hacerlo esté donde esté.
 */
@Composable
fun ColumnScope.MaintenanceHistory(state: MaintenanceUiState, onEvent: (MaintenanceEvent) -> Unit) {
    val colors = AparKTheme.colors
    val year = state.today?.year
    val spent = state.records.filter { it.day?.year == year }.sumOf { it.costCents ?: 0 }
    val km = state.knownKm
    if (year != null && (spent > 0 || km != null)) {
        TileRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            if (spent > 0) {
                Tile(euroText(spent), stringResource(Res.string.maintenance_spent_in, year), Modifier.weight(1f))
            }
            km?.let { Tile(groupedNumber(it.km), stringResource(Res.string.vehicle_detail_km), Modifier.weight(1f)) }
        }
    }
    AparkButton(
        text = stringResource(Res.string.maintenance_add),
        onClick = { onEvent(MaintenanceEvent.AddOpened()) },
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        variant = AparkButtonVariant.Tonal,
        icon = Icons.Outlined.Add,
        enabled = state.today != null,
        fullWidth = true
    )
    if (state.loadFailed) {
        StatusText(stringResource(Res.string.maintenance_load_error), colors.danger)
    } else if (state.records.isEmpty()) {
        StatusText(stringResource(Res.string.maintenance_none), colors.textSecondary)
    }
    state.records.groupBy { it.day?.year }.forEach { (recordsYear, records) ->
        SectionTitle(recordsYear?.toString() ?: "—", start = 20.dp)
        RowGroup(Modifier.padding(horizontal = 16.dp)) {
            records.forEachIndexed { index, record ->
                MaintenanceItem(
                    record,
                    divider = index < records.lastIndex,
                    onClick = { onEvent(MaintenanceEvent.Viewed(record)) }
                )
            }
        }
    }
}

/** Los avisos: borrada, con «Deshacer», o el error de una escritura. */
@Composable
fun MaintenanceMessages(
    state: MaintenanceUiState,
    onEvent: (MaintenanceEvent) -> Unit,
    memberIds: Set<String>,
    showSnackbar: suspend (SnackbarMessage) -> SnackbarResult
) {
    val deletedText = stringResource(Res.string.maintenance_deleted_snackbar)
    val undoText = stringResource(Res.string.undo)
    val errorText = stringResource(Res.string.maintenance_error)
    LaunchedEffect(state.message) {
        when (val message = state.message ?: return@LaunchedEffect) {
            is MaintenanceMessage.Deleted -> {
                val result = showSnackbar(SnackbarMessage.Success(deletedText, actionLabel = undoText))
                if (result == SnackbarResult.ActionPerformed) onEvent(MaintenanceEvent.Undo(message.previous, memberIds))
            }
            MaintenanceMessage.Error -> showSnackbar(SnackbarMessage.Error(errorText))
        }
        onEvent(MaintenanceEvent.MessageShown)
    }
}

/** El formulario y la hoja de una intervención, si alguno está abierto. */
@Composable
fun MaintenanceSheets(
    state: MaintenanceUiState,
    onEvent: (MaintenanceEvent) -> Unit,
    names: Map<String, String>,
    currentUserId: String?
) {
    state.viewing?.let { record -> RecordSheet(record, whoIs(record.createdBy, currentUserId, names), onEvent) }
    state.form?.let { form -> MaintenanceFormSheet(form, state, onEvent) }
}

@Composable
private fun StatusText(text: String, color: Color) {
    Text(
        text,
        style = AparKTheme.type.body,
        color = color,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

/**
 * Una intervención, como fila del lienzo (spec 031): el icono de su tipo, su nombre, la fecha, los
 * kilómetros y el taller debajo, y el coste a la derecha («—» si no lo tiene).
 */
@Composable
fun MaintenanceItem(record: MaintenanceRecord, divider: Boolean, onClick: () -> Unit) {
    val details = listOfNotNull(
        record.day?.let { dayText(it) },
        record.km?.let { stringResource(Res.string.maintenance_km, groupedNumber(it)) },
        record.workshop.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
    AparkRow(
        title = record.displayName(),
        subtitle = details.ifEmpty { null },
        icon = record.maintenanceType.icon,
        divider = divider,
        onClick = onClick,
        trailing = {
            Text(
                record.costCents?.let { euroText(it) } ?: "—",
                style = AparKTheme.type.body,
                color = AparKTheme.colors.textSecondary,
                maxLines = 1
            )
        }
    )
}

/** Todo lo de una intervención, quién la apuntó, y editarla o borrarla. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordSheet(record: MaintenanceRecord, author: Who, onEvent: (MaintenanceEvent) -> Unit) {
    val costText = record.costCents?.let { euroInput(it) } ?: ""
    ModalBottomSheet(
        onDismissRequest = { onEvent(MaintenanceEvent.ViewDismissed) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MaintenanceTypeIcon(record.maintenanceType)
                Spacer(Modifier.width(16.dp))
                Text(record.displayName(), style = MaterialTheme.typography.titleLarge)
            }
            Text(record.summary(), style = MaterialTheme.typography.bodyLarge)
            if (record.workshop.isNotBlank()) {
                Text(record.workshop, style = MaterialTheme.typography.bodyLarge)
            }
            if (record.note.isNotBlank()) {
                Text(record.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (author) {
                Who.You -> Byline(stringResource(Res.string.maintenance_by_you))
                is Who.Named -> Byline(stringResource(Res.string.maintenance_by, author.name))
                Who.Unknown -> Unit
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onEvent(MaintenanceEvent.DeleteRequested(record)) }) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.reminders_delete), color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { onEvent(MaintenanceEvent.EditOpened(record, costText)) }) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.reminders_edit))
                }
            }
        }
    }
}

@Composable
private fun Byline(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * El formulario de una intervención (spec 027): el tipo, su nombre si es «Otro», la fecha —hoy por
 * defecto, y nunca futura—, los kilómetros, el coste, el taller y la nota. Los márgenes y el teclado,
 * como en la hoja de los vencimientos.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceFormSheet(form: MaintenanceForm, state: MaintenanceUiState, onEvent: (MaintenanceEvent) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editing by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = { onEvent(MaintenanceEvent.FormDismissed) },
        sheetState = sheetState,
        contentWindowInsets = {
            if (editing && sheetShrinksAboveKeyboard) WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            else BottomSheetDefaults.windowInsets
        }
    ) {
        val focusManager = LocalFocusManager.current
        val closeKeyboard = KeyboardActions(onDone = { focusManager.clearFocus() })
        val next = KeyboardActions(onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) })
        Column(
            Modifier
                .onFocusChanged { editing = it.hasFocus }
                .focusGroup()
                .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(if (form.editing == null) Res.string.maintenance_form_add_title else Res.string.maintenance_form_edit_title),
                style = MaterialTheme.typography.titleLarge
            )

            Text(stringResource(Res.string.maintenance_form_type), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaintenanceType.entries.forEach { type ->
                    FilterChip(
                        selected = form.type == type,
                        onClick = { focusManager.clearFocus(); onEvent(MaintenanceEvent.TypeSelected(type)) },
                        label = { Text(stringResource(type.label)) },
                        leadingIcon = { Icon(type.icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                    )
                }
            }

            if (form.isCustom) {
                DraftTextField(
                    initial = form.title,
                    onValueChange = { onEvent(MaintenanceEvent.TitleChanged(it)) },
                    maxLength = MaintenanceRecord.TITLE_MAX_LENGTH,
                    label = { Text(stringResource(Res.string.reminders_form_name)) },
                    supportingText = { text -> Counter(text.length, MaintenanceRecord.TITLE_MAX_LENGTH) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = closeKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            DateField(
                label = stringResource(Res.string.reminders_form_date),
                date = form.date,
                onChange = { focusManager.clearFocus(); onEvent(MaintenanceEvent.DateChanged(it)) },
                latest = state.today,
                modifier = Modifier.fillMaxWidth()
            )

            DraftTextField(
                initial = form.km,
                onValueChange = { onEvent(MaintenanceEvent.KmChanged(it)) },
                maxLength = 7,
                digitsOnly = true,
                label = { Text(stringResource(Res.string.maintenance_form_km)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = next,
                modifier = Modifier.fillMaxWidth()
            )

            DraftTextField(
                initial = form.cost,
                onValueChange = { onEvent(MaintenanceEvent.CostChanged(it)) },
                maxLength = 12,
                label = { Text(stringResource(Res.string.maintenance_form_cost)) },
                isError = form.costInvalid,
                supportingText = if (form.costInvalid) {
                    { Text(stringResource(Res.string.maintenance_form_cost_error)) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = next,
                modifier = Modifier.fillMaxWidth()
            )

            DraftTextField(
                initial = form.workshop,
                onValueChange = { onEvent(MaintenanceEvent.WorkshopChanged(it)) },
                maxLength = MaintenanceRecord.WORKSHOP_MAX_LENGTH,
                label = { Text(stringResource(Res.string.maintenance_form_workshop)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
                keyboardActions = next,
                modifier = Modifier.fillMaxWidth()
            )

            DraftTextField(
                initial = form.note,
                onValueChange = { onEvent(MaintenanceEvent.NoteChanged(it)) },
                maxLength = MaintenanceRecord.NOTE_MAX_LENGTH,
                label = { Text(stringResource(Res.string.reminders_form_note)) },
                supportingText = { text -> Counter(text.length, MaintenanceRecord.NOTE_MAX_LENGTH) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                keyboardActions = closeKeyboard,
                modifier = Modifier.fillMaxWidth()
            )

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                StandardAparKButton(onClick = { onEvent(MaintenanceEvent.FormConfirmed) }, enabled = form.canSubmit) {
                    Text(stringResource(Res.string.save))
                }
            }
        }
    }
}

/** «12 / 40», a la derecha, debajo de un campo con límite. */
@Composable
private fun Counter(length: Int, max: Int) {
    Text("$length / $max", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
}
