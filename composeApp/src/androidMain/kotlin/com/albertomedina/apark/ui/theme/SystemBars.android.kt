package com.albertomedina.apark.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
internal actual fun SystemBarsAppearance(darkTheme: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = view.context.activity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

/**
 * Cuántas pantallas piden ahora los iconos blancos. Al pasar del carrusel a la entrada, la nueva entra
 * antes de que la vieja salga: si cada una restaurase al salir lo que había al entrar, la vieja dejaría
 * los iconos oscuros encima del azul de la nueva. Solo se vuelve a los del tema cuando no queda ninguna.
 */
private var lightIconRequests = 0

@Composable
actual fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val darkTheme = LocalIsDarkTheme.current
    DisposableEffect(view) {
        val controller = view.context.activity()?.window?.let { WindowCompat.getInsetsController(it, view) }
        lightIconRequests++
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            lightIconRequests--
            if (lightIconRequests == 0) controller?.isAppearanceLightStatusBars = !darkTheme
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
