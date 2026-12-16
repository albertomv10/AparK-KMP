package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius

/**
 * Las variantes del botón del lienzo (spec 031):
 * - [Primary], en negro: la acción principal de una pantalla.
 * - [Brand], en azul: guardar, en una hoja.
 * - [Tonal]: la segunda acción, en el gris suave.
 * - [Outline]: con borde, como los botones sociales.
 * - [Danger]: lo que borra o saca de algo.
 * - [Ghost]: solo texto.
 * - [GhostDanger]: solo texto, en rojo: «Quitar la hora», «Borrar» al pie de una hoja.
 */
enum class AparkButtonVariant { Primary, Brand, Tonal, Outline, Danger, Ghost, GhostDanger }

/** 52 dp, o 40 los pequeños. Material reserva igualmente 48 de zona táctil. */
enum class AparkButtonSize(val height: Dp) { Regular(52.dp), Small(40.dp) }

/** El botón del sistema, con texto y, si se quiere, un icono delante. */
@Composable
fun AparkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AparkButtonVariant = AparkButtonVariant.Primary,
    size: AparkButtonSize = AparkButtonSize.Regular,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    fullWidth: Boolean = false,
) {
    AparkButton(onClick, modifier, variant, size, enabled, fullWidth) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        ButtonLabel(text)
    }
}

/**
 * El texto de un botón, en una línea que encoge hasta caber: con la letra grande, «Aparcar aquí» se
 * quedaba en «Aparcar», sin aviso de que faltaba algo. Fuera de un botón, el estilo y el color que haya.
 */
@Composable
fun ButtonLabel(text: String, modifier: Modifier = Modifier) {
    val style = LocalTextStyle.current
    BasicText(
        text,
        modifier,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        // Si ni con la más pequeña cabe, los puntos suspensivos dicen que falta algo.
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize)
    )
}

/** El mismo botón con contenido propio: para los botones sociales, que llevan su logo. */
@Composable
fun AparkButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AparkButtonVariant = AparkButtonVariant.Primary,
    size: AparkButtonSize = AparkButtonSize.Regular,
    enabled: Boolean = true,
    fullWidth: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val c = AparKTheme.colors
    val (container, contentColor) = when (variant) {
        AparkButtonVariant.Primary -> c.action to c.onAction
        AparkButtonVariant.Brand -> c.brandFill to c.onBrand
        AparkButtonVariant.Tonal -> c.bgSubtle to c.textPrimary
        AparkButtonVariant.Outline -> Color.Transparent to c.textPrimary
        AparkButtonVariant.Danger -> c.dangerBg to c.danger
        AparkButtonVariant.Ghost -> Color.Transparent to c.textPrimary
        AparkButtonVariant.GhostDanger -> Color.Transparent to c.danger
    }
    AparkButtonFrame(
        onClick = onClick,
        modifier = modifier,
        container = container,
        contentColor = contentColor,
        border = if (variant == AparkButtonVariant.Outline) BorderStroke(1.5.dp, c.borderStrong) else null,
        size = size,
        enabled = enabled,
        fullWidth = fullWidth,
        content = content
    )
}

@Composable
private fun AparkButtonFrame(
    onClick: () -> Unit,
    modifier: Modifier,
    container: Color,
    contentColor: Color,
    border: BorderStroke?,
    size: AparkButtonSize,
    enabled: Boolean,
    fullWidth: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val c = AparKTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = size.height),
        enabled = enabled,
        shape = RoundedCornerShape(if (size == AparkButtonSize.Small) AparkRadius.chip else AparkRadius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContainerColor = if (container == Color.Transparent) Color.Transparent else c.bgSubtle,
            disabledContentColor = c.textTertiary
        ),
        border = border,
        contentPadding = PaddingValues(horizontal = if (size == AparkButtonSize.Small) 14.dp else 18.dp)
    ) {
        CompositionLocalProvider(LocalTextStyle provides AparKTheme.type.button) {
            content()
        }
    }
}

/** Un enlace de texto, en el azul de la marca y al tamaño del texto: «Ordenar», «Hecho», «Reintentar». */
@Composable
fun StandardAparKTextButton(modifier: Modifier = Modifier, text: String, onClick: () -> Unit) {
    TextButton(modifier = modifier, onClick = onClick) {
        Text(
            text,
            style = AparKTheme.type.label.copy(fontSize = AparKTheme.type.body.fontSize),
            color = AparKTheme.colors.brand,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Un enlace corto en el azul de la marca, con un icono delante si se quiere: «Hecho» y «Resolver» al
 * final de una fila, «+ Reportar» junto a un título. 48 dp de zona táctil, como cualquier botón.
 */
@Composable
fun AparkLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val c = AparKTheme.colors
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(AparkRadius.chip),
        colors = ButtonDefaults.textButtonColors(contentColor = c.brand, disabledContentColor = c.textTertiary),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        CompositionLocalProvider(LocalTextStyle provides AparKTheme.type.label) { ButtonLabel(text) }
    }
}

/**
 * El botón de entrar con Google o con Apple (spec 031): con borde, ancho completo, y el logo de la
 * marca delante del texto. Los dos comparten forma, como piden sus guías. El logo es decorativo: el
 * texto ya dice qué es, y un lector de pantalla lo diría dos veces.
 *
 * @param logoTint para un logo de un solo color, como el de Apple, que va en el del texto. El de
 *   Google conserva sus colores.
 */
@Composable
fun SocialButton(
    text: String,
    logo: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    logoTint: Color? = null,
) {
    AparkButton(onClick, modifier, AparkButtonVariant.Outline, fullWidth = true) {
        Image(
            painter = logo,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            colorFilter = logoTint?.let { ColorFilter.tint(it) }
        )
        Spacer(Modifier.width(10.dp))
        Text(text, maxLines = 1)
    }
}
