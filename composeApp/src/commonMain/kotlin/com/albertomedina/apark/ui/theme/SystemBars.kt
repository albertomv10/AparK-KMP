package com.albertomedina.apark.ui.theme

import androidx.compose.runtime.Composable

/**
 * Que los iconos de las barras del sistema —la hora, la batería, la barra de gestos— contrasten con el
 * tema de **la app**, no con el del sistema.
 *
 * En Android, `enableEdgeToEdge()` los pone según el sistema: con el móvil en oscuro y la app en claro
 * desde *Cuenta*, salían blancos sobre fondo blanco. En iOS, Compose ya lo hace bien y no hace falta
 * nada.
 */
@Composable
internal expect fun SystemBarsAppearance(darkTheme: Boolean)
