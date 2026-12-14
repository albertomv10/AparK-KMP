package com.albertomedina.apark.presentation.regulated

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.cancel
import apark.composeapp.generated.resources.regulated_alarm_needs_exact
import apark.composeapp.generated.resources.regulated_allow
import apark.composeapp.generated.resources.regulated_as_alarm
import apark.composeapp.generated.resources.regulated_as_alarm_hint
import apark.composeapp.generated.resources.regulated_choose_end
import apark.composeapp.generated.resources.regulated_ended_today
import apark.composeapp.generated.resources.regulated_ended_yesterday
import apark.composeapp.generated.resources.regulated_ends
import apark.composeapp.generated.resources.regulated_full_screen
import apark.composeapp.generated.resources.regulated_inexact
import apark.composeapp.generated.resources.regulated_minutes_before
import apark.composeapp.generated.resources.regulated_none
import apark.composeapp.generated.resources.regulated_notifications_off
import apark.composeapp.generated.resources.regulated_open_settings
import apark.composeapp.generated.resources.regulated_pick_time
import apark.composeapp.generated.resources.regulated_plus_hours
import apark.composeapp.generated.resources.regulated_plus_minutes
import apark.composeapp.generated.resources.regulated_remind
import apark.composeapp.generated.resources.regulated_remove
import apark.composeapp.generated.resources.regulated_set_end
import apark.composeapp.generated.resources.regulated_title
import apark.composeapp.generated.resources.regulated_today_at
import apark.composeapp.generated.resources.regulated_tomorrow_at
import apark.composeapp.generated.resources.regulated_too_late
import apark.composeapp.generated.resources.regulated_until_today
import apark.composeapp.generated.resources.regulated_until_tomorrow
import apark.composeapp.generated.resources.save
import com.albertomedina.apark.domain.model.RegulatedParking
import com.albertomedina.apark.domain.model.RegulatedStatus
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.regulatedStatus
import com.albertomedina.apark.domain.model.reminderOptions
import com.albertomedina.apark.domain.reminders.openExactAlarmSettings
import com.albertomedina.apark.domain.reminders.openFullScreenSettings
import com.albertomedina.apark.presentation.components.rememberNotificationPermission
import com.albertomedina.apark.utils.OpenAppSettingsHandler
import com.albertomedina.apark.utils.nowFlow
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** La hora de ahora, al minuto: «Hasta las 9:00» pasa sola a «Terminó a las 9:00». */
@Composable
fun rememberNow(): State<Instant> = remember { nowFlow() }.collectAsState(Clock.System.now())

/**
 * La hoja del aparcamiento regulado (spec 030): la hora a la que termina, cuánto antes avisar y si
 * suena como alarma. Se abre desde la tarjeta del mapa y desde «Dónde está», con el vehículo aparcado.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegulatedParkingSheet(
    vehicle: Vehicle,
    onDismiss: () -> Unit,
    viewModel: RegulatedParkingViewModel = koinViewModel(key = "regulated-${vehicle.id}")
) {
    LaunchedEffect(vehicle.id) {
        viewModel.onEvent(RegulatedEvent.Started(vehicle.id, vehicle.name, vehicle.lastLocation?.regulatedUntil))
    }
    val state by viewModel.uiState.collectAsState()
    val now by rememberNow()
    val timeZone = TimeZone.currentSystemDefault()

    val permission = rememberNotificationPermission()
    var askedPermission by remember { mutableStateOf(false) }
    var settingsTrigger by remember { mutableIntStateOf(0) }
    OpenAppSettingsHandler(settingsTrigger) {}

    // «Alarmas y recordatorios» se concede en los ajustes: se vuelve a mirar al volver de ellos.
    // Lo mismo la pantalla completa de la alarma, en Android 14+.
    var exact by remember { mutableStateOf(viewModel.exactAvailable()) }
    var fullScreen by remember { mutableStateOf(viewModel.fullScreenAvailable()) }
    LifecycleResumeEffect(Unit) {
        exact = viewModel.exactAvailable()
        fullScreen = viewModel.fullScreenAvailable()
        onPauseOrDispose {}
    }
    var pickingTime by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(stringResource(Res.string.regulated_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    vehicle.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RegulatedParking.shortcuts.forEach { duration ->
                    AssistChip(
                        onClick = { viewModel.onEvent(RegulatedEvent.ShortcutChosen(duration)) },
                        label = { Text(shortcutLabel(duration)) }
                    )
                }
            }

            val until = state.until
            OutlinedCard(onClick = { pickingTime = true }, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    leadingContent = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                    overlineContent = { Text(stringResource(Res.string.regulated_ends)) },
                    headlineContent = {
                        Text(
                            until?.let { endText(it, now, timeZone) }
                                ?: stringResource(Res.string.regulated_choose_end)
                        )
                    },
                    trailingContent = { Text(stringResource(Res.string.regulated_pick_time), color = MaterialTheme.colorScheme.primary) }
                )
            }

            if (until != null && until > now) {
                val options = reminderOptions(until, now)
                if (options.isEmpty()) {
                    Text(stringResource(Res.string.regulated_too_late), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(stringResource(Res.string.regulated_remind), style = MaterialTheme.typography.titleSmall)
                    val chosen = state.effectiveMinutes(now)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RegulatedParking.reminderMinutes.forEach { minutes ->
                            FilterChip(
                                selected = chosen == minutes,
                                enabled = minutes in options,
                                onClick = { viewModel.onEvent(RegulatedEvent.MinutesChosen(minutes)) },
                                label = { Text(stringResource(Res.string.regulated_minutes_before, minutes)) }
                            )
                        }
                    }
                }
            }

            if (viewModel.alarmSupported()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = state.asAlarm && exact,
                            enabled = exact,
                            role = Role.Checkbox,
                            onValueChange = { viewModel.onEvent(RegulatedEvent.AlarmToggled(it)) }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = state.asAlarm && exact, onCheckedChange = null, enabled = exact)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(stringResource(Res.string.regulated_as_alarm), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(if (exact) Res.string.regulated_as_alarm_hint else Res.string.regulated_alarm_needs_exact),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!permission.granted) {
                Note(
                    text = stringResource(Res.string.regulated_notifications_off),
                    action = stringResource(if (askedPermission) Res.string.regulated_open_settings else Res.string.regulated_allow),
                    onAction = {
                        if (askedPermission) settingsTrigger++ else {
                            askedPermission = true
                            permission.request()
                        }
                    }
                )
            }
            if (viewModel.alarmSupported() && state.asAlarm && exact && !fullScreen) {
                Note(
                    text = stringResource(Res.string.regulated_full_screen),
                    action = stringResource(Res.string.regulated_allow),
                    onAction = ::openFullScreenSettings
                )
            }
            if (!exact) {
                Note(
                    text = stringResource(Res.string.regulated_inexact),
                    action = stringResource(Res.string.regulated_allow),
                    onAction = ::openExactAlarmSettings
                )
            }

            Button(
                onClick = {
                    // La primera vez, se pide el permiso al guardar; la hora se guarda igual.
                    if (!permission.granted && !askedPermission) permission.request()
                    viewModel.onEvent(RegulatedEvent.Saved)
                    onDismiss()
                },
                enabled = until != null && until > now,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(Res.string.save)) }

            if (state.existingUntil != null) {
                TextButton(
                    onClick = {
                        viewModel.onEvent(RegulatedEvent.Removed)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(Res.string.regulated_remove), color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (pickingTime) {
        val initial = (state.until ?: now).toLocalDateTime(timeZone)
        val pickerState = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onEvent(RegulatedEvent.TimePicked(LocalTime(pickerState.hour, pickerState.minute)))
                    pickingTime = false
                }) { Text(stringResource(Res.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text(stringResource(Res.string.cancel)) }
            },
            text = { TimePicker(state = pickerState) }
        )
    }
}

@Composable
private fun Note(text: String, action: String, onAction: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAction, modifier = Modifier.align(Alignment.End)) { Text(action) }
        }
    }
}

@Composable
private fun shortcutLabel(duration: Duration): String =
    if (duration.inWholeMinutes < 60) stringResource(Res.string.regulated_plus_minutes, duration.inWholeMinutes.toInt())
    else stringResource(Res.string.regulated_plus_hours, duration.inWholeHours.toInt())

/** «hoy a las 9:00» o «mañana a las 9:00», en la hoja. */
@Composable
private fun endText(until: Instant, now: Instant, timeZone: TimeZone): String {
    val status = regulatedStatus(until.toEpochMilliseconds(), now, timeZone) ?: return ""
    val time = clockText(status.time)
    return stringResource(if (status.dayOffset >= 1) Res.string.regulated_tomorrow_at else Res.string.regulated_today_at, time)
}

/** «Hasta las 9:00», «Hasta mañana a las 9:00», «Terminó a las 9:00», «Terminó ayer a las 9:00». */
@Composable
fun regulatedLongText(status: RegulatedStatus): String {
    val time = clockText(status.time)
    return when (status) {
        is RegulatedStatus.Until -> stringResource(
            if (status.dayOffset >= 1) Res.string.regulated_until_tomorrow else Res.string.regulated_until_today, time
        )
        is RegulatedStatus.Ended -> stringResource(
            if (status.dayOffset <= -1) Res.string.regulated_ended_yesterday else Res.string.regulated_ended_today, time
        )
    }
}

/**
 * Lo de la tarjeta del mapa (spec 030): sin hora, un botón con un temporizador; con ella, una píldora
 * con la hora, en rojo si ya terminó. Solo la hora, para ocupar poco: «mañana» y la frase entera los
 * anuncia el lector de pantalla, y están en el detalle. Mide 24 dp, lo que los iconos de incidencias
 * de su misma fila, así que la tarjeta no crece; por eso no reserva los 48 dp de objetivo táctil.
 */
@Composable
fun RegulatedChip(regulatedUntil: Long?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val now by rememberNow()
    val status = regulatedStatus(regulatedUntil, now, TimeZone.currentSystemDefault())
    val ended = status is RegulatedStatus.Ended
    val description = status?.let { regulatedLongText(it) } ?: stringResource(Res.string.regulated_set_end)
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = when {
                ended -> MaterialTheme.colorScheme.errorContainer
                status != null -> MaterialTheme.colorScheme.secondaryContainer
                else -> Color.Transparent
            },
            contentColor = when {
                ended -> MaterialTheme.colorScheme.onErrorContainer
                status != null -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = modifier.height(24.dp)
        ) {
            Row(
                Modifier.padding(horizontal = if (status == null) 0.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Timer,
                    contentDescription = description,
                    modifier = Modifier.size(if (status == null) 22.dp else 16.dp)
                )
                if (status != null) {
                    Spacer(Modifier.width(4.dp))
                    Text(clockText(status.time), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

/** La fila de «Dónde está» en el detalle (spec 030), al estilo de la de la ubicación predeterminada. */
@Composable
fun RegulatedRow(regulatedUntil: Long?, onClick: () -> Unit) {
    val now by rememberNow()
    val status = regulatedStatus(regulatedUntil, now, TimeZone.currentSystemDefault())
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
        leadingContent = { Icon(Icons.Outlined.Timer, contentDescription = null) },
        headlineContent = { Text(stringResource(Res.string.regulated_title)) },
        supportingContent = {
            Text(
                status?.let { regulatedLongText(it) } ?: stringResource(Res.string.regulated_none),
                color = when (status) {
                    null -> MaterialTheme.colorScheme.primary
                    is RegulatedStatus.Ended -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
    )
}
