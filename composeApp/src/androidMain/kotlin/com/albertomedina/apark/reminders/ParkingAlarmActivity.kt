package com.albertomedina.apark.reminders

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.albertomedina.apark.R
import com.albertomedina.apark.ui.theme.AparKTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * La pantalla de la alarma, sobre la de bloqueo, como la del Reloj (spec 030). La abre la notificación
 * de [ParkingAlarmService] a pantalla completa, cuando Android lo permite. Se cierra en cuanto la
 * alarma deja de sonar, la pare quien la pare.
 */
class ParkingAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        val payload = ReminderPayload.from(intent)
        if (payload == null || ParkingAlarmService.ringing.value == null) {
            finish()
            return
        }
        lifecycleScope.launch {
            ParkingAlarmService.ringing.first { it == null }
            finish()
        }

        setContent {
            AparKTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(Modifier.height(24.dp))
                        Text(
                            payload.title,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            payload.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(48.dp))
                        Button(
                            onClick = { ParkingAlarmService.stop(this@ParkingAlarmActivity) },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text(stringResource(R.string.parking_alarm_stop)) }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                ParkingAlarmService.stop(this@ParkingAlarmActivity)
                                scheduleAt(
                                    this@ParkingAlarmActivity,
                                    payload,
                                    System.currentTimeMillis() + ParkingAlarmService.SNOOZE_MILLIS
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text(stringResource(R.string.parking_alarm_snooze)) }
                    }
                }
            }
        }
    }
}
