package com.albertomedina.apark.reminders

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.albertomedina.apark.domain.settings.ThemeMode
import com.albertomedina.apark.ui.theme.AparkFixedColors
import com.albertomedina.apark.ui.theme.AparkRadius
import kotlinx.coroutines.delay
import java.util.Date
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
            // En oscuro solo para la barra de estado: sobre el azul, sus iconos tienen que ser blancos.
            AparKTheme(themeMode = ThemeMode.DARK) {
                AlarmScreen(
                    title = payload.title,
                    text = payload.text,
                    onStop = { ParkingAlarmService.stop(this@ParkingAlarmActivity) },
                    onSnooze = {
                        ParkingAlarmService.stop(this@ParkingAlarmActivity)
                        scheduleAt(
                            this@ParkingAlarmActivity,
                            payload,
                            System.currentTimeMillis() + ParkingAlarmService.SNOOZE_MILLIS
                        )
                    }
                )
            }
        }
    }
}

/**
 * La alarma del lienzo (spec 031): el azul de la marca a pantalla completa, la hora grande, qué vehículo
 * y por qué, y los dos botones al alcance del pulgar. Los colores son los fijos de la marca, no los del
 * tema: es la misma de día y de noche, como la de un reloj.
 */
@Composable
private fun AlarmScreen(title: String, text: String, onStop: () -> Unit, onSnooze: () -> Unit) {
    val context = LocalContext.current
    val blue = AparkFixedColors.markBlue
    val white = AparkFixedColors.markWhite
    // La hora de ahora, como en la alarma del Reloj; se repasa cada pocos segundos por si cambia el minuto.
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            now = Date()
        }
    }
    val clock = DateFormat.getTimeFormat(context).format(now)

    Box(Modifier.fillMaxSize().background(blue)) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(168.dp).clip(CircleShape).background(white.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(112.dp).clip(CircleShape).background(white.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = white, modifier = Modifier.size(56.dp))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                clock,
                style = AparKTheme.type.display.copy(fontSize = 72.sp, lineHeight = 76.sp),
                color = white
            )
            Spacer(Modifier.height(12.dp))
            Text(title, style = AparKTheme.type.heading, color = white, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                text,
                style = AparKTheme.type.bodyL,
                color = white.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            AlarmButton(stringResource(R.string.parking_alarm_stop), container = white, content = blue, onClick = onStop)
            Spacer(Modifier.height(12.dp))
            AlarmButton(
                stringResource(R.string.parking_alarm_snooze),
                container = white.copy(alpha = 0.18f),
                content = white,
                onClick = onSnooze
            )
        }
    }
}

@Composable
private fun AlarmButton(text: String, container: Color, content: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(AparkRadius.button),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content)
    ) {
        Text(text, style = AparKTheme.type.button)
    }
}
