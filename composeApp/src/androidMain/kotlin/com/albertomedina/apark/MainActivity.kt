package com.albertomedina.apark

import android.content.Intent
import com.albertomedina.apark.reminders.ParkingAlarmService
import com.albertomedina.apark.utils.PendingVehicleOpen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Antes de `super.onCreate`, como pide la librería: cambia el tema de arranque
        // (`Theme.AparK.Starting`, con el splash) por el de la app en cuanto esta pinta (spec 018).
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Abierta desde un aviso del aparcamiento regulado (spec 030). Solo la primera vez: al girar
        // la pantalla el intent es el mismo, y no hay que volver a llevar al vehículo.
        if (savedInstanceState == null) openVehicleFrom(intent)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openVehicleFrom(intent)
    }

    private fun openVehicleFrom(intent: Intent?) {
        val vehicleId = intent?.getStringExtra("vehicleId") ?: return
        // Tocar la alarma mientras suena la calla, como «Detener».
        if (ParkingAlarmService.ringing.value?.vehicleId == vehicleId) ParkingAlarmService.stop(this)
        // Un aviso push (spec 033) trae además adónde llevar: `target`, «map» o «detail».
        PendingVehicleOpen.open(vehicleId, intent.getStringExtra("target"))
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}