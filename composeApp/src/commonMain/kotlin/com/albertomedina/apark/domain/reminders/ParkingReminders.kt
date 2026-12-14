package com.albertomedina.apark.domain.reminders

import com.albertomedina.apark.domain.model.ScheduledReminder

/**
 * Los avisos del aparcamiento regulado que programa **este móvil** (spec 030): sin servidor, con la
 * app cerrada y sin conexión. Cada plataforma tiene la suya: `AlarmManager` en Android,
 * `UNUserNotificationCenter` y AlarmKit en iOS.
 */
interface ParkingReminders {
    /**
     * Programa el aviso de [reminder], sustituyendo el que hubiera para ese vehículo. Devuelve si
     * quedó como alarma: en iOS, si se niega el permiso de alarmas, se avisa con una notificación.
     */
    suspend fun schedule(reminder: ScheduledReminder): Boolean

    fun cancel(vehicleId: String)

    /** Si avisa a la hora exacta. En Android, solo con «Alarmas y recordatorios» concedido. */
    fun exactAvailable(): Boolean

    /** Si existe «Como alarma» en este móvil: siempre en Android, desde iOS 26 en iOS. */
    fun alarmSupported(): Boolean

    /**
     * Si la alarma puede salir a pantalla completa sobre la de bloqueo. En Android 14+ hay que
     * concederlo a mano; en iOS, AlarmKit lo hace siempre.
     */
    fun fullScreenAvailable(): Boolean = true

    /** Lo que la plataforma necesite antes del primer aviso: en Android, los canales con su nombre. */
    fun prepare(channelName: String, alarmChannelName: String) {}
}

/** Abre los ajustes donde se conceden las alarmas exactas. Solo hace algo en Android. */
expect fun openExactAlarmSettings()

/** Abre los ajustes donde se concede la pantalla completa. Solo hace algo en Android 14+. */
expect fun openFullScreenSettings()
