package com.albertomedina.apark.presentation.notifications

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.notifications_channel_due_dates
import apark.composeapp.generated.resources.notifications_channel_incidents
import apark.composeapp.generated.resources.notifications_channel_parking
import apark.composeapp.generated.resources.notifications_prompt_body
import apark.composeapp.generated.resources.notifications_prompt_enable
import apark.composeapp.generated.resources.notifications_prompt_later
import apark.composeapp.generated.resources.notifications_prompt_title
import com.albertomedina.apark.presentation.components.AparkDialog
import com.albertomedina.apark.presentation.components.rememberNotificationPermission
import com.albertomedina.apark.ui.theme.AparKTheme
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Lo de las notificaciones que vive en `TabShell` (spec 033): los canales de Android con su nombre, y
 * el diálogo que ofrece activarlas. Sale **una vez por móvil**, la primera vez que hay algún vehículo
 * —sin vehículos no hay de qué avisar— y si el permiso no está ya concedido. «Ahora no» no vuelve a
 * preguntar: queda la sección de *Cuenta*.
 */
@Composable
fun NotificationPrompt(
    hasVehicles: Boolean,
    viewModel: NotificationSettingsViewModel = koinViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.prepareChannels(
            getString(Res.string.notifications_channel_parking),
            getString(Res.string.notifications_channel_incidents),
            getString(Res.string.notifications_channel_due_dates)
        )
    }

    val asked by viewModel.asked.collectAsState()
    val permission = rememberNotificationPermission()
    var dismissed by remember { mutableStateOf(false) }
    if (asked != false || dismissed || !hasVehicles || permission.granted) return

    fun close() {
        dismissed = true
        viewModel.markAsked()
    }

    AparkDialog(
        onDismissRequest = ::close,
        title = stringResource(Res.string.notifications_prompt_title),
        confirmLabel = stringResource(Res.string.notifications_prompt_enable),
        onConfirm = {
            close()
            permission.request()
        },
        dismissLabel = stringResource(Res.string.notifications_prompt_later),
        text = {
            Text(
                stringResource(Res.string.notifications_prompt_body),
                style = AparKTheme.type.body,
                color = AparKTheme.colors.textSecondary
            )
        }
    )
}
