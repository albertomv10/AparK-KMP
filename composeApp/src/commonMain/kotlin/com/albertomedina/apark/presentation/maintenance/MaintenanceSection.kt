package com.albertomedina.apark.presentation.maintenance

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

/** Las que se ven en el detalle; las demás, en el historial completo. */
const val MAINTENANCE_DETAIL_LIMIT = 3

/**
 * La sección «Mantenimiento» del detalle (spec 027): las [MAINTENANCE_DETAIL_LIMIT] más recientes,
 * «Ver todo (N)» si hay más, y el botón de añadir. El ViewModel lo crea el detalle, porque «Hecho» en
 * un vencimiento también le abre el formulario.
 *
 * @param showSnackbar el aviso lo pinta el `Scaffold` del detalle, que es el que tiene el hueco.
 */
@Composable
fun ColumnScope.MaintenanceSection(
    vehicleId: String,
    state: MaintenanceUiState,
    onEvent: (MaintenanceEvent) -> Unit,
    names: Map<String, String>,
    currentUserId: String?,
    memberIds: Set<String>,
    title: @Composable () -> Unit,
    showSnackbar: suspend (SnackbarMessage) -> SnackbarResult,
    onSeeAll: () -> Unit
) {
    LaunchedEffect(vehicleId) { onEvent(MaintenanceEvent.Started(vehicleId)) }
    MaintenanceMessages(state, onEvent, memberIds, showSnackbar)

    title()
    if (state.loadFailed) {
        StatusText(stringResource(Res.string.maintenance_load_error), MaterialTheme.colorScheme.error)
    } else if (state.records.isEmpty()) {
        StatusText(stringResource(Res.string.maintenance_none), MaterialTheme.colorScheme.onSurfaceVariant)
    }
    state.records.take(MAINTENANCE_DETAIL_LIMIT).forEach { record ->
        MaintenanceItem(record, onClick = { onEvent(MaintenanceEvent.Viewed(record)) })
    }
    if (state.records.size > MAINTENANCE_DETAIL_LIMIT) {
        TextButton(onClick = onSeeAll, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(Res.string.maintenance_see_all, state.records.size))
        }
    }

    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        OutlinedButton(onClick = { onEvent(MaintenanceEvent.AddOpened()) }, enabled = state.today != null) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.maintenance_add))
        }
    }

    MaintenanceSheets(state, onEvent, names, currentUserId)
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
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
    )
}

/** Una intervención: su icono, su nombre, la fecha, los kilómetros y el coste, y el taller debajo. */
@Composable
fun MaintenanceItem(record: MaintenanceRecord, onClick: () -> Unit) {
    val dimmed = MaterialTheme.colorScheme.onSurfaceVariant
    ListItem(
        headlineContent = {
            Text(record.displayName(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        },
        supportingContent = {
            Column {
                Text(record.summary(), style = MaterialTheme.typography.bodyMedium, color = dimmed)
                if (record.workshop.isNotBlank()) {
                    Text(record.workshop, style = MaterialTheme.typography.bodySmall, color = dimmed)
                }
            }
        },
        leadingContent = { MaintenanceTypeIcon(record.maintenanceType) },
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp)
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
