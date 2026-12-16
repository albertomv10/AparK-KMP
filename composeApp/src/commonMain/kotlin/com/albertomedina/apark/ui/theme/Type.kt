package com.albertomedina.apark.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.archivo_bold
import apark.composeapp.generated.resources.archivo_extrabold
import apark.composeapp.generated.resources.archivo_medium
import apark.composeapp.generated.resources.archivo_regular
import apark.composeapp.generated.resources.archivo_semibold
import apark.composeapp.generated.resources.inter_bold
import org.jetbrains.compose.resources.Font

/**
 * Los 12 estilos de texto del lienzo (`.t-*` en `tokens.css`), más los de componentes que el lienzo
 * escribe en su propia clase: botón, chip, fila, mosaico. Se leen con `AparKTheme.type`; los que
 * tienen sitio en Material, además, van en su [Typography] (ver [materialTypography]).
 */
@Immutable
data class AparkType(
    val display: TextStyle,
    val titleL: TextStyle,
    val titleM: TextStyle,
    val heading: TextStyle,
    val bodyL: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val bodyS: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val micro: TextStyle,
    val plate: TextStyle,
    val button: TextStyle,
    val chip: TextStyle,
    val rowSub: TextStyle,
    val tileValue: TextStyle,
)

private fun style(family: FontFamily, weight: Int, size: Int, line: Int, tracking: TextUnit = 0.sp) =
    TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tracking,
    )

internal fun aparkType(text: FontFamily, plate: FontFamily) = AparkType(
    display = style(text, 800, 32, 36, (-0.01).em),
    titleL = style(text, 800, 28, 32, (-0.005).em),
    titleM = style(text, 800, 24, 28, (-0.005).em),
    heading = style(text, 700, 20, 24),
    bodyL = style(text, 400, 17, 25),
    body = style(text, 400, 16, 22),
    bodyStrong = style(text, 600, 16, 22),
    bodyS = style(text, 400, 15, 20),
    label = style(text, 600, 13, 16),
    caption = style(text, 400, 12, 16),
    micro = style(text, 500, 11, 14),
    plate = style(plate, 700, 16, 20, 0.06.em),
    button = style(text, 600, 16, 22),
    chip = style(text, 600, 14, 18),
    rowSub = style(text, 400, 14, 19),
    tileValue = style(text, 800, 20, 24),
)

/**
 * Los mismos estilos en los huecos de Material, para que lo que Material dibuja solo —diálogos,
 * selectores, campos, menús— salga ya con la tipografía de AparK.
 */
internal fun materialTypography(t: AparkType) = Typography(
    displayLarge = t.display,
    displayMedium = t.titleL,
    displaySmall = t.titleM,
    headlineLarge = t.titleL,
    headlineMedium = t.titleM,
    headlineSmall = t.heading,
    titleLarge = t.heading,
    titleMedium = t.bodyStrong,
    titleSmall = t.chip,
    bodyLarge = t.body,
    bodyMedium = t.bodyS,
    bodySmall = t.rowSub,
    labelLarge = t.button,
    labelMedium = t.label,
    labelSmall = t.micro,
)

/**
 * La familia del texto: Archivo, dentro de la app (`composeResources/font/`, licencia OFL), en los
 * cinco pesos que usa el lienzo. Son ficheros estáticos y no la fuente variable: Android 7 no aplica
 * los ejes de una variable, y en él todo saldría en el peso normal.
 */
@Composable
internal fun archivoFamily(): FontFamily = FontFamily(
    Font(Res.font.archivo_regular, FontWeight.Normal),
    Font(Res.font.archivo_medium, FontWeight.Medium),
    Font(Res.font.archivo_semibold, FontWeight.SemiBold),
    Font(Res.font.archivo_bold, FontWeight.Bold),
    Font(Res.font.archivo_extrabold, FontWeight.ExtraBold),
)

/** La de la matrícula: Inter Bold, como en el lienzo. */
@Composable
internal fun plateFamily(): FontFamily = FontFamily(Font(Res.font.inter_bold, FontWeight.Bold))

val LocalAparkType = staticCompositionLocalOf { aparkType(FontFamily.Default, FontFamily.Default) }
