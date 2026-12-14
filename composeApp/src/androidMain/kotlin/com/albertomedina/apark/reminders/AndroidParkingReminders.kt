package com.albertomedina.apark.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.albertomedina.apark.MainActivity
import com.albertomedina.apark.R
import com.albertomedina.apark.domain.model.ScheduledReminder
import com.albertomedina.apark.domain.reminders.ParkingReminders
import com.albertomedina.apark.domain.repository.ParkingReminderStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Los avisos del aparcamiento regulado en Android (spec 030), sobre `AlarmManager`.
 *
 * - **A la hora exacta** solo con «Alarmas y recordatorios» (`SCHEDULE_EXACT_ALARM`), que Android 14
 *   niega por defecto. Sin él, `setAndAllowWhileIdle`, que puede llegar tarde; la hoja lo dice.
 * - **Como alarma**: programada con `setAlarmClock`, y al llegar la hora suena desde
 *   [ParkingAlarmService], como la del Reloj. También necesita el permiso exacto. No se usa la app
 *   de Reloj porque no deja cancelar la alarma al volver a aparcar.
 */
class AndroidParkingReminders(private val context: Context) : ParkingReminders {

    override fun exactAvailable(): Boolean = exactAlarmsAllowed(context)

    override fun alarmSupported(): Boolean = true

    override fun fullScreenAvailable(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    override fun prepare(channelName: String, alarmChannelName: String) {
        ParkingNotifications.createChannels(context, channelName, alarmChannelName)
    }

    override suspend fun schedule(reminder: ScheduledReminder): Boolean =
        scheduleAt(
            context,
            ReminderPayload(reminder.vehicleId, reminder.title, reminder.text, reminder.asAlarm),
            reminder.triggerAt
        )

    override fun cancel(vehicleId: String) {
        val operation = reminderIntent(context, vehicleId, null)
        context.getSystemService(AlarmManager::class.java).cancel(operation)
        operation.cancel()
        NotificationManagerCompat.from(context).cancel(ParkingNotifications.notificationId(vehicleId))
        // Si está sonando, se calla: volver a aparcar la cancela aunque ya haya empezado.
        if (ParkingAlarmService.ringing.value?.vehicleId == vehicleId) ParkingAlarmService.stop(context)
    }
}

internal fun exactAlarmsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

/** Lo que viaja en el aviso: los textos van hechos, porque al llegar la hora no hay recursos de Compose. */
internal data class ReminderPayload(
    val vehicleId: String,
    val title: String,
    val text: String,
    val asAlarm: Boolean
) {
    fun into(intent: Intent): Intent = intent
        .putExtra(ParkingNotifications.EXTRA_VEHICLE_ID, vehicleId)
        .putExtra(EXTRA_TITLE, title)
        .putExtra(EXTRA_TEXT, text)
        .putExtra(EXTRA_AS_ALARM, asAlarm)

    companion object {
        fun from(intent: Intent): ReminderPayload? {
            val vehicleId = intent.getStringExtra(ParkingNotifications.EXTRA_VEHICLE_ID) ?: return null
            return ReminderPayload(
                vehicleId = vehicleId,
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                text = intent.getStringExtra(EXTRA_TEXT).orEmpty(),
                asAlarm = intent.getBooleanExtra(EXTRA_AS_ALARM, false)
            )
        }

        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"
        private const val EXTRA_AS_ALARM = "asAlarm"
    }
}

/** Programa [payload] para [triggerAt]. Devuelve si quedó como alarma. */
internal fun scheduleAt(context: Context, payload: ReminderPayload, triggerAt: Long): Boolean {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    val operation = reminderIntent(context, payload.vehicleId, payload)
    val exact = exactAlarmsAllowed(context)
    val asAlarm = payload.asAlarm && exact
    try {
        when {
            asAlarm -> alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAt, openVehicleIntent(context, payload.vehicleId)),
                operation
            )
            exact -> alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            else -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    } catch (e: SecurityException) {
        // El permiso exacto se puede retirar entre la comprobación y la llamada.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        return false
    }
    return asAlarm
}

/**
 * El aviso de un vehículo. Android identifica un `PendingIntent` por su acción y sus datos, no por los
 * extras: con el id en los datos, programar otra vez sustituye al anterior —también al pospuesto—, y
 * cancelar lo encuentra.
 */
private fun reminderIntent(context: Context, vehicleId: String, payload: ReminderPayload?): PendingIntent {
    val intent = Intent(context, ParkingReminderReceiver::class.java)
        .setAction(ParkingNotifications.ACTION_REMINDER)
        .setData("apark://parking/$vehicleId".toUri())
    payload?.into(intent)
    return PendingIntent.getBroadcast(
        context,
        ParkingNotifications.notificationId(vehicleId),
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

/**
 * Abre la app en el mapa, con el vehículo delante (`MainActivity` lo pasa a `PendingVehicleOpen`). Si
 * la alarma está sonando, `MainActivity` también la calla.
 */
internal fun openVehicleIntent(context: Context, vehicleId: String): PendingIntent =
    PendingIntent.getActivity(
        context,
        ParkingNotifications.notificationId(vehicleId),
        Intent(context, MainActivity::class.java)
            .putExtra(ParkingNotifications.EXTRA_VEHICLE_ID, vehicleId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

/**
 * Llega la hora: un aviso se publica como notificación, y una alarma arranca [ParkingAlarmService].
 * También recibe «Detener» y «Posponer» de la alarma.
 */
class ParkingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val payload = ReminderPayload.from(intent) ?: return
        when (intent.action) {
            ParkingNotifications.ACTION_STOP -> ParkingAlarmService.stop(context)
            ParkingNotifications.ACTION_SNOOZE -> {
                ParkingAlarmService.stop(context)
                scheduleAt(context, payload, System.currentTimeMillis() + ParkingAlarmService.SNOOZE_MILLIS)
            }
            else -> if (payload.asAlarm && canRing(context)) {
                try {
                    ContextCompat.startForegroundService(context, ParkingAlarmService.ringIntent(context, payload))
                } catch (_: IllegalStateException) {
                    // Android no deja arrancar el servicio (en Android 12+, `ForegroundServiceStartNotAllowedException`):
                    // se avisa al menos con la notificación.
                    ParkingNotifications.show(context, payload)
                }
            } else {
                ParkingNotifications.show(context, payload)
            }
        }
    }

    /**
     * Sonar solo si se puede parar: sin notificaciones no habría «Detener», y el servicio de alarmas
     * exige en Android 14 el permiso de alarmas exactas.
     */
    private fun canRing(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() && exactAlarmsAllowed(context)
}

/**
 * Android borra las alarmas al apagarse el móvil: al encenderse, vuelve a programar las que aún no han
 * llegado. Y si se concede o se retira «Alarmas y recordatorios», las reprograma con la precisión
 * nueva. Necesita que la app se haya abierto alguna vez, y algunos fabricantes (Xiaomi) pueden no
 * dejarla arrancar al encender. Una alarma pospuesta no se guarda, y no sobrevive a un reinicio.
 */
class ParkingRemindersBootReceiver : BroadcastReceiver(), KoinComponent {
    private val store: ParkingReminderStore by inject()
    private val reminders: ParkingReminders by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val now = System.currentTimeMillis()
                store.scheduled.first().values
                    .filter { it.triggerAt > now }
                    .forEach { reminders.schedule(it) }
            } finally {
                pending.finish()
            }
        }
    }
}

internal object ParkingNotifications {
    const val ACTION_REMINDER = "com.albertomedina.apark.PARKING_REMINDER"
    const val ACTION_STOP = "com.albertomedina.apark.PARKING_ALARM_STOP"
    const val ACTION_SNOOZE = "com.albertomedina.apark.PARKING_ALARM_SNOOZE"
    const val EXTRA_VEHICLE_ID = "vehicleId"
    private const val CHANNEL = "regulated_parking"

    /**
     * La alarma suena desde [ParkingAlarmService], así que su canal no tiene sonido. Es otro id que el
     * de la primera versión, que sonaba por el canal: el sonido de un canal no se puede cambiar una
     * vez creado, y en silencio el sistema lo callaba.
     */
    const val ALARM_CHANNEL = "regulated_parking_ringing"
    private const val OLD_ALARM_CHANNEL = "regulated_parking_alarm"

    fun notificationId(vehicleId: String): Int = vehicleId.hashCode()

    fun createChannels(context: Context, name: String, alarmName: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_HIGH)
        )
        manager.createNotificationChannel(
            NotificationChannel(ALARM_CHANNEL, alarmName, NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )
        manager.deleteNotificationChannel(OLD_ALARM_CHANNEL)
    }

    /** Si se borraron los datos de la app, los canales ya no existen: se crean con el nombre de la app. */
    fun ensureChannels(context: Context) {
        val appName = context.getString(R.string.app_name)
        createChannels(context, appName, appName)
    }

    /** El aviso normal, o la alarma cuando no puede sonar desde el servicio. */
    fun show(context: Context, payload: ReminderPayload) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_parking_timer)
            .setContentTitle(payload.title)
            .setContentText(payload.text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openVehicleIntent(context, payload.vehicleId))
            .build()
        try {
            manager.notify(notificationId(payload.vehicleId), notification)
        } catch (_: SecurityException) {
            // Sin permiso de notificaciones no hay nada que hacer: la hoja ya lo avisó.
        }
    }

    /** «Detener» o «Posponer», que van al receptor con lo necesario para volver a programarla. */
    fun alarmAction(context: Context, action: String, payload: ReminderPayload): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            notificationId(payload.vehicleId),
            payload.into(
                Intent(context, ParkingReminderReceiver::class.java)
                    .setAction(action)
                    .setData("apark://parking/${payload.vehicleId}".toUri())
            ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
}
