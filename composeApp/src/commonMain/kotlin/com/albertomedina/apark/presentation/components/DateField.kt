package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import apark.composeapp.generated.resources.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * Un campo con una fecha sin hora (spec 025): enseña el día escrito, y al tocarlo abre el calendario
 * de Material 3. No se escribe con el teclado: así no hay fechas mal escritas que validar.
 *
 * El calendario trabaja en milisegundos **UTC** a medianoche; la conversión se hace siempre en UTC
 * para que el día elegido no se mueva con el huso horario del móvil.
 *
 * @param onClear si no es `null`, el campo es opcional y lleva un botón para dejarlo vacío.
 * @param latest el último día que se puede elegir, o `null` sin límite: lo que ya pasó —una
 *   matriculación, cuándo se hizo algo— no puede ser mañana.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    onChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    latest: LocalDate? = null
) {
    var picking by remember { mutableStateOf(false) }
    val clearable = date != null && onClear != null

    // Un campo de solo lectura no avisa del toque en iOS —se queda con el foco y nada más—, así que lo
    // recoge una capa transparente encima. Deja libre el botón de quitar, a la derecha.
    Box(modifier) {
    OutlinedTextField(
        value = date?.let { dayText(it) } ?: "",
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        label = { Text(label) },
        shape = AparkFieldDefaults.shape,
        colors = AparkFieldDefaults.colors(),
        supportingText = supportingText,
        singleLine = true,
        trailingIcon = {
            if (date != null && onClear != null) {
                IconButton(onClick = onClear, enabled = enabled) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.date_clear))
                }
            } else {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    Box(
        Modifier
            .matchParentSize()
            .padding(end = if (clearable) 48.dp else 0.dp)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label) { picking = true }
    )
    }

    if (picking) {
        val latestMillis = latest?.toUtcMillis()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date?.toUtcMillis(),
            yearRange = DatePickerDefaults.YearRange.first..(latest?.year ?: DatePickerDefaults.YearRange.last),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = latestMillis == null || utcTimeMillis <= latestMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onChange(it.toUtcDay()) }
                        picking = false
                    },
                    enabled = state.selectedDateMillis != null
                ) { Text(stringResource(Res.string.date_pick_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(Res.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toUtcDay(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
