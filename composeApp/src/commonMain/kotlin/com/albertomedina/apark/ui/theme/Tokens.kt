package com.albertomedina.apark.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Los tokens del sistema de diseño (spec 031). Salen de `project/tokens.css` del lienzo
 * «AparK · Sistema de diseño», que es la referencia: si cambia un valor allí, cambia aquí.
 *
 * Seis colores del lienzo no llegaban al contraste del criterio 5 (4,5:1 en texto normal) y se han
 * ajustado lo mínimo, sin cambiar el tono: lo comprueba `ContrastTest`. Están marcados con «ajustado».
 */

/** Los colores de un tema. Se leen con `AparkTheme.colors`. */
@Immutable
data class AparkColors(
    val isDark: Boolean,
    /** El fondo de la pantalla. */
    val bgBase: Color,
    /** Hojas, tarjetas, campos y grupos de filas. */
    val bgSurface: Color,
    /** Mosaicos, chips neutros, el fondo del icono de una fila, el selector de secciones. */
    val bgSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** Solo sobre `bgBase` o `bgSurface`: textos de ejemplo de los campos y lo desactivado. */
    val textTertiary: Color,
    val textInverse: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    /** La acción principal: el negro en claro, el casi blanco en oscuro. */
    val action: Color,
    val onAction: Color,
    /** El azul de la señal como texto o icono: enlaces, foco, la ubicación. */
    val brand: Color,
    /** El azul de la señal como relleno con texto encima: el botón de guardar, la cabeza del pin. */
    val brandFill: Color,
    val brandSoft: Color,
    val onBrand: Color,
    val warn: Color,
    val onWarn: Color,
    val warnBg: Color,
    val warnText: Color,
    val danger: Color,
    val dangerBg: Color,
    /** Los colores de persona, por orden; se repiten a partir del quinto miembro. */
    val persons: List<Color>,
    /** Quien aparcó y ya no es miembro. */
    val personNeutral: Color,
    val onPerson: Color,
    val mapGround: Color,
    val mapStreet: Color,
    val mapAvenue: Color,
    val mapPark: Color,
    /** La acción de un aviso, sobre el fondo `action`. */
    val snackAction: Color,
    val scrim: Color,
) {
    /** El color de la persona en esa posición, o el neutro si no tiene ([slot] nulo). */
    fun person(slot: Int?): Color = if (slot == null) personNeutral else persons[slot.mod(persons.size)]
}

internal val LightAparkColors = AparkColors(
    isDark = false,
    bgBase = Color(0xFFFFFFFF),
    bgSurface = Color(0xFFFFFFFF),
    bgSubtle = Color(0xFFF2F3F5),
    textPrimary = Color(0xFF0B0B0C),
    textSecondary = Color(0xFF5B5F66),
    textTertiary = Color(0xFF6E7580), // ajustado: #9AA0A8 daba 2,6:1
    textInverse = Color(0xFFFFFFFF),
    borderSubtle = Color(0xFFE6E7EA),
    borderStrong = Color(0xFFD3D5DA),
    action = Color(0xFF0B0B0C),
    onAction = Color(0xFFFFFFFF),
    brand = Color(0xFF1D5BFF),
    brandFill = Color(0xFF1D5BFF),
    brandSoft = Color(0xFFEAF0FF), // ajustado: #E6EDFF daba 4,49:1 con el azul encima
    onBrand = Color(0xFFFFFFFF),
    warn = Color(0xFFF59E0B),
    onWarn = Color(0xFF111111),
    warnBg = Color(0xFFFEF3C7),
    warnText = Color(0xFF8A4B08),
    danger = Color(0xFFC8281C),
    dangerBg = Color(0xFFFDECEA),
    persons = listOf(
        Color(0xFF7C3AED),
        Color(0xFF0C8378), // ajustado: #0D9488 daba 3,7:1 con la inicial blanca
        Color(0xFFDB2777),
        Color(0xFF4D7C0F),
    ),
    personNeutral = Color(0xFF6E7580),
    onPerson = Color(0xFFFFFFFF),
    mapGround = Color(0xFFECEDEF),
    mapStreet = Color(0xFFFFFFFF),
    mapAvenue = Color(0xFFFAFAFB),
    mapPark = Color(0xFFE1E6E0),
    snackAction = Color(0xFF8FB0FF),
    scrim = Color(0x5C0B0B0C),
)

internal val DarkAparkColors = AparkColors(
    isDark = true,
    bgBase = Color(0xFF000000),
    bgSurface = Color(0xFF16171A),
    bgSubtle = Color(0xFF232327),
    textPrimary = Color(0xFFF7F7F8),
    textSecondary = Color(0xFFA1A4AB),
    textTertiary = Color(0xFF7D828A), // ajustado: #6E727A daba 3,7:1
    textInverse = Color(0xFF0B0B0C),
    borderSubtle = Color(0xFF2E2F33),
    borderStrong = Color(0xFF3A3B40),
    action = Color(0xFFF7F7F8),
    onAction = Color(0xFF0B0B0C),
    brand = Color(0xFF4D7EFF),
    // nuevo: en oscuro un mismo azul no sirve como texto sobre negro y como fondo de texto blanco;
    // #4D7EFF con blanco encima daba 3,7:1.
    brandFill = Color(0xFF2E68FF),
    brandSoft = Color(0xFF111A3D), // ajustado: #14204A daba 4,3:1 con el azul encima
    onBrand = Color(0xFFFFFFFF),
    warn = Color(0xFFFBBF24),
    onWarn = Color(0xFF111111),
    warnBg = Color(0xFF3A2A07),
    warnText = Color(0xFFFBBF24),
    danger = Color(0xFFF97066),
    dangerBg = Color(0xFF3D1512),
    persons = listOf(
        Color(0xFFA78BFA),
        Color(0xFF2DD4BF),
        Color(0xFFF472B6),
        Color(0xFFA3E635),
    ),
    personNeutral = Color(0xFFA1A4AB),
    onPerson = Color(0xFF0B0B0C),
    mapGround = Color(0xFF1A1B1E),
    mapStreet = Color(0xFF2A2B30),
    mapAvenue = Color(0xFF33353B),
    mapPark = Color(0xFF1E2421),
    snackAction = Color(0xFF1D5BFF),
    scrim = Color(0x99000000),
)

/**
 * Lo que no cambia con el tema. La marca es siempre el azul de la señal con la K blanca, y la
 * matrícula imita la de verdad: blanca, con la banda europea azul.
 */
object AparkFixedColors {
    val markBlue = Color(0xFF1D5BFF)
    val markWhite = Color(0xFFFFFFFF)
    val plateBackground = Color(0xFFFFFFFF)
    val plateBorder = Color(0xFF1A1A1A)
    val plateText = Color(0xFF111111)
    val plateEuBand = Color(0xFF1E40AF)
    val plateEuStars = Color(0xFFFACC15)
    val plateEuText = Color(0xFFFFFFFF)
}

/** Los radios del lienzo (`--r-*`). */
object AparkRadius {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val chip: Dp = 14.dp
    val field: Dp = 16.dp
    val button: Dp = 18.dp
    val card: Dp = 20.dp
    val media: Dp = 26.dp
    val sheet: Dp = 32.dp
}

/** El espaciado, en pasos de 4. */
@Immutable
data class AparkSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    /** El margen lateral de una pantalla. */
    val screen: Dp = 20.dp,
)

/**
 * Las sombras del lienzo, como elevación para `Modifier.shadow`. No son idénticas a las de CSS —
 * Compose no deja elegir el desenfoque—, pero respetan su orden: de la más pegada a la que más flota.
 */
@Immutable
data class AparkElevation(
    val raised: Dp = 1.dp,
    val pin: Dp = 4.dp,
    val float: Dp = 6.dp,
    val sheet: Dp = 8.dp,
    val card: Dp = 12.dp,
)

val LocalAparkColors = staticCompositionLocalOf { LightAparkColors }
val LocalAparkSpacing = staticCompositionLocalOf { AparkSpacing() }
val LocalAparkElevation = staticCompositionLocalOf { AparkElevation() }
