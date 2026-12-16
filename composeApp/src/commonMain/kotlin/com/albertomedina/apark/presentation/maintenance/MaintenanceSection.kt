package com.albertomedina.apark.presentation.maintenance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkChoiceChip
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.DateField
import com.albertomedina.apark.presentation.components.DraftTextField
import com.albertomedina.apark.presentation.components.FieldCounter
import com.albertomedina.apark.presentation.components.FieldLabel
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.Tile
import com.albertomedina.apark.presentation.components.TileRow
import com.albertomedina.apark.presentation.components.Who
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.presentation.components.euroInput
import com.albertomedina.apark.presentation.components.euroText
import com.albertomedina.apark.presentation.components.groupedNumber
import com.albertomedina.apark.presentation.components.whoIs
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.SnackbarMessage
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
    vehicleName: String,
    names: Map<String, String>,
    currentUserId: String?
) {
    state.viewing?.let { record -> RecordSheet(record, vehicleName, whoIs(record.createdBy, currentUserId, names), onEvent) }
    state.form?.let { form -> MaintenanceFormSheet(form, state, vehicleName, onEvent) }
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
@Composable
private fun RecordSheet(record: MaintenanceRecord, vehicleName: String, author: Who, onEvent: (MaintenanceEvent) -> Unit) {
    val c = AparKTheme.colors
    val costText = record.costCents?.let { euroInput(it) } ?: ""
    AparkFormSheet(
        onDismissRequest = { onEvent(MaintenanceEvent.ViewDismissed) },
        title = record.displayName(),
        subtitle = vehicleName
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(record.summary(), style = AparKTheme.type.bodyStrong, color = c.textPrimary)
            if (record.workshop.isNotBlank()) {
                Text(record.workshop, style = AparKTheme.type.body, color = c.textPrimary)
            }
            if (record.note.isNotBlank()) {
                Text(record.note, style = AparKTheme.type.body, color = c.textSecondary)
            }
            when (author) {
                Who.You -> Byline(stringResource(Res.string.maintenance_by_you))
                is Who.Named -> Byline(stringResource(Res.string.maintenance_by, author.name))
                Who.Unknown -> Unit
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AparkButton(
                text = stringResource(Res.string.reminders_edit),
                onClick = { onEvent(MaintenanceEvent.EditOpened(record, costText)) },
                variant = AparkButtonVariant.Tonal,
                icon = Icons.Outlined.Edit,
                fullWidth = true
            )
            AparkButton(
                text = stringResource(Res.string.reminders_delete),
                onClick = { onEvent(MaintenanceEvent.DeleteRequested(record)) },
                variant = AparkButtonVariant.GhostDanger,
                fullWidth = true
            )
        }
    }
}

@Composable
private fun Byline(text: String) {
    Text(text, style = AparKTheme.type.caption, color = AparKTheme.colors.textSecondary)
}

/**
 * El formulario de una intervención (spec 027, en la hoja del lienzo desde la 031): el tipo, su nombre
 * si es «Otro», la fecha —hoy por defecto, y nunca futura—, los kilómetros, el coste, el taller y la
 * nota.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceFormSheet(form: MaintenanceForm, state: MaintenanceUiState, vehicleName: String, onEvent: (MaintenanceEvent) -> Unit) {
    AparkFormSheet(
        onDismissRequest = { onEvent(MaintenanceEvent.FormDismissed) },
        title = stringResource(if (form.editing == null) Res.string.maintenance_form_add_title else Res.string.maintenance_form_edit_title),
        subtitle = vehicleName
    ) { sheet ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldLabel(stringResource(Res.string.maintenance_form_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaintenanceType.entries.forEach { type ->
                    AparkChoiceChip(
                        text = stringResource(type.label),
                        selected = form.type == type,
                        onClick = { sheet.clearFocus(); onEvent(MaintenanceEvent.TypeSelected(type)) }
                    )
                }
            }
        }

        if (form.isCustom) {
            DraftTextField(
                initial = form.title,
                onValueChange = { onEvent(MaintenanceEvent.TitleChanged(it)) },
                maxLength = MaintenanceRecord.TITLE_MAX_LENGTH,
                label = { Text(stringResource(Res.string.reminders_form_name)) },
                supportingText = { text -> FieldCounter(text.length, MaintenanceRecord.TITLE_MAX_LENGTH) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = sheet.closeKeyboard,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DateField(
            label = stringResource(Res.string.reminders_form_date),
            date = form.date,
            onChange = { sheet.clearFocus(); onEvent(MaintenanceEvent.DateChanged(it)) },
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
            keyboardActions = sheet.next,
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
            keyboardActions = sheet.next,
            modifier = Modifier.fillMaxWidth()
        )

        DraftTextField(
            initial = form.workshop,
            onValueChange = { onEvent(MaintenanceEvent.WorkshopChanged(it)) },
            maxLength = MaintenanceRecord.WORKSHOP_MAX_LENGTH,
            label = { Text(stringResource(Res.string.maintenance_form_workshop)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
            keyboardActions = sheet.next,
            modifier = Modifier.fillMaxWidth()
        )

        DraftTextField(
            initial = form.note,
            onValueChange = { onEvent(MaintenanceEvent.NoteChanged(it)) },
            maxLength = MaintenanceRecord.NOTE_MAX_LENGTH,
            label = { Text(stringResource(Res.string.reminders_form_note)) },
            supportingText = { text -> FieldCounter(text.length, MaintenanceRecord.NOTE_MAX_LENGTH) },
            minLines = 2,
            maxLines = 5,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = sheet.closeKeyboard,
            modifier = Modifier.fillMaxWidth()
        )

        AparkButton(
            text = stringResource(Res.string.save),
            onClick = { onEvent(MaintenanceEvent.FormConfirmed) },
            variant = AparkButtonVariant.Brand,
            enabled = form.canSubmit,
            fullWidth = true
        )
    }
}
