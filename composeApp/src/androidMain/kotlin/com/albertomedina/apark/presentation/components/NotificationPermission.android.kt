package com.albertomedina.apark.presentation.components

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Desde Android 13 las notificaciones son un permiso que se pide (`POST_NOTIFICATIONS`); antes, solo
 * se pueden apagar en los ajustes. En los dos casos se mira si están activas, y se vuelve a mirar al
 * volver de los ajustes.
 */
@Composable
actual fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(notificationsEnabled(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = notificationsEnabled(context)
    }
    LifecycleResumeEffect(Unit) {
        granted = notificationsEnabled(context)
        onPauseOrDispose {}
    }
    return remember(granted) {
        object : NotificationPermission {
            override val granted: Boolean = granted
            override fun request() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}

private fun notificationsEnabled(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()
