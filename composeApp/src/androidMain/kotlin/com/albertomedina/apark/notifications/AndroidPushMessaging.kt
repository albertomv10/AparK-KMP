package com.albertomedina.apark.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.albertomedina.apark.MainActivity
import com.albertomedina.apark.R
import com.albertomedina.apark.domain.notifications.PushMessaging
import com.albertomedina.apark.domain.notifications.appLanguageOf
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

/** Las notificaciones push en Android (spec 033), con el SDK nativo de Firebase Messaging. */
class AndroidPushMessaging(private val context: Context) : PushMessaging {

    override val platform: String = "android"

    override suspend fun token(): String? = FirebaseMessaging.getInstance().token.await()

    override val tokenChanges: Flow<String> = PushTokenEvents.tokens

    override fun language(): String = appLanguageOf(Locale.getDefault().language)

    override fun prepare(parking: String, incidents: String, dueDates: String) {
        PushChannels.create(context, parking, incidents, dueDates)
    }
}

/** Los tokens nuevos que da FCM, del servicio a quien escuche: `SessionViewModel`, si hay sesión. */
internal object PushTokenEvents {
    private val _tokens = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val tokens = _tokens.asSharedFlow()
    fun emit(token: String) {
        _tokens.tryEmit(token)
    }
}

/**
 * Los tres canales de los avisos, con los mismos ids que pone el servidor (`ANDROID_CHANNEL` en
 * `functions/src/notifications.ts`). Separados, para que cada uno pueda silenciar desde los ajustes del
 * sistema los que no quiera sin perder los demás.
 */
internal object PushChannels {
    const val PARKING = "parking"

    /**
     * El primer canal de aparcar, de importancia por defecto: entraba en la bandeja sin banner y no se
     * veía. Android no deja subir la importancia de un canal que ya existe, así que se borra y se usa otro.
     */
    private const val OLD_PARKING = "parking_events"
    const val INCIDENTS = "incidents"
    const val DUE_DATES = "due_dates"

    fun create(context: Context, parking: String, incidents: String, dueDates: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(PARKING, parking, NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(INCIDENTS, incidents, NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(DUE_DATES, dueDates, NotificationManager.IMPORTANCE_HIGH)
            )
        )
        manager.deleteNotificationChannel(OLD_PARKING)
    }

    /** Si aún no existen —la app no se ha abierto desde que se borraron sus datos—, con el nombre de la app. */
    fun ensure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(PARKING) != null) return
        val name = context.getString(R.string.app_name)
        create(context, name, name, name)
    }
}

/**
 * Recibe los tokens nuevos y, **con la app en primer plano**, los avisos: entonces Android no los
 * pinta solo, y hay que hacerlo aquí. Con la app en segundo plano o cerrada los pinta el sistema con lo
 * que manda el servidor, y al tocarlos `MainActivity` recibe `vehicleId` y `target` como extras.
 */
class AparkMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        PushTokenEvents.emit(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        val vehicleId = message.data["vehicleId"] ?: return
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        PushChannels.ensure(this)

        val channel = notification.channelId ?: PushChannels.PARKING
        val tag = notification.tag
        val intent = PendingIntent.getActivity(
            this,
            (tag ?: vehicleId).hashCode(),
            Intent(this, MainActivity::class.java)
                .putExtra("vehicleId", vehicleId)
                .putExtra("target", message.data["target"])
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val built = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_stat_apark)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
            .setAutoCancel(true)
            .setContentIntent(intent)
            .build()
        try {
            // La misma etiqueta sustituye a la anterior: un aparcamiento nuevo, al del mismo vehículo.
            NotificationManagerCompat.from(this).notify(tag, 0, built)
        } catch (_: SecurityException) {
            // Sin permiso de notificaciones: no se avisa, como haría el sistema.
        }
    }
}
