package com.albertomedina.apark.presentation.notifications

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.notifications_disabled_action
import apark.composeapp.generated.resources.notifications_disabled_hint
import apark.composeapp.generated.resources.notifications_disabled_title
import apark.composeapp.generated.resources.notifications_due_dates
import apark.composeapp.generated.resources.notifications_due_dates_hint
import apark.composeapp.generated.resources.notifications_incident_opened
import apark.composeapp.generated.resources.notifications_incident_resolved
import apark.composeapp.generated.resources.notifications_parking
import apark.composeapp.generated.resources.notifications_parking_hint
import apark.composeapp.generated.resources.notifications_regulated
import apark.composeapp.generated.resources.notifications_regulated_hint
import apark.composeapp.generated.resources.notifications_title
import com.albertomedina.apark.domain.notifications.NotificationType
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonSize
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.AparkSwitch
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.rememberNotificationPermission
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.OpenAppSettingsHandler
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * «Notificaciones» en *Cuenta* (spec 033): un interruptor por tipo de aviso. Si el sistema no deja a la
 * app avisar, se dice, con el botón para activarlas, y los interruptores se ven pero no se tocan: no
 * harían nada.
 */
@Composable
fun ColumnScope.NotificationSettingsSection(viewModel: NotificationSettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val asked by viewModel.asked.collectAsState()
    val permission = rememberNotificationPermission()
    var requestedHere by remember { mutableStateOf(false) }
    var settingsTrigger by remember { mutableIntStateOf(0) }
    OpenAppSettingsHandler(settingsTrigger) {}

    SectionTitle(stringResource(Res.string.notifications_title), start = 4.dp)
    if (!permission.granted) {
        RowGroup {
            AparkRow(
                title = stringResource(Res.string.notifications_disabled_title),
                subtitle = stringResource(Res.string.notifications_disabled_hint),
                icon = Icons.Outlined.NotificationsOff,
                iconTint = AparKTheme.colors.warnText,
                iconBackground = AparKTheme.colors.warnBg
            )
            // El sistema pregunta una sola vez: si ya se preguntó, solo queda ir a los ajustes.
            AparkButton(
                text = stringResource(Res.string.notifications_disabled_action),
                modifier = Modifier.padding(bottom = 12.dp),
                variant = AparkButtonVariant.Tonal,
                size = AparkButtonSize.Small,
                fullWidth = true,
                onClick = {
                    if (asked == true || requestedHere) {
                        settingsTrigger++
                    } else {
                        requestedHere = true
                        viewModel.markAsked()
                        permission.request()
                    }
                }
            )
        }
        Spacer(Modifier.height(8.dp))
    }
    RowGroup {
        val types = NotificationType.entries
        types.forEachIndexed { index, type ->
            val (title, hint, icon) = type.presentation()
            AparkRow(
                title = stringResource(title),
                subtitle = hint?.let { stringResource(it) },
                icon = icon,
                divider = index < types.lastIndex,
                trailing = {
                    AparkSwitch(
                        checked = settings.isEnabled(type),
                        onCheckedChange = { viewModel.setEnabled(type, it) },
                        enabled = permission.granted
                    )
                }
            )
        }
    }
}

private fun NotificationType.presentation(): Triple<StringResource, StringResource?, ImageVector> = when (this) {
    NotificationType.PARKING -> Triple(Res.string.notifications_parking, Res.string.notifications_parking_hint, Icons.Outlined.LocalParking)
    NotificationType.REGULATED -> Triple(Res.string.notifications_regulated, Res.string.notifications_regulated_hint, Icons.Outlined.Timer)
    NotificationType.INCIDENT_OPENED -> Triple(Res.string.notifications_incident_opened, null, Icons.Outlined.ReportProblem)
    NotificationType.INCIDENT_RESOLVED -> Triple(Res.string.notifications_incident_resolved, null, Icons.Outlined.TaskAlt)
    NotificationType.DUE_DATES -> Triple(Res.string.notifications_due_dates, Res.string.notifications_due_dates_hint, Icons.Outlined.EventNote)
}
