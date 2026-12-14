package com.albertomedina.apark.domain.reminders

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import com.albertomedina.apark.data.settings.androidSettingsContext

/** «Alarmas y recordatorios» de esta app, donde se concede avisar a la hora exacta (Android 12+). */
actual fun openExactAlarmSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val context = androidSettingsContext
    context.startActivity(
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/** Las notificaciones a pantalla completa de esta app, que Android 14 concede solo a apps de reloj y llamadas. */
actual fun openFullScreenSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    val context = androidSettingsContext
    context.startActivity(
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
