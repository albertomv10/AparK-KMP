package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkFixedColors
import com.albertomedina.apark.ui.theme.AparkRadius

/**
 * Los tonos del chip del lienzo:
 * - [Neutral]: el dato normal;
 * - [Brand]: lo de la marca;
 * - [Warn]: lo pendiente;
 * - [Danger]: lo que ha vencido;
 * - [Selected]: la opción elegida de un grupo;
 * - [Outline]: la opción sin elegir.
 */
enum class ChipTone { Neutral, Brand, Warn, Danger, Selected, Outline }

/**
 * Un chip: un dato corto con su icono, o una opción de un grupo si tiene [onClick]. En una línea, porque
 * los de la tarjeta del mapa no pueden crecer; [maxLines] es para los que sí.
 */
@Composable
fun AparkChip(
    text: String,
    modifier: Modifier = Modifier,
    tone: ChipTone = ChipTone.Neutral,
    icon: ImageVector? = null,
    large: Boolean = false,
    maxLines: Int = 1,
    onClick: (() -> Unit)? = null,
) {
    val c = AparKTheme.colors
    val (bg, fg) = when (tone) {
        ChipTone.Neutral -> c.bgSubtle to c.textPrimary
        ChipTone.Brand -> c.brandSoft to c.brand
        ChipTone.Warn -> c.warnBg to c.warnText
        ChipTone.Danger -> c.dangerBg to c.danger
        ChipTone.Selected -> c.action to c.onAction
        ChipTone.Outline -> Color.Transparent to c.textPrimary
    }
    val shape = RoundedCornerShape(AparkRadius.chip)
    Row(
        modifier
            .heightIn(min = if (large) 44.dp else 32.dp)
            .clip(shape)
            .background(bg)
            .then(if (tone == ChipTone.Outline) Modifier.border(1.5.dp, c.borderStrong, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = if (large) 12.dp else 10.dp, end = if (large) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        // Sin texto, el icono solo: un chip acortado porque no cabía (la tarjeta del mapa).
        if (text.isNotEmpty()) {
            Text(
                text,
                style = if (large) AparKTheme.type.chip.copy(fontSize = 15.sp) else AparKTheme.type.chip,
                color = fg,
                maxLines = maxLines
            )
        }
    }
}

/**
 * Una opción de un grupo de chips: en negro con su icono —o la marca de elegida— si está elegida, y
 * con borde si no. Se anuncia como una casilla, marcada o no, que es lo que hacía el `FilterChip`: así
 * la elegida se puede volver a pulsar para quitarla, también con TalkBack.
 *
 * Con [accent], la opción sin elegir va en el azul suave de la marca: es la que se sale de la lista,
 * como «Otra cosa».
 */
@Composable
fun AparkChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    large: Boolean = false,
    enabled: Boolean = true,
    accent: Boolean = false,
) {
    val tone = when {
        selected -> ChipTone.Selected
        accent -> ChipTone.Brand
        else -> ChipTone.Outline
    }
    AparkChip(
        text = text,
        // 32 dp de dibujo y 48 de zona táctil, como el `FilterChip` de Material.
        modifier = modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(AparkRadius.chip))
            .selectable(selected = selected, enabled = enabled, role = Role.Checkbox, onClick = onClick),
        tone = tone,
        icon = icon ?: if (selected) Icons.Outlined.Check else null,
        large = large,
        // Con la letra grande, una opción larga no cabe en una línea y se cortaba.
        maxLines = 2,
    )
}

/** La etiqueta de un grupo de opciones o de un campo: «Tipo», «Avisarme», «Niveles». */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = AparKTheme.type.label, color = AparKTheme.colors.textSecondary)
}

/** Los tamaños del avatar del lienzo, con el tamaño de su inicial. */
enum class AvatarSize(val size: Dp, val text: TextUnit) {
    XS(20.dp, 9.sp), S(24.dp, 11.sp), M(32.dp, 14.sp), L(44.dp, 18.sp)
}

/**
 * La inicial de una persona en su color. Con [ring], un aro del color de lo que tenga detrás, para
 * separarlo cuando va encima de otra cosa (el pin, la tarjeta). [textColor] es el de la inicial: el
 * de los colores de persona, salvo sobre otro fondo, como el azul de la marca en *Cuenta*.
 *
 * No se anuncia: quien va al lado ya dice el nombre entero.
 */
@Composable
fun PersonAvatar(
    initial: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: AvatarSize = AvatarSize.S,
    ring: Color? = null,
    textColor: Color = AparKTheme.colors.onPerson,
) {
    Box(
        modifier
            .clearAndSetSemantics { }
            .size(size.size)
            .then(if (ring != null) Modifier.border(2.dp, ring, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initial,
            style = AparKTheme.type.label.copy(fontSize = size.text, lineHeight = size.text, fontWeight = FontWeight.Bold),
            color = textColor
        )
    }
}

/**
 * La matrícula, como la de verdad: blanca con borde negro y la banda europea azul con su código de
 * país. Va igual en los dos temas, como un objeto real.
 */
@Composable
fun Plate(number: String, modifier: Modifier = Modifier, countryCode: String = "E") {
    val shape = RoundedCornerShape(5.dp)
    // Al menos 32 de alto, y más si la letra del sistema es grande: con 32 fijos, la «E» de la banda se
    // cortaba por abajo y parecía una «F».
    Row(
        modifier
            .heightIn(min = 32.dp)
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(AparkFixedColors.plateBackground)
            .border(1.5.dp, AparkFixedColors.plateBorder, shape)
    ) {
        Column(
            Modifier.widthIn(min = 18.dp).fillMaxHeight().background(AparkFixedColors.plateEuBand).padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom)
        ) {
            Canvas(Modifier.size(9.dp)) {
                drawCircle(
                    AparkFixedColors.plateEuStars,
                    radius = size.minDimension / 2 - 0.7.dp.toPx(),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 1.2.dp.toPx()))
                    )
                )
            }
            Text(
                countryCode,
                style = AparKTheme.type.micro.copy(fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold),
                color = AparkFixedColors.plateEuText
            )
        }
        Box(Modifier.fillMaxHeight().padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(number, style = AparKTheme.type.plate, color = AparkFixedColors.plateText, maxLines = 1)
        }
    }
}

/**
 * La K de la marca: tres trazos redondeados en una caja de 44 × 62, con trazo 14 (como en
 * `tools/brand/apark-mark.svg`). Se dibuja en el [color] que se le dé, dentro de [topLeft] y [size].
 */
fun DrawScope.drawK(color: Color, topLeft: Offset, size: Size) {
    val sx = size.width / 44f
    val sy = size.height / 62f
    fun p(x: Float, y: Float) = Offset(topLeft.x + x * sx, topLeft.y + y * sy)
    val stroke = 14f * sx
    drawLine(color, p(7f, 7f), p(7f, 55f), stroke, StrokeCap.Round)
    drawLine(color, p(7f, 38f), p(37f, 7f), stroke, StrokeCap.Round)
    drawLine(color, p(19f, 27f), p(37f, 55f), stroke, StrokeCap.Round)
}

/**
 * El isotipo: la K blanca sobre el cuadrado azul de la señal, dentro de su filete blanco. Las
 * proporciones son las del lienzo: radio del 28,75 %, filete a un 6,5 % del borde y de un 3,4 % de
 * grueso, y la K a un 35 % del ancho.
 */
@Composable
fun AparkMark(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        drawAparkMark()
    }
}

/** El isotipo sobre todo el `DrawScope`: lo usan [AparkMark] y quien lo pinte en una imagen. */
fun DrawScope.drawAparkMark() {
    val s = size.minDimension
    drawRoundRect(AparkFixedColors.markBlue, cornerRadius = CornerRadius(s * 0.2875f))
    val inset = s * 0.065f
    val stroke = s * 0.034f
    val inner = s - 2 * inset
    // El lienzo redondea la caja interior al 25 % y dibuja el borde por dentro: el radio de la línea
    // central es ese menos medio grueso.
    drawRoundRect(
        AparkFixedColors.markWhite,
        topLeft = Offset(inset + stroke / 2, inset + stroke / 2),
        size = Size(inner - stroke, inner - stroke),
        cornerRadius = CornerRadius(inner * 0.25f - stroke / 2),
        style = Stroke(width = stroke)
    )
    val kWidth = s * 0.348f
    val kHeight = kWidth * 62f / 44f
    drawK(AparkFixedColors.markWhite, Offset((s - kWidth) / 2, (s - kHeight) / 2), Size(kWidth, kHeight))
}

/**
 * El logotipo: «Apar» en Archivo 800 y la K dibujada, alineada con la cabeza de las letras. La K va en
 * el azul de la marca sobre fondo claro, y en el color del texto sobre el azul.
 */
@Composable
fun AparkWordmark(fontSize: TextUnit, color: Color, kColor: Color, modifier: Modifier = Modifier) {
    // Se lee como la marca entera; las dos piezas por separado no dicen nada.
    Row(modifier.clearAndSetSemantics { contentDescription = "AparK" }, verticalAlignment = Alignment.Top) {
        Text(
            "Apar",
            style = AparKTheme.type.display.copy(fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.ExtraBold),
            color = color
        )
        Canvas(
            Modifier
                .padding(start = (fontSize.value * 0.05f).dp, top = (fontSize.value * 0.09f).dp)
                .size(width = (fontSize.value * 0.52f).dp, height = (fontSize.value * 0.727f).dp)
        ) {
            drawK(kColor, Offset.Zero, size)
        }
    }
}
