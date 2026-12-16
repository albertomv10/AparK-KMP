package com.albertomedina.apark.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.albertomedina.apark.domain.settings.ThemeMode

/**
 * Los tokens volcados en Material (spec 031): lo que Material dibuja solo —hojas, diálogos,
 * selectores de fecha y hora, menús— sale así con los colores de AparK sin tocarlo.
 *
 * `surfaceTint` es transparente para que Material no tiña de color las superficies elevadas: en este
 * diseño una hoja es blanca, no azulada.
 */
internal fun materialColors(c: AparkColors): ColorScheme {
    val base = if (c.isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.action,
        onPrimary = c.onAction,
        primaryContainer = c.brandSoft,
        onPrimaryContainer = c.brand,
        inversePrimary = c.snackAction,
        secondary = c.brandFill,
        onSecondary = c.onBrand,
        secondaryContainer = c.bgSubtle,
        onSecondaryContainer = c.textPrimary,
        tertiary = c.warn,
        onTertiary = c.onWarn,
        tertiaryContainer = c.warnBg,
        onTertiaryContainer = c.warnText,
        error = c.danger,
        onError = c.textInverse,
        errorContainer = c.dangerBg,
        onErrorContainer = c.danger,
        background = c.bgBase,
        onBackground = c.textPrimary,
        surface = c.bgSurface,
        onSurface = c.textPrimary,
        surfaceVariant = c.bgSubtle,
        onSurfaceVariant = c.textSecondary,
        surfaceTint = Color.Transparent,
        inverseSurface = c.action,
        inverseOnSurface = c.onAction,
        outline = c.borderStrong,
        outlineVariant = c.borderSubtle,
        scrim = c.scrim,
        surfaceBright = c.bgSurface,
        surfaceDim = c.bgSubtle,
        surfaceContainerLowest = c.bgSurface,
        surfaceContainerLow = c.bgSurface,
        surfaceContainer = c.bgSurface,
        surfaceContainerHigh = c.bgSurface,
        surfaceContainerHighest = c.bgSubtle,
    )
}

/**
 * Los radios en los huecos de Material, según qué componente usa cada uno: los chips `small`, las
 * tarjetas `medium`, las hojas y los diálogos `extraLarge`.
 */
internal val AparkShapes = Shapes(
    extraSmall = RoundedCornerShape(AparkRadius.xs),
    small = RoundedCornerShape(AparkRadius.chip),
    medium = RoundedCornerShape(AparkRadius.card),
    large = RoundedCornerShape(AparkRadius.media),
    extraLarge = RoundedCornerShape(AparkRadius.sheet),
)

/**
 * Si el tema resuelto es oscuro.
 *
 * Existe porque `isSystemInDarkTheme()` responde por el **sistema**, y desde que hay un selector de
 * tema en Cuenta eso puede no ser lo que la app está pintando: con el móvil en oscuro y la app en
 * claro, quien pregunte al sistema se queda oscuro él solo. Esto responde por la **app**.
 */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

/**
 * El tema de la app. [themeMode] decide de dónde sale: con [ThemeMode.SYSTEM], que es el defecto,
 * sigue al sistema operativo.
 *
 * Como `MaterialTheme`, es a la vez la función que envuelve la app y el objeto con el que se leen sus
 * valores dentro: `AparKTheme.colors`, `AparKTheme.type`, `AparKTheme.spacing`, `AparKTheme.elevation`.
 */
@Composable
fun AparKTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    SystemBarsAppearance(darkTheme)
    val colors = if (darkTheme) DarkAparkColors else LightAparkColors
    val text = archivoFamily()
    val plate = plateFamily()
    val type = remember(text, plate) { aparkType(text, plate) }
    val colorScheme = remember(colors) { materialColors(colors) }

    CompositionLocalProvider(
        LocalAparkColors provides colors,
        LocalAparkType provides type,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = remember(type) { materialTypography(type) },
            shapes = AparkShapes,
            content = content
        )
    }
}

object AparKTheme {
    val colors: AparkColors
        @Composable @ReadOnlyComposable get() = LocalAparkColors.current
    val type: AparkType
        @Composable @ReadOnlyComposable get() = LocalAparkType.current
    val spacing: AparkSpacing
        @Composable @ReadOnlyComposable get() = LocalAparkSpacing.current
    val elevation: AparkElevation
        @Composable @ReadOnlyComposable get() = LocalAparkElevation.current
}
