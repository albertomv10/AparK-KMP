package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.albertomedina.apark.ui.theme.isLargeFont
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius

/** El tono de un mosaico: normal, o en el color del aviso o del peligro. */
enum class TileTone { Neutral, Warn, Danger }

/**
 * Un dato grande con su etiqueta debajo: «4 · pendientes», «9:00 · regulado». La etiqueta puede ocupar
 * dos líneas —«Estacionamiento regulado» no cabe en un tercio de pantalla— y [TileRow] iguala la
 * altura de todos.
 *
 * Con la letra grande, [TileRow] los apila y cada uno va a lo ancho, con la etiqueta a la derecha del
 * dato: en un tercio de pantalla se partían las palabras («Incidenc / ias») y el dato se cortaba.
 */
@Composable
fun Tile(value: String, label: String, modifier: Modifier = Modifier, tone: TileTone = TileTone.Neutral) {
    val c = AparKTheme.colors
    val (bg, fg, labelColor) = when (tone) {
        TileTone.Neutral -> Triple(c.bgSubtle, c.textPrimary, c.textSecondary)
        TileTone.Warn -> Triple(c.warnBg, c.warnText, c.warnText)
        TileTone.Danger -> Triple(c.dangerBg, c.danger, c.danger)
    }
    val surface = modifier
        .clip(RoundedCornerShape(AparkRadius.card))
        .background(bg)
        .padding(12.dp)
    if (LocalTilesStacked.current) {
        Row(
            surface.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(value, style = AparKTheme.type.tileValue, color = fg)
            Text(label, style = AparKTheme.type.caption, color = labelColor, modifier = Modifier.weight(1f))
        }
        return
    }
    Column(surface.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = AparKTheme.type.tileValue, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = AparKTheme.type.caption, color = labelColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Si los mosaicos van apilados: lo decide [TileRow] y lo lee cada [Tile]. */
private val LocalTilesStacked = staticCompositionLocalOf { false }

/**
 * Mosaicos en fila, del mismo ancho; con la letra grande, uno debajo de otro. Los mosaicos llevan
 * `Modifier.weight(1f)`, que en un `FlowRow` de uno por fila quiere decir «todo el ancho».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TileRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    if (isLargeFont()) {
        CompositionLocalProvider(LocalTilesStacked provides true) {
            FlowRow(
                modifier.fillMaxWidth(),
                maxItemsInEachRow = 1,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
        return
    }
    // Con la altura del más alto: si una etiqueta ocupa dos líneas, los demás mosaicos no se quedan cortos.
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

/**
 * El selector de secciones del detalle: opciones del mismo ancho sobre el gris suave, y la elegida en
 * blanco y elevada. Se anuncia como un grupo de opciones, una de ellas seleccionada.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AparKTheme.colors
    val selectedStyle = AparKTheme.type.label
    val idleStyle = selectedStyle.copy(fontWeight = AparKTheme.type.micro.fontWeight)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Todas las opciones con la misma letra: la mayor con la que cabe la más larga, en negrita como
        // cuando está elegida. Con la letra grande, «Miembros» se quedaba en «Miembr»; encogiendo cada
        // una por su cuenta, salían de tamaños distintos.
        val gap = 4.dp
        val segment = (maxWidth - 8.dp - gap * (options.size - 1)) / options.size - 8.dp
        val density = LocalDensity.current
        val segmentPx = with(density) { segment.roundToPx() }
        // Puede encoger hasta verse como sin letra grande, no más: cuatro secciones a lo ancho no dan para
        // más, y por debajo de eso ya no se leería.
        val minSize = MIN_SEGMENT_SP / density.fontScale
        val fontSize = remember(options, segmentPx, selectedStyle, minSize) {
            var size = selectedStyle.fontSize.value
            while (size > minSize &&
                options.any { measurer.measure(it, selectedStyle.copy(fontSize = size.sp), maxLines = 1, softWrap = false).size.width > segmentPx }
            ) size -= 0.5f
            size.sp
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.bgSubtle)
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selected
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .then(
                            if (isSelected) Modifier.shadow(AparKTheme.elevation.raised, RoundedCornerShape(AparkRadius.sm))
                            else Modifier
                        )
                        .clip(RoundedCornerShape(AparkRadius.sm))
                        .background(if (isSelected) c.bgSurface else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        option,
                        style = (if (isSelected) selectedStyle else idleStyle).copy(fontSize = fontSize),
                        color = if (isSelected) c.textPrimary else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

/** Lo más que encoge el texto del selector de secciones, en el tamaño que se ve sin letra grande. */
private const val MIN_SEGMENT_SP = 12f

/**
 * Una fila de lista: el icono en su cuadrado gris, el título y su texto debajo, y lo que vaya al final
 * (un valor, una flecha, un interruptor). Con [divider], la línea de debajo que separa las de un grupo.
 *
 * [subtitle] puede ir en otro color —el rojo de lo vencido—, y [detail] es una tercera línea, más
 * apagada, para lo que no cabe en la segunda: la nota, quién y cuándo.
 */
@Composable
fun AparkRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = AparKTheme.colors.textPrimary,
    iconBackground: Color = AparKTheme.colors.bgSubtle,
    titleColor: Color = AparKTheme.colors.textPrimary,
    subtitleColor: Color = AparKTheme.colors.textSecondary,
    detail: String? = null,
    divider: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = AparKTheme.colors
    val large = isLargeFont()
    Column(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Layout(
            content = {
                if (icon != null) {
                    Box(
                        Modifier.layoutId(ROW_ICON).size(40.dp).clip(RoundedCornerShape(AparkRadius.sm)).background(iconBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                }
                Column(Modifier.layoutId(ROW_TEXT), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = AparKTheme.type.bodyStrong, color = titleColor)
                    if (subtitle != null) Text(subtitle, style = AparKTheme.type.rowSub, color = subtitleColor)
                    if (detail != null) {
                        Text(
                            detail,
                            style = AparKTheme.type.caption,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) Box(Modifier.layoutId(ROW_TRAILING)) { trailing() }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 12.dp)
        ) { measurables, constraints ->
            val gap = 12.dp.roundToPx()
            val width = constraints.maxWidth
            val icon = measurables.firstOrNull { it.layoutId == ROW_ICON }?.measure(Constraints())
            val textStart = icon?.let { it.width + gap } ?: 0
            val available = width - textStart
            val end = measurables.firstOrNull { it.layoutId == ROW_TRAILING }?.measure(Constraints(maxWidth = available))
            // Con la letra grande, un «Hecho» o un «Resolver» dejaba al texto una columna estrecha donde
            // se partían las palabras: si lo de la derecha ocupa más de un cuarto, baja debajo del texto.
            // Una flecha o un interruptor caben siempre y se quedan donde están.
            val below = large && end != null && end.width > available / 4
            val textWidth = if (end == null || below) available else (available - end.width - gap).coerceAtLeast(0)
            val text = measurables.first { it.layoutId == ROW_TEXT }.measure(Constraints.fixedWidth(textWidth))
            val belowGap = 4.dp.roundToPx()
            val contentHeight = if (below) text.height + belowGap + end!!.height else maxOf(text.height, end?.height ?: 0)
            val height = maxOf(contentHeight, icon?.height ?: 0, constraints.minHeight)
            layout(width, height) {
                icon?.place(0, (height - icon.height) / 2)
                val top = (height - contentHeight) / 2
                if (below) {
                    text.place(textStart, top)
                    end!!.place(textStart, top + text.height + belowGap)
                } else {
                    text.place(textStart, (height - text.height) / 2)
                    end?.place(width - end.width, (height - end.height) / 2)
                }
            }
        }
        if (divider) HorizontalDivider(color = c.borderSubtle)
    }
}

private const val ROW_ICON = "icon"
private const val ROW_TEXT = "text"
private const val ROW_TRAILING = "trailing"

/** Filas agrupadas en una tarjeta blanca con borde fino. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = AparKTheme.colors
    val shape = RoundedCornerShape(AparkRadius.card)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.bgSurface)
            .border(1.dp, c.borderSubtle, shape)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        content = content
    )
}

/** El botón redondo de las barras: atrás, cerrar, editar. 40 dp de dibujo y 48 de zona táctil. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = AparKTheme.colors
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.bgSubtle), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = if (enabled) c.textPrimary else c.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** El asa de una hoja: 40 × 5, en el gris del borde. */
@Composable
fun SheetGrabber() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .size(width = 40.dp, height = 5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(AparKTheme.colors.borderStrong)
    )
}

/**
 * La hoja del sistema: la `ModalBottomSheet` de Material con el radio de 32 del lienzo, la superficie
 * del tema y su asa. Acepta lo mismo que ella, para que cambiar una por otra no cambie nada más.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AparkSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.windowInsets },
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = AparKTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AparkRadius.sheet, topEnd = AparkRadius.sheet),
        containerColor = c.bgSurface,
        contentColor = c.textPrimary,
        scrimColor = c.scrim,
        dragHandle = { SheetGrabber() },
        contentWindowInsets = contentWindowInsets,
        content = content
    )
}

/**
 * La barra de una pantalla de paso (spec 031): el botón redondo de atrás o de cerrar a la izquierda, el
 * título en medio, y si hace falta una acción a la derecha, como «Guardar».
 */
@Composable
fun AparkTopBar(
    title: String,
    navigationIcon: ImageVector,
    navigationDescription: String,
    onNavigate: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    // El título va centrado en la barra, pero apartado de los dos lados lo que mida el más ancho de ellos:
    // con 56 fijos, un «Guardar» con la letra grande se montaba encima de «Editar vehículo».
    Layout(
        content = {
            RoundIconButton(navigationIcon, navigationDescription, onNavigate, Modifier.layoutId(BAR_NAV))
            // Encoge hasta caber, como mucho hasta verse como sin letra grande.
            val titleStyle = AparKTheme.type.bodyStrong
            BasicText(
                title,
                style = titleStyle.copy(color = AparKTheme.colors.textPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = (titleStyle.fontSize.value / LocalDensity.current.fontScale).coerceAtMost(titleStyle.fontSize.value).sp,
                    maxFontSize = titleStyle.fontSize
                ),
                modifier = Modifier.layoutId(BAR_TITLE).semantics { heading() }
            )
            if (action != null) Box(Modifier.layoutId(BAR_ACTION).padding(end = 4.dp)) { action() }
        },
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val nav = measurables.first { it.layoutId == BAR_NAV }.measure(Constraints())
        val act = measurables.firstOrNull { it.layoutId == BAR_ACTION }?.measure(Constraints(maxWidth = width / 2))
        val side = maxOf(nav.width, act?.width ?: 0) + 8.dp.roundToPx()
        val title = measurables.first { it.layoutId == BAR_TITLE }
            .measure(Constraints(maxWidth = (width - 2 * side).coerceAtLeast(0)))
        val height = maxOf(nav.height, act?.height ?: 0, title.height)
        layout(width, height) {
            nav.place(0, (height - nav.height) / 2)
            title.place((width - title.width) / 2, (height - title.height) / 2)
            act?.place(width - act.width, (height - act.height) / 2)
        }
    }
}

private const val BAR_NAV = "nav"
private const val BAR_TITLE = "title"
private const val BAR_ACTION = "action"
