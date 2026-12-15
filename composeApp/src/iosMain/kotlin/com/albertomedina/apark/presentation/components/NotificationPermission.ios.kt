package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * El permiso de notificaciones en iOS. Se pide una sola vez: si se niega, solo se puede cambiar en
 * Ajustes, y se vuelve a mirar al volver a la app. Hasta saberlo, cuenta como concedido, para no
 * enseñar un aviso de permisos que luego desaparece.
 */
@Composable
actual fun rememberNotificationPermission(): NotificationPermission {
    var granted by remember { mutableStateOf(true) }
    val refresh = remember {
        {
            UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
                val status = settings?.authorizationStatus
                val allowed = status == UNAuthorizationStatusAuthorized ||
                    status == UNAuthorizationStatusProvisional ||
                    status == UNAuthorizationStatusEphemeral
                dispatch_async(dispatch_get_main_queue()) { granted = allowed }
            }
        }
    }
    DisposableEffect(Unit) {
        refresh()
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationDidBecomeActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ -> refresh() }
        onDispose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }
    return remember(granted) {
        object : NotificationPermission {
            override val granted: Boolean = granted
            override fun request() {
                UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
                    UNAuthorizationOptionAlert or UNAuthorizationOptionSound
                ) { _, _ -> refresh() }
            }
        }
    }
}
