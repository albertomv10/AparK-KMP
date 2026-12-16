package com.albertomedina.apark.presentation.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.daysLeft
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkChip
import com.albertomedina.apark.presentation.components.AparkChoiceChip
import com.albertomedina.apark.presentation.components.AparkDialog
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.AparkSwitch
import com.albertomedina.apark.presentation.components.ChipTone
import com.albertomedina.apark.presentation.components.DateField
import com.albertomedina.apark.presentation.components.DraftTextField
import com.albertomedina.apark.presentation.components.FieldCounter
import com.albertomedina.apark.presentation.components.FieldLabel
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.presentation.components.dueText
import com.albertomedina.apark.presentation.components.groupedNumber
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.SnackbarMessage
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * La sección «Vencimientos» del detalle (spec 025, con las filas del lienzo desde la 031): el título
 * con «Añadir», los del vehículo en un grupo —el más próximo primero, en el color de lo que falta—, y
 * el formulario y el diálogo de «Hecho».
 *
 * Tocar una fila la edita, y borrar está en esa hoja; «Hecho», al final de la fila.
 *
 * @param showSnackbar el aviso lo pinta el `Scaffold` del detalle, que es el que tiene el hueco.
 */
@Composable
fun ColumnScope.RemindersSection(
    vehicle: Vehicle,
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

    val today = state.today
    SectionTitle(stringResource(Res.string.reminders_title), start = 20.dp) {
        AparkLink(
            text = stringResource(Res.string.reminders_add_short),
            onClick = { onEvent(RemindersEvent.AddOpened) },
            icon = Icons.Outlined.Add,
            enabled = today != null
        )
    }
    if (state.loadFailed) {
        StatusText(stringResource(Res.string.reminders_load_error), AparKTheme.colors.danger)
    } else if (state.reminders.isEmpty()) {
        StatusText(stringResource(Res.string.reminders_none), AparKTheme.colors.textSecondary)
    } else {
        RowGroup(Modifier.padding(horizontal = 16.dp)) {
            state.reminders.forEachIndexed { index, reminder ->
                ReminderItem(
                    reminder = reminder,
                    daysLeft = today?.let { reminder.daysLeft(it) },
                    divider = index < state.reminders.lastIndex,
                    onDone = { onEvent(RemindersEvent.DoneRequested(reminder)) },
                    onEdit = { onEvent(RemindersEvent.EditOpened(reminder)) }
                )
            }
        }
    }

    state.form?.let { form -> ReminderSheet(form, state, vehicle.name, onEvent) }
    state.done?.let { done -> DoneDialog(done, state.today, onEvent) }
}

@Composable
private fun StatusText(text: String, color: Color) {
    Text(text, style = AparKTheme.type.bodyS, color = color, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
}

/**
 * Un vencimiento, como fila del lienzo: su icono, su nombre, cuándo vence y cuánto falta —en rojo si
 * ya venció y en ámbar si avisa, el icono también—, y debajo, más apagados, los kilómetros, la última
 * vez y la nota. «Hecho» al final.
 */
@Composable
private fun ReminderItem(
    reminder: Reminder,
    daysLeft: Int?,
    divider: Boolean,
    onDone: () -> Unit,
    onEdit: () -> Unit
) {
    val c = AparKTheme.colors
    val due = reminder.due
    val urgent = daysLeft != null && daysLeft <= Reminder.WARNING_DAYS
    val color = if (urgent) reminderColor(daysLeft) else c.textSecondary
    val whenText = due?.let { day -> daysLeft?.let { "${dayText(day)} · ${dueText(it)}" } ?: dayText(day) }
    val detail = listOfNotNull(
        reminder.dueKm?.let { stringResource(Res.string.reminders_km, groupedNumber(it)) },
        reminder.lastDone?.let { stringResource(Res.string.reminders_last_done, dayText(it)) },
        reminder.note.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
    AparkRow(
        title = reminder.displayName(),
        subtitle = whenText,
        subtitleColor = color,
        detail = detail.ifEmpty { null },
        icon = reminder.reminderKind.icon,
        iconTint = if (urgent) color else c.textPrimary,
        divider = divider,
        onClick = onEdit,
        trailing = { AparkLink(stringResource(Res.string.reminders_done), onClick = onDone) }
    )
}

/**
 * El formulario de un vencimiento (spec 025, en la hoja del lienzo desde la 031): el tipo —sin los
 * fijos que ya tiene—, su nombre si es «Otro», la fecha, los kilómetros si es la revisión, y la nota.
 * Al editar, el tipo no cambia, y abajo está «Borrar».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderSheet(form: ReminderForm, state: RemindersUiState, vehicleName: String, onEvent: (RemindersEvent) -> Unit) {
    val editing = form.editing
    AparkFormSheet(
        onDismissRequest = { onEvent(RemindersEvent.FormDismissed) },
        title = stringResource(if (editing == null) Res.string.reminders_form_add_title else Res.string.reminders_form_edit_title),
        subtitle = vehicleName
    ) { sheet ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel(stringResource(Res.string.reminders_form_kind))
            if (editing == null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val offered = ReminderKind.FIXED.filterNot { it in state.existingKinds } + ReminderKind.CUSTOM
                    offered.forEach { kind ->
                        AparkChoiceChip(
                            text = stringResource(kind.label),
                            selected = form.kind == kind,
                            onClick = { sheet.clearFocus(); onEvent(RemindersEvent.KindSelected(kind)) },
                            icon = kind.icon,
                            large = true
                        )
                    }
                }
                if (state.existingKinds.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.reminders_form_existing),
                        style = AparKTheme.type.caption,
                        color = AparKTheme.colors.textTertiary
                    )
                }
            } else {
                form.kind?.let { kind ->
                    AparkChip(stringResource(kind.label), tone = ChipTone.Selected, icon = kind.icon, large = true)
                }
            }
        }

        if (form.isCustom) {
            DraftTextField(
                initial = form.title,
                onValueChange = { onEvent(RemindersEvent.TitleChanged(it)) },
                maxLength = Reminder.TITLE_MAX_LENGTH,
                label = { Text(stringResource(Res.string.reminders_form_name)) },
                supportingText = { text -> FieldCounter(text.length, Reminder.TITLE_MAX_LENGTH) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = sheet.closeKeyboard,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val itvMissing = state.itvMissing
        DateField(
            label = stringResource(Res.string.reminders_form_date),
            date = form.dueDate,
            onChange = { sheet.clearFocus(); onEvent(RemindersEvent.DateChanged(it)) },
            supportingText = when {
                form.kind == ReminderKind.ITV && form.proposed -> {
                    { Text(stringResource(Res.string.reminders_itv_proposal)) }
                }
                form.kind == ReminderKind.ITV && editing == null && itvMissing != null -> {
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
                keyboardActions = sheet.closeKeyboard,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DraftTextField(
            initial = form.note,
            onValueChange = { onEvent(RemindersEvent.NoteChanged(it)) },
            maxLength = Reminder.NOTE_MAX_LENGTH,
            label = { Text(stringResource(Res.string.reminders_form_note)) },
            supportingText = { text -> FieldCounter(text.length, Reminder.NOTE_MAX_LENGTH) },
            minLines = 2,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = sheet.closeKeyboard,
            modifier = Modifier.fillMaxWidth()
        )

        // Cuándo empieza a avisar: lo que antes solo se sabía al verlo aparecer.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = AparKTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
            Text(
                stringResource(Res.string.reminders_form_pending_hint, Reminder.WARNING_DAYS),
                style = AparKTheme.type.bodyS,
                color = AparKTheme.colors.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AparkButton(
                text = stringResource(Res.string.save),
                onClick = { onEvent(RemindersEvent.FormConfirmed) },
                variant = AparkButtonVariant.Brand,
                enabled = form.canSubmit,
                fullWidth = true
            )
            if (editing != null) {
                AparkButton(
                    text = stringResource(Res.string.reminders_delete),
                    onClick = {
                        onEvent(RemindersEvent.FormDismissed)
                        onEvent(RemindersEvent.DeleteRequested(editing))
                    },
                    variant = AparkButtonVariant.GhostDanger,
                    fullWidth = true
                )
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
    AparkDialog(
        onDismissRequest = { onEvent(RemindersEvent.DoneDismissed) },
        title = stringResource(Res.string.reminders_done_title),
        confirmLabel = stringResource(Res.string.reminders_done),
        onConfirm = { onEvent(RemindersEvent.DoneConfirmed) },
        dismissLabel = stringResource(Res.string.cancel),
        confirmEnabled = done.canConfirm,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(done.reminder.displayName(), style = AparKTheme.type.bodyStrong, color = AparKTheme.colors.textPrimary)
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
                                role = Role.Switch,
                                onValueChange = { onEvent(RemindersEvent.AddToHistoryChanged(it)) }
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(Res.string.reminders_done_add_history),
                            style = AparKTheme.type.body,
                            color = AparKTheme.colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        AparkSwitch(checked = done.addToHistory, onCheckedChange = null)
                    }
                }
            }
        }
    )
}
