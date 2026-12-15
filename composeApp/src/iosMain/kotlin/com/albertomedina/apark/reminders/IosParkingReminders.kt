package com.albertomedina.apark.reminders

import com.albertomedina.apark.domain.model.ScheduledReminder
import com.albertomedina.apark.domain.reminders.ParkingReminders
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/**
 * Lo pone Swift al arrancar (`ParkingAlarms.swift`): AlarmKit solo se puede usar desde Swift, y solo
 * existe desde iOS 26. Hasta entonces, o en un iOS anterior, no hay alarma y se avisa con una
 * notificación.
 */
var iosAlarmAvailable: () -> Boolean = { false }

/** Programa la alarma de un vehículo a esa hora (segundos desde 1970) y dice si lo consiguió. */
var iosAlarmSchedule: (vehicleId: String, title: String, atEpochSeconds: Double, done: (Boolean) -> Unit) -> Unit =
    { _, _, _, done -> done(false) }

var iosAlarmCancel: (vehicleId: String) -> Unit = {}

/**
 * Los avisos del aparcamiento regulado en iOS (spec 030): una notificación local con
 * `UNUserNotificationCenter`, que llega con la app cerrada; o, desde iOS 26 y con «Como alarma», una
 * alarma de AlarmKit, que suena aunque el móvil esté en silencio o con un modo de concentración.
 */
class IosParkingReminders : ParkingReminders {

    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override fun exactAvailable(): Boolean = true

    override fun alarmSupported(): Boolean = iosAlarmAvailable()

    override suspend fun schedule(reminder: ScheduledReminder): Boolean {
        cancel(reminder.vehicleId)
        if (reminder.asAlarm && alarmSupported()) {
            val scheduled = suspendCancellableCoroutine { continuation ->
                iosAlarmSchedule(
                    reminder.vehicleId,
                    "${reminder.title}: ${reminder.text}",
                    reminder.triggerAt / 1000.0
                ) { ok -> if (continuation.isActive) continuation.resume(ok) }
            }
            if (scheduled) return true
            // Sin permiso de alarmas, una notificación: mejor eso que nada.
        }
        scheduleNotification(reminder)
        return false
    }

    /**
     * iOS descarta un aviso que se programa antes de tener permiso. Si es la primera vez, el diálogo
     * sale al pulsar «Guardar», a la vez que esto: así que se pregunta antes, y se espera la respuesta.
     * Con el permiso ya decidido, contesta al momento sin preguntar nada.
     */
    private suspend fun awaitAuthorization(): Boolean = suspendCancellableCoroutine { continuation ->
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            if (continuation.isActive) continuation.resume(granted)
        }
    }

    private suspend fun scheduleNotification(reminder: ScheduledReminder) {
        if (!awaitAuthorization()) return
        val content = UNMutableNotificationContent().apply {
            setTitle(reminder.title)
            setBody(reminder.text)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf<Any?, Any?>(VEHICLE_ID_KEY to reminder.vehicleId))
        }
        val seconds = (reminder.triggerAt / 1000.0 - NSDate().timeIntervalSince1970).coerceAtLeast(1.0)
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
        val request = UNNotificationRequest.requestWithIdentifier(identifier(reminder.vehicleId), content, trigger)
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    override fun cancel(vehicleId: String) {
        val ids = listOf(identifier(vehicleId))
        center.removePendingNotificationRequestsWithIdentifiers(ids)
        center.removeDeliveredNotificationsWithIdentifiers(ids)
        iosAlarmCancel(vehicleId)
    }

    private fun identifier(vehicleId: String) = "parking-$vehicleId"

    private companion object {
        /** El delegado de Swift lo lee al tocar la notificación para abrir el vehículo. */
        const val VEHICLE_ID_KEY = "vehicleId"
    }
}
