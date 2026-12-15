package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.presentation.vehicleform.icon
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkColors

/**
 * Lo que distingue un pin de otro (spec 031). Es la clave con la que se cachea su imagen: dos pines con
 * la misma especificación se dibujan igual.
 *
 * - El **elegido** es grande y azul, con su nombre encima y el avatar de quien lo aparcó.
 * - Los **demás**, pequeños y blancos, solo con el icono de su tipo.
 * - En su **ubicación predeterminada**, la casa en lugar del tipo; el pequeño, con un aro azul.
 */
data class VehiclePinSpec(
    val selected: Boolean,
    val atPlace: Boolean,
    val type: VehicleType?,
    /** El nombre del vehículo; solo lo lleva el elegido. */
    val label: String?,
    /** La inicial de quien aparcó; solo la lleva el elegido. */
    val initial: String?,
    /** La posición de quien aparcó en el grupo, para su color; `null` es el gris. */
    val personSlot: Int?,
)

/** Las medidas de un pin, en píxeles, y dónde está su punta, que es lo que cae sobre el coche. */
class VehiclePinGeometry internal constructor(
    val size: Size,
    /** La punta, como fracción del ancho y del alto: lo que piden los dos SDK de mapas como ancla. */
    val anchor: Offset,
    internal val head: Rect,
    internal val headRadius: Float,
    internal val ring: Float,
    internal val tipTop: Float,
    internal val tipHalfWidth: Float,
    internal val tip: Offset,
    internal val label: Rect?,
    internal val labelLayout: TextLayoutResult?,
    internal val avatar: Rect?,
    internal val initialLayout: TextLayoutResult?,
    internal val iconSize: Float,
)

/** Las medidas del lienzo: `.pin-head`, `.pin-sm`, `.pin-label`, `.pin-av`, `.pin-tip`, `.pin-shadow`. */
private object PinDp {
    const val BIG_HEAD = 50f; const val BIG_RADIUS = 19f; const val BIG_ICON = 24f
    const val SMALL_HEAD = 34f; const val SMALL_RADIUS = 13f; const val SMALL_ICON = 18f
    const val BIG_RING = 3f; const val SMALL_RING = 1.5f; const val HOME_RING = 2f
    const val BIG_TIP_W = 14f; const val BIG_TIP_H = 9f; const val SMALL_TIP_W = 12f; const val SMALL_TIP_H = 7f
    const val TIP_GAP = 2f
    const val AVATAR = 20f; const val AVATAR_RIGHT = 7f; const val AVATAR_BOTTOM = 6f; const val AVATAR_RING = 2f
    const val LABEL_PAD_H = 10f; const val LABEL_PAD_V = 6f; const val LABEL_RADIUS = 12f; const val LABEL_GAP = 6f
    const val SHADOW_GAP = 3f; const val SHADOW_H = 6f; const val BIG_SHADOW_W = 22f; const val SMALL_SHADOW_W = 16f
    /** Lo que se deja alrededor para la sombra de la cabeza. */
    const val MARGIN = 4f
}

/** Calcula dónde va cada pieza. La etiqueta y la inicial vienen ya medidas, porque medir texto pide fuentes. */
fun vehiclePinGeometry(
    spec: VehiclePinSpec,
    density: Density,
    labelLayout: TextLayoutResult?,
    initialLayout: TextLayoutResult?,
): VehiclePinGeometry = with(density) {
    fun d(v: Float) = v.dp.toPx()
    val big = spec.selected
    val headSize = d(if (big) PinDp.BIG_HEAD else PinDp.SMALL_HEAD)
    val ring = d(if (big) PinDp.BIG_RING else if (spec.atPlace) PinDp.HOME_RING else PinDp.SMALL_RING)
    val margin = d(PinDp.MARGIN)
    val hasAvatar = big && spec.initial != null
    val avatarOverhang = if (hasAvatar) d(PinDp.AVATAR_RIGHT) + d(PinDp.AVATAR_RING) else 0f

    val labelW = labelLayout?.let { it.size.width + 2 * d(PinDp.LABEL_PAD_H) } ?: 0f
    val labelH = labelLayout?.let { it.size.height + 2 * d(PinDp.LABEL_PAD_V) } ?: 0f
    // Simétrico respecto a la punta: así el ancla horizontal es siempre la mitad.
    val bodyHalf = headSize / 2 + maxOf(ring, avatarOverhang)
    val width = 2 * maxOf(labelW / 2, bodyHalf) + 2 * margin
    val cx = width / 2

    var y = margin
    val label = if (labelLayout != null) Rect(cx - labelW / 2, y, cx + labelW / 2, y + labelH).also {
        y += labelH + d(PinDp.LABEL_GAP)
    } else null
    y += ring
    val head = Rect(cx - headSize / 2, y, cx + headSize / 2, y + headSize)
    val tipW = d(if (big) PinDp.BIG_TIP_W else PinDp.SMALL_TIP_W)
    val tipH = d(if (big) PinDp.BIG_TIP_H else PinDp.SMALL_TIP_H)
    val tipTop = head.bottom + d(PinDp.TIP_GAP)
    val tip = Offset(cx, tipTop + tipH)
    val height = tip.y + d(PinDp.SHADOW_GAP) + d(PinDp.SHADOW_H) + margin

    val avatarSize = d(PinDp.AVATAR)
    val avatar = if (hasAvatar) Rect(
        offset = Offset(head.right + d(PinDp.AVATAR_RIGHT) - avatarSize, head.bottom + d(PinDp.AVATAR_BOTTOM) - avatarSize),
        size = Size(avatarSize, avatarSize)
    ) else null

    VehiclePinGeometry(
        size = Size(width, height),
        anchor = Offset(0.5f, tip.y / height),
        head = head,
        headRadius = d(if (big) PinDp.BIG_RADIUS else PinDp.SMALL_RADIUS),
        ring = ring,
        tipTop = tipTop,
        tipHalfWidth = tipW / 2,
        tip = tip,
        label = label,
        labelLayout = labelLayout,
        avatar = avatar,
        initialLayout = if (hasAvatar) initialLayout else null,
        iconSize = d(if (big) PinDp.BIG_ICON else PinDp.SMALL_ICON),
    )
}

/**
 * Dibuja el pin en [geometry]. [icon] es el del tipo, o la casa si está en su ubicación
 * predeterminada. Lo usan el marcador de Android y la imagen que se le pasa a iOS.
 */
fun DrawScope.drawVehiclePin(
    spec: VehiclePinSpec,
    geometry: VehiclePinGeometry,
    colors: AparkColors,
    icon: Painter,
) {
    val g = geometry
    val big = spec.selected
    val headFill = if (big) colors.brandFill else colors.bgSurface
    val iconTint = when {
        big -> colors.onBrand
        spec.atPlace -> colors.brand
        else -> colors.textPrimary
    }
    val ringColor = when {
        big -> colors.bgSurface
        spec.atPlace -> colors.brand
        else -> colors.borderStrong
    }
    val shadow = Color.Black

    // La sombra del suelo, bajo la punta.
    val shadowW = (if (big) PinDp.BIG_SHADOW_W else PinDp.SMALL_SHADOW_W).dp.toPx()
    val shadowH = PinDp.SHADOW_H.dp.toPx()
    val shadowTop = g.tip.y + PinDp.SHADOW_GAP.dp.toPx()
    drawOval(shadow.copy(alpha = 0.22f), Offset(g.tip.x - shadowW / 2, shadowTop), Size(shadowW, shadowH))

    // La sombra de la cabeza: tres capas cada vez más anchas y más tenues, desplazadas hacia abajo.
    // Compose no deja desenfocar en común; esto se le parece lo bastante a la del lienzo.
    for (i in 1..3) {
        val grow = i * 1.dp.toPx()
        drawRoundRect(
            shadow.copy(alpha = 0.07f),
            topLeft = Offset(g.head.left - g.ring - grow, g.head.top - g.ring - grow + 2.dp.toPx() + i),
            size = Size(g.head.width + 2 * (g.ring + grow), g.head.height + 2 * (g.ring + grow)),
            cornerRadius = CornerRadius(g.headRadius + g.ring + grow)
        )
    }

    // La etiqueta con el nombre, encima.
    if (g.label != null && g.labelLayout != null) {
        drawRoundRect(colors.textPrimary, g.label.topLeft, g.label.size, CornerRadius(PinDp.LABEL_RADIUS.dp.toPx()))
        drawText(
            g.labelLayout,
            color = colors.bgBase,
            topLeft = Offset(g.label.left + PinDp.LABEL_PAD_H.dp.toPx(), g.label.top + PinDp.LABEL_PAD_V.dp.toPx())
        )
    }

    // El aro: blanco alrededor del grande, el borde gris o azul en el pequeño.
    drawRoundRect(
        ringColor,
        topLeft = Offset(g.head.left - g.ring, g.head.top - g.ring),
        size = Size(g.head.width + 2 * g.ring, g.head.height + 2 * g.ring),
        cornerRadius = CornerRadius(g.headRadius + g.ring)
    )
    drawRoundRect(headFill, g.head.topLeft, g.head.size, CornerRadius(g.headRadius))

    // La punta, del color de la cabeza.
    val tipPath = Path().apply {
        moveTo(g.tip.x - g.tipHalfWidth, g.tipTop)
        lineTo(g.tip.x + g.tipHalfWidth, g.tipTop)
        lineTo(g.tip.x, g.tip.y)
        close()
    }
    drawPath(tipPath, headFill)
    if (!big) drawPath(tipPath, ringColor, style = Stroke(width = 1.dp.toPx()))

    // El icono, centrado en la cabeza.
    translate(g.head.center.x - g.iconSize / 2, g.head.center.y - g.iconSize / 2) {
        with(icon) { draw(Size(g.iconSize, g.iconSize), colorFilter = ColorFilter.tint(iconTint)) }
    }

    // El avatar de quien aparcó, abajo a la derecha, separado por un aro del color de la superficie.
    if (g.avatar != null && g.initialLayout != null) {
        val ring = PinDp.AVATAR_RING.dp.toPx()
        drawCircle(colors.bgSurface, radius = g.avatar.width / 2 + ring, center = g.avatar.center)
        drawCircle(colors.person(spec.personSlot), radius = g.avatar.width / 2, center = g.avatar.center)
        drawText(
            g.initialLayout,
            color = colors.onPerson,
            topLeft = Offset(
                g.avatar.center.x - g.initialLayout.size.width / 2f,
                g.avatar.center.y - g.initialLayout.size.height / 2f
            )
        )
    }
}

/** Todo lo que hace falta para dibujar pines: se crea una vez por mapa y se reutiliza. */
class VehiclePinPainter internal constructor(
    private val measurer: TextMeasurer,
    private val labelStyle: TextStyle,
    private val initialStyle: TextStyle,
    private val icons: Map<ImageVector, Painter>,
    val colors: AparkColors,
) {
    fun geometry(spec: VehiclePinSpec, density: Density): VehiclePinGeometry = vehiclePinGeometry(
        spec,
        density,
        labelLayout = spec.label?.let { measurer.measure(it, labelStyle, maxLines = 1, density = density) },
        initialLayout = spec.initial?.let { measurer.measure(it, initialStyle, density = density) },
    )

    fun DrawScope.draw(spec: VehiclePinSpec, geometry: VehiclePinGeometry) =
        drawVehiclePin(spec, geometry, colors, icons.getValue(iconFor(spec)))

    companion object {
        /** La casa si está en su ubicación predeterminada; si no, el icono de su tipo. */
        fun iconFor(spec: VehiclePinSpec): ImageVector = if (spec.atPlace) Icons.Outlined.Home else spec.type.icon
    }
}

/** Los iconos que puede llevar un pin: los de cada tipo y la casa. */
private val pinIcons: List<ImageVector> = (VehicleType.entries.map { it.icon } + null.icon + Icons.Outlined.Home).distinct()

@Composable
fun rememberVehiclePinPainter(): VehiclePinPainter {
    val measurer = rememberTextMeasurer()
    val colors = AparKTheme.colors
    val labelStyle = AparKTheme.type.label
    val initialStyle = AparKTheme.type.label.copy(fontSize = 9.sp, lineHeight = 9.sp, fontWeight = FontWeight.Bold)
    // Uno por icono y siempre en el mismo orden: `rememberVectorPainter` no puede llamarse dentro de un
    // `if` ni de un bucle de tamaño variable.
    val painters = pinIcons.associateWith { rememberVectorPainter(it) }
    return remember(measurer, colors, labelStyle, painters) {
        VehiclePinPainter(measurer, labelStyle, initialStyle, painters, colors)
    }
}

/** El pin como composable, del tamaño justo: lo usa el marcador de Android. */
@Composable
fun VehiclePin(spec: VehiclePinSpec, painter: VehiclePinPainter, geometry: VehiclePinGeometry) {
    val density = LocalDensity.current
    with(density) {
        Canvas(Modifier.size(geometry.size.width.toDp(), geometry.size.height.toDp())) {
            with(painter) { draw(spec, geometry) }
        }
    }
}

/**
 * Si un punto de la pantalla, en píxeles, cae sobre la cabeza o la punta de un pin pequeño cuya punta
 * está en ([tipX], [tipY]), con un margen para el dedo. Solo hace falta para los que no son el elegido:
 * en Android, la pulsación larga sobre el elegido —el único que se arrastra— no llega al mapa.
 */
fun isOnPin(tipX: Float, tipY: Float, x: Float, y: Float, density: Float): Boolean {
    val half = (PinDp.SMALL_HEAD / 2 + PinDp.SMALL_RING) * density
    val height = (PinDp.SMALL_HEAD + 2 * PinDp.SMALL_RING + PinDp.TIP_GAP + PinDp.SMALL_TIP_H) * density
    val margin = 8 * density
    return x in (tipX - half - margin)..(tipX + half + margin) && y in (tipY - height - margin)..(tipY + margin)
}

/**
 * Un pin encima de un mapa, con **su punta** en el centro de lo que tenga debajo, y no su centro: se
 * sube lo justo. Lo usan el mapa de elegir la ubicación predeterminada y el mini mapa del detalle.
 */
@Composable
fun CenteredVehiclePin(spec: VehiclePinSpec, modifier: Modifier = Modifier) {
    val painter = rememberVehiclePinPainter()
    val density = LocalDensity.current
    val geometry = remember(spec, painter, density) { painter.geometry(spec, density) }
    val lift = with(density) { (geometry.anchor.y * geometry.size.height - geometry.size.height / 2).toDp() }
    Box(modifier.offset(y = -lift)) {
        VehiclePin(spec, painter, geometry)
    }
}
