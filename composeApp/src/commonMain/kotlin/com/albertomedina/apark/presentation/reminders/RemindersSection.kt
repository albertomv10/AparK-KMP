package com.albertomedina.apark.presentation.reminders

import com.albertomedina.apark.presentation.components.DraftTextField
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.daysLeft
import com.albertomedina.apark.presentation.components.DateField
import com.albertomedina.apark.presentation.components.StandardAparKButton
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.presentation.components.dueText
import com.albertomedina.apark.presentation.components.groupedNumber
import com.albertomedina.apark.utils.SnackbarMessage
import com.albertomedina.apark.utils.sheetShrinksAboveKeyboard
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * La sección «Vencimientos» del detalle (spec 025): los del vehículo, el más próximo primero, con el
 * color de lo que falta; el botón de añadir; y el formulario y el diálogo de «Hecho».
 *
 * @param showSnackbar el aviso lo pinta el `Scaffold` del detalle, que es el que tiene el hueco.
 */
@Composable
fun ColumnScope.RemindersSection(
    vehicle: Vehicle,
    title: @Composable () -> Unit,
    showSnackbar: suspend (SnackbarMessage) -> SnackbarResult,
    /** «Hecho» con «Apuntarlo en el historial» marcada: abrir su formulario (spec 027). */
    onAddToHistory: (MaintenanceType, LocalDate) -> Unit,
    viewModel: RemindersViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent

    LaunchedEffect(vehicle.id) { onEvent(RemindersEvent.Started(vehicle.id)) }
    LaunchedEffect(vehicle.type, vehicle.registrationDate) {
        onEvent(RemindersEvent.VehicleChanged(vehicle.type, vehicle.registrationDate))
    }

    val doneText = stringResource(Res.string.reminders_done_snackbar)
    val deletedText = stringResource(Res.string.reminders_deleted_snackbar)
    val undoText = stringResource(Res.string.undo)
    val errorText = stringResource(Res.string.reminders_error)
    LaunchedEffect(state.message) {
        when (val message = state.message ?: return@LaunchedEffect) {
            is RemindersMessage.Completed -> {
                val result = showSnackbar(SnackbarMessage.Success(doneText, actionLabel = undoText))
                if (result == SnackbarResult.ActionPerformed) onEvent(RemindersEvent.Undo(message.previous))
            }
            is RemindersMessage.Deleted -> {
                val result = showSnackbar(SnackbarMessage.Success(deletedText, actionLabel = undoText))
                if (result == SnackbarResult.ActionPerformed) onEvent(RemindersEvent.Undo(message.previous))
            }
            RemindersMessage.Error -> showSnackbar(SnackbarMessage.Error(errorText))
        }
        onEvent(RemindersEvent.MessageShown)
    }

    LaunchedEffect(state.historyRequest) {
        val request = state.historyRequest ?: return@LaunchedEffect
        onAddToHistory(request.type, request.date)
        onEvent(RemindersEvent.HistoryRequestHandled)
    }

    title()
    if (state.loadFailed) {
        StatusText(stringResource(Res.string.reminders_load_error), MaterialTheme.colorScheme.error)
    } else if (state.reminders.isEmpty()) {
        StatusText(stringResource(Res.string.reminders_none), MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val today = state.today
    state.reminders.forEach { reminder ->
        ReminderItem(
            reminder = reminder,
            daysLeft = today?.let { reminder.daysLeft(it) },
            onDone = { onEvent(RemindersEvent.DoneRequested(reminder)) },
            onEdit = { onEvent(RemindersEvent.EditOpened(reminder)) },
            onDelete = { onEvent(RemindersEvent.DeleteRequested(reminder)) }
        )
    }

    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        OutlinedButton(onClick = { onEvent(RemindersEvent.AddOpened) }, enabled = today != null) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.reminders_add))
        }
    }

    state.form?.let { form -> ReminderSheet(form, state, onEvent) }
    state.done?.let { done -> DoneDialog(done, state.today, onEvent) }
}

@Composable
private fun StatusText(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
    )
}

/**
 * Un vencimiento: su icono, su nombre, cuándo vence y cuánto falta —en el color de error si ya venció
 * y en el terciario si avisa—, la última vez y la nota. «Hecho» a la vista; editar y borrar, en el
 * menú.
 */
@Composable
private fun ReminderItem(
    reminder: Reminder,
    daysLeft: Int?,
    onDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val color = reminderColor(daysLeft)
    val dimmed = MaterialTheme.colorScheme.onSurfaceVariant
    var menuOpen by remember { mutableStateOf(false) }
    val due = reminder.due

    ListItem(
        headlineContent = {
            Text(reminder.displayName(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        },
        supportingContent = {
            Column {
                if (due != null) {
                    val whenText = daysLeft?.let { "${dayText(due)} · ${dueText(it)}" } ?: dayText(due)
                    val urgent = daysLeft != null && daysLeft <= Reminder.WARNING_DAYS
                    Text(
                        whenText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (urgent) color else dimmed,
                        fontWeight = if (urgent) FontWeight.Medium else null
                    )
                }
                reminder.dueKm?.let { km ->
                    Text(stringResource(Res.string.reminders_km, groupedNumber(km)), style = MaterialTheme.typography.bodySmall, color = dimmed)
                }
                reminder.lastDone?.let { last ->
                    Text(stringResource(Res.string.reminders_last_done, dayText(last)), style = MaterialTheme.typography.bodySmall, color = dimmed)
                }
                if (reminder.note.isNotBlank()) {
                    Text(reminder.note, style = MaterialTheme.typography.bodyMedium, color = dimmed, modifier = Modifier.padding(top = 2.dp))
                }
            }
        },
        leadingContent = { ReminderKindIcon(reminder.reminderKind, color) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDone) {
                    Icon(
                        Icons.Default.CheckCircleOutline,
                        contentDescription = stringResource(Res.string.reminders_done),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.incidents_more_actions))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.reminders_edit)) },
                            onClick = { menuOpen = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.reminders_delete), color = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
        },
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

/**
 * El formulario de un vencimiento (spec 025): el tipo —sin los fijos que ya tiene—, su nombre si es
 * «Otro», la fecha, los kilómetros si es la revisión, y la nota. Al editar, el tipo no cambia.
 *
 * Los márgenes y el teclado, como en la hoja de reportar una incidencia: la hoja pone los suyos, en
 * iOS deja de reservar el de abajo mientras se escribe ([sheetShrinksAboveKeyboard]), y el teclado se
 * cierra tocando fuera o con «Hecho». Aquí todo cabe, y la hoja entera se desplaza si no.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderSheet(form: ReminderForm, state: RemindersUiState, onEvent: (RemindersEvent) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editing by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = { onEvent(RemindersEvent.FormDismissed) },
        sheetState = sheetState,
        contentWindowInsets = {
            if (editing && sheetShrinksAboveKeyboard) WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            else BottomSheetDefaults.windowInsets
        }
    ) {
        val focusManager = LocalFocusManager.current
        val closeKeyboard = KeyboardActions(onDone = { focusManager.clearFocus() })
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
            val isNew = form.editing == null
            Text(
                stringResource(if (isNew) Res.string.reminders_form_add_title else Res.string.reminders_form_edit_title),
                style = MaterialTheme.typography.titleLarge
            )

            if (isNew) {
                Text(stringResource(Res.string.reminders_form_kind), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val offered = ReminderKind.FIXED.filterNot { it in state.existingKinds } + ReminderKind.CUSTOM
                    offered.forEach { kind ->
                        FilterChip(
                            selected = form.kind == kind,
                            onClick = { focusManager.clearFocus(); onEvent(RemindersEvent.KindSelected(kind)) },
                            label = { Text(stringResource(kind.label)) },
                            leadingIcon = { Icon(kind.icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        )
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    form.kind?.let { ReminderKindIcon(it, MaterialTheme.colorScheme.primary, size = 32.dp, iconSize = 18.dp) }
                    Spacer(Modifier.width(12.dp))
                    Text(form.kind?.let { stringResource(it.label) } ?: "", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (form.isCustom) {
                DraftTextField(
                    initial = form.title,
                    onValueChange = { onEvent(RemindersEvent.TitleChanged(it)) },
                    maxLength = Reminder.TITLE_MAX_LENGTH,
                    label = { Text(stringResource(Res.string.reminders_form_name)) },
                    supportingText = { text -> Counter(text.length, Reminder.TITLE_MAX_LENGTH) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = closeKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val itvMissing = state.itvMissing
            DateField(
                label = stringResource(Res.string.reminders_form_date),
                date = form.dueDate,
                onChange = { focusManager.clearFocus(); onEvent(RemindersEvent.DateChanged(it)) },
                supportingText = when {
                    form.kind == ReminderKind.ITV && form.proposed -> {
                        { Text(stringResource(Res.string.reminders_itv_proposal)) }
                    }
                    form.kind == ReminderKind.ITV && form.editing == null && itvMissing != null -> {
                        val missing = when (itvMissing) {
                            ItvMissing.TYPE -> Res.string.reminders_itv_needs_type
                            ItvMissing.REGISTRATION -> Res.string.reminders_itv_needs_registration
                            ItvMissing.TYPE_AND_REGISTRATION -> Res.string.reminders_itv_needs_type_and_registration
                        }
                        { Text(stringResource(missing)) }
                    }
                    else -> null
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (form.kind == ReminderKind.SERVICE) {
                DraftTextField(
                    initial = form.km,
                    onValueChange = { onEvent(RemindersEvent.KmChanged(it)) },
                    maxLength = 7,
                    digitsOnly = true,
                    label = { Text(stringResource(Res.string.reminders_form_km)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = closeKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            DraftTextField(
                initial = form.note,
                onValueChange = { onEvent(RemindersEvent.NoteChanged(it)) },
                maxLength = Reminder.NOTE_MAX_LENGTH,
                label = { Text(stringResource(Res.string.reminders_form_note)) },
                supportingText = { text -> Counter(text.length, Reminder.NOTE_MAX_LENGTH) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = closeKeyboard,
                modifier = Modifier.fillMaxWidth()
            )

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                StandardAparKButton(onClick = { onEvent(RemindersEvent.FormConfirmed) }, enabled = form.canSubmit) {
                    Text(stringResource(Res.string.save))
                }
            }
        }
    }
}

/**
 * «Hecho» (spec 025, criterio 6): cuándo se hizo, hoy por defecto, y la fecha del siguiente, ya
 * propuesta. Uno personalizado puede quedarse «Sin siguiente», y entonces se borra.
 */
@Composable
private fun DoneDialog(done: DoneForm, today: LocalDate?, onEvent: (RemindersEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(RemindersEvent.DoneDismissed) },
        title = { Text(stringResource(Res.string.reminders_done_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(done.reminder.displayName(), style = MaterialTheme.typography.titleMedium)
                DateField(
                    label = stringResource(Res.string.reminders_done_when),
                    date = done.done,
                    onChange = { onEvent(RemindersEvent.DoneDateChanged(it)) },
                    latest = today,
                    modifier = Modifier.fillMaxWidth()
                )
                DateField(
                    label = stringResource(Res.string.reminders_done_next),
                    date = done.next,
                    onChange = { onEvent(RemindersEvent.NextDateChanged(it)) },
                    onClear = if (done.allowsNoNext) ({ onEvent(RemindersEvent.NoNextSelected) }) else null,
                    supportingText = if (done.allowsNoNext && done.next == null) {
                        { Text(stringResource(Res.string.reminders_done_no_next)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (done.historyType != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = done.addToHistory,
                                role = Role.Checkbox,
                                onValueChange = { onEvent(RemindersEvent.AddToHistoryChanged(it)) }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = done.addToHistory, onCheckedChange = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.reminders_done_add_history), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(RemindersEvent.DoneConfirmed) }, enabled = done.canConfirm) {
                Text(stringResource(Res.string.reminders_done))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(RemindersEvent.DoneDismissed) }) { Text(stringResource(Res.string.cancel)) }
        }
    )
}

/** «12 / 40», a la derecha, debajo de un campo con límite. */
@Composable
private fun Counter(length: Int, max: Int) {
    Text("$length / $max", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
}
