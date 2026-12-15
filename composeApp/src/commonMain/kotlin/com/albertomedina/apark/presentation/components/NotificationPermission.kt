package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable

/** El permiso de notificaciones de la app (spec 030). */
interface NotificationPermission {
    /** Si la app puede avisar. Se vuelve a mirar al volver de los ajustes. */
    val granted: Boolean

    /** Lo pide; si ya se negó y el sistema no deja volver a preguntar, no hace nada. */
    fun request()
}

@Composable
expect fun rememberNotificationPermission(): NotificationPermission
