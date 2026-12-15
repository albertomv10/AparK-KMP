package com.albertomedina.apark.reminders

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.albertomedina.apark.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * La alarma del aparcamiento regulado en Android (spec 030), como la del Reloj.
 *
 * - **Suena desde aquí**, con `USAGE_ALARM`, y no desde el canal de la notificación: el sonido de un
 *   canal lo reproduce el sistema como sonido de notificación, y HyperOS lo calla en silencio aunque
 *   sea de alarma. El volumen es el de las alarmas, como el del Reloj.
 * - **La notificación lleva «Detener» y «Posponer»**, y una pantalla sobre la de bloqueo
 *   ([ParkingAlarmActivity]) si la app puede usar la pantalla completa, que desde Android 14 hay que
 *   conceder a mano; si no, Android la enseña como notificación emergente.
 * - **Es un servicio en primer plano de tipo `systemExempted`**, el que Android reserva a las alarmas
 *   de apps con el permiso de alarmas exactas. El receptor solo lo arranca con ese permiso.
 * - **Se calla sola a los [RING_MILLIS]**, y deja el aviso como notificación normal.
 */
class ParkingAlarmService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { stopRinging(leaveNotification = true) }
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var focusRequest: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val payload = intent?.let(ReminderPayload::from)
        if (payload == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Si ya sonaba otro vehículo, ese se queda como notificación normal.
        val previous = ringing.value
        if (previous != null && previous.vehicleId != payload.vehicleId) {
            stopSound()
            ParkingNotifications.show(this, previous)
        }
        ParkingNotifications.ensureChannels(this)
        // Antes de la notificación: su pantalla completa lo lee al abrirse.
        mutableRinging.value = payload
        ServiceCompat.startForeground(
            this,
            ParkingNotifications.notificationId(payload.vehicleId),
            notification(payload),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
            } else {
                0
            }
        )
        startSound()
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, RING_MILLIS)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        stopSound()
        mutableRinging.value = null
        super.onDestroy()
    }

    private fun stopRinging(leaveNotification: Boolean) {
        val payload = ringing.value
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (leaveNotification && payload != null) ParkingNotifications.show(this, payload)
        stopSelf()
    }

    private fun notification(payload: ReminderPayload): Notification {
        val fullScreen = PendingIntent.getActivity(
            this,
            ParkingNotifications.notificationId(payload.vehicleId),
            payload.into(Intent(this, ParkingAlarmActivity::class.java))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, ParkingNotifications.ALARM_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_parking_timer)
            .setContentTitle(payload.title)
            .setContentText(payload.text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            // Sin `setSilent`: el canal ya no suena, y `NotificationCompat` lo implementa metiéndola en
            // un grupo que solo alerta con el resumen, con lo que Android no la abre a pantalla completa.
            .setContentIntent(openVehicleIntent(this, payload.vehicleId))
            .setFullScreenIntent(fullScreen, true)
            .addAction(
                0,
                getString(R.string.parking_alarm_snooze),
                ParkingNotifications.alarmAction(this, ParkingNotifications.ACTION_SNOOZE, payload)
            )
            .addAction(
                0,
                getString(R.string.parking_alarm_stop),
                ParkingNotifications.alarmAction(this, ParkingNotifications.ACTION_STOP, payload)
            )
            .build()
    }

    private fun startSound() {
        if (player != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val audioManager = getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Baja la música mientras suena, como el Reloj.
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .build()
                .also(audioManager::requestAudioFocus)
        }
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = try {
            MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(this@ParkingAlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Sin tono de alarma (borrado, o en una tarjeta que ya no está): queda la vibración.
            null
        }
        vibrator = vibrator().also { vibrator ->
            val pattern = longArrayOf(0, 800, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attributes)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        }
    }

    private fun stopSound() {
        player?.run {
            try {
                stop()
            } catch (_: IllegalStateException) {
            }
            release()
        }
        player = null
        vibrator?.cancel()
        vibrator = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(it) }
        }
        focusRequest = null
    }

    private fun vibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }

    companion object {
        /** Lo que suena ahora, o `null`. La pantalla de la alarma se cierra cuando deja de sonar. */
        private val mutableRinging = MutableStateFlow<ReminderPayload?>(null)
        internal val ringing: StateFlow<ReminderPayload?> = mutableRinging.asStateFlow()

        const val SNOOZE_MILLIS = 5 * 60_000L
        private const val RING_MILLIS = 10 * 60_000L

        internal fun ringIntent(context: Context, payload: ReminderPayload): Intent =
            payload.into(Intent(context, ParkingAlarmService::class.java))

        /** Calla la alarma, si suena. Quita también su notificación. */
        internal fun stop(context: Context) {
            val payload = mutableRinging.value
            context.stopService(Intent(context, ParkingAlarmService::class.java))
            if (payload != null) {
                NotificationManagerCompat.from(context).cancel(ParkingNotifications.notificationId(payload.vehicleId))
            }
        }
    }
}
