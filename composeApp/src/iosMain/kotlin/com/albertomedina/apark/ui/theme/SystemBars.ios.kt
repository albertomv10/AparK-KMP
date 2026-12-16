package com.albertomedina.apark.ui.theme

import androidx.compose.runtime.Composable

/** En iOS, Compose ya ajusta la barra de estado al tema de la app. */
@Composable
internal actual fun SystemBarsAppearance(darkTheme: Boolean) = Unit

/** Ver la de `commonMain`: en iOS, nada. */
@Composable
actual fun LightStatusBarIcons() = Unit
