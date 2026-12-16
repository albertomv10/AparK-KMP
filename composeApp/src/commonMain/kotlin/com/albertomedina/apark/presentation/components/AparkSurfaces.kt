package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius

/** El tono de un mosaico: normal, o en el color del aviso o del peligro. */
enum class TileTone { Neutral, Warn, Danger }

/**
 * Un dato grande con su etiqueta debajo: «4 · pendientes», «9:00 · regulado». La etiqueta puede ocupar
 * dos líneas —«Estacionamiento regulado» no cabe en un tercio de pantalla— y [TileRow] iguala la
 * altura de todos.
 */
@Composable
fun Tile(value: String, label: String, modifier: Modifier = Modifier, tone: TileTone = TileTone.Neutral) {
    val c = AparKTheme.colors
    val (bg, fg, labelColor) = when (tone) {
        TileTone.Neutral -> Triple(c.bgSubtle, c.textPrimary, c.textSecondary)
        TileTone.Warn -> Triple(c.warnBg, c.warnText, c.warnText)
        TileTone.Danger -> Triple(c.dangerBg, c.danger, c.danger)
    }
    Column(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(AparkRadius.card))
            .background(bg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, style = AparKTheme.type.tileValue, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = AparKTheme.type.caption, color = labelColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Mosaicos en fila, del mismo ancho. */
@Composable
fun TileRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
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
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.bgSubtle)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                    style = if (isSelected) AparKTheme.type.label else AparKTheme.type.label.copy(fontWeight = AparKTheme.type.micro.fontWeight),
                    color = if (isSelected) c.textPrimary else c.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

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
    Column(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(AparkRadius.sm)).background(iconBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            trailing?.invoke()
        }
        if (divider) HorizontalDivider(color = c.borderSubtle)
    }
}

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
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        RoundIconButton(navigationIcon, navigationDescription, onNavigate, Modifier.align(Alignment.CenterStart))
        Text(
            title,
            style = AparKTheme.type.bodyStrong,
            color = AparKTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 56.dp).semantics { heading() }
        )
        if (action != null) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) { action() }
        }
    }
}
