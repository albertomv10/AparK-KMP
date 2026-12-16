package com.albertomedina.apark.presentation.regulated

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.cancel
import apark.composeapp.generated.resources.regulated_alarm_needs_exact
import apark.composeapp.generated.resources.regulated_allow
import apark.composeapp.generated.resources.regulated_as_alarm
import apark.composeapp.generated.resources.regulated_as_alarm_hint
import apark.composeapp.generated.resources.regulated_choose_end
import apark.composeapp.generated.resources.regulated_end_time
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
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkChip
import com.albertomedina.apark.presentation.components.AparkChoiceChip
import com.albertomedina.apark.presentation.components.AparkFormSheet
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.presentation.components.AparkSwitch
import com.albertomedina.apark.presentation.components.ChipTone
import com.albertomedina.apark.presentation.components.FieldLabel
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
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

    AparkFormSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.regulated_title),
        subtitle = vehicle.name
    ) {
        val c = AparKTheme.colors
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RegulatedParking.shortcuts.forEach { duration ->
                AparkChoiceChip(
                    text = shortcutLabel(duration),
                    selected = false,
                    onClick = { viewModel.onEvent(RegulatedEvent.ShortcutChosen(duration)) },
                    large = true
                )
            }
        }

        // La hora a la que termina, en grande, con «Elegir hora» para el reloj.
        val until = state.until
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AparkRadius.card))
                .background(c.bgSubtle)
                .clickable(role = Role.Button) { pickingTime = true }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(Icons.Outlined.Timer, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.regulated_ends), style = AparKTheme.type.label, color = c.textSecondary)
                Text(
                    until?.let { endText(it, now, timeZone) }?.replaceFirstChar { it.uppercase() }
                        ?: stringResource(Res.string.regulated_choose_end),
                    style = AparKTheme.type.titleM,
                    color = c.textPrimary
                )
            }
            Text(stringResource(Res.string.regulated_pick_time), style = AparKTheme.type.label, color = c.brand)
        }

        if (until != null && until > now) {
            val options = reminderOptions(until, now)
            if (options.isEmpty()) {
                Text(stringResource(Res.string.regulated_too_late), style = AparKTheme.type.bodyS, color = c.textSecondary)
            } else {
                val chosen = state.effectiveMinutes(now)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel(stringResource(Res.string.regulated_remind))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RegulatedParking.reminderMinutes.forEach { minutes ->
                            AparkChoiceChip(
                                text = stringResource(Res.string.regulated_minutes_before, minutes),
                                selected = chosen == minutes,
                                enabled = minutes in options,
                                onClick = { viewModel.onEvent(RegulatedEvent.MinutesChosen(minutes)) }
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.alarmSupported()) {
            val on = state.asAlarm && exact
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = on,
                        enabled = exact,
                        role = Role.Switch,
                        onValueChange = { viewModel.onEvent(RegulatedEvent.AlarmToggled(it)) }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(AparkRadius.sm)).background(c.bgSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(Res.string.regulated_as_alarm), style = AparKTheme.type.bodyStrong, color = c.textPrimary)
                    Text(
                        stringResource(if (exact) Res.string.regulated_as_alarm_hint else Res.string.regulated_alarm_needs_exact),
                        style = AparKTheme.type.bodyS,
                        color = c.textSecondary
                    )
                }
                AparkSwitch(checked = on, onCheckedChange = null, enabled = exact)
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

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AparkButton(
                text = stringResource(Res.string.save),
                onClick = {
                    // La primera vez, se pide el permiso al guardar; la hora se guarda igual.
                    if (!permission.granted && !askedPermission) permission.request()
                    viewModel.onEvent(RegulatedEvent.Saved)
                    onDismiss()
                },
                variant = AparkButtonVariant.Brand,
                enabled = until != null && until > now,
                fullWidth = true
            )
            if (state.existingUntil != null) {
                AparkButton(
                    text = stringResource(Res.string.regulated_remove),
                    onClick = {
                        viewModel.onEvent(RegulatedEvent.Removed)
                        onDismiss()
                    },
                    variant = AparkButtonVariant.GhostDanger,
                    fullWidth = true
                )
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

/** Un permiso que falta, en el ámbar del aviso, con lo que hay que hacer. */
@Composable
private fun Note(text: String, action: String, onAction: () -> Unit) {
    val c = AparKTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AparkRadius.card))
            .background(c.warnBg)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Text(text, style = AparKTheme.type.bodyS, color = c.warnText)
        AparkLink(action, onClick = onAction, modifier = Modifier.align(Alignment.End))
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
 * Lo de la tarjeta del mapa (spec 030, con el chip del lienzo desde la 031): sin hora, un chip con
 * borde, «Hora de fin»; con ella, «Hasta las 9:00», y en rojo si ya terminó.
 *
 * [compact], cuando no cabe (letra grande): el reloj con la hora sola, «9:00», en el mismo color; sin
 * hora, el reloj solo. El lector de pantalla dice siempre la frase entera.
 */
@Composable
fun RegulatedChip(regulatedUntil: Long?, onClick: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    val now by rememberNow()
    val status = regulatedStatus(regulatedUntil, now, TimeZone.currentSystemDefault())
    val full = status?.let { regulatedLongText(it) } ?: stringResource(Res.string.regulated_end_time)
    AparkChip(
        text = if (compact) status?.let { clockText(it.time) } ?: "" else full,
        modifier = modifier.semantics { contentDescription = full },
        tone = when (status) {
            null -> ChipTone.Outline
            is RegulatedStatus.Ended -> ChipTone.Danger
            is RegulatedStatus.Until -> ChipTone.Neutral
        },
        icon = Icons.Outlined.Timer,
        onClick = onClick
    )
}
