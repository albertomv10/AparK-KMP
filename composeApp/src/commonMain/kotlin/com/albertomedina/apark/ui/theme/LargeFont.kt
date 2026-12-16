package com.albertomedina.apark.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

/**
 * Desde qué tamaño de letra del sistema lo que va en línea pasa a ir apilado. En Android los pasos son
 * 0,85 · 1 · 1,15 · 1,3 · 1,5 · 1,8 · 2: a partir de 1,3 los textos ya no caben al lado de un botón o
 * de otro texto, y se partían por en medio de la palabra («Incidenc / ias»).
 */
const val LARGE_FONT_SCALE = 1.3f

/** Si la letra del sistema es grande: las piezas que lo miran ponen una cosa debajo de otra. */
@Composable
@ReadOnlyComposable
fun isLargeFont(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
