package com.albertomedina.apark.presentation.vehicles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Pending
import com.albertomedina.apark.domain.model.PendingIncident
import com.albertomedina.apark.domain.model.PendingReminder
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.TimeAgoSentences
import com.albertomedina.apark.presentation.components.Who
import com.albertomedina.apark.presentation.components.dueText
import com.albertomedina.apark.presentation.components.whenWhoText
import com.albertomedina.apark.presentation.incidents.displayName
import com.albertomedina.apark.presentation.incidents.icon
import com.albertomedina.apark.presentation.reminders.displayName
import com.albertomedina.apark.presentation.reminders.icon
import com.albertomedina.apark.presentation.reminders.reminderColor
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import org.jetbrains.compose.resources.stringResource

/**
 * «Pendiente», arriba en *Vehículos*: los vencimientos que avisan de todos los vehículos, el más
 * próximo primero (spec 025), y después las incidencias abiertas, la más reciente primero (spec 020),
 * en una sola lista y cada uno con su vehículo. Los vencimientos van arriba porque tienen fecha límite.
 * La spec 031 los agrupó por vehículo y se volvió a la lista: lo que importa es qué urge, no de quién.
 * Lo que justifica la pestaña: el carrusel dice **dónde está** cada vehículo, y esto, **cómo está**
 * (`docs/NAVIGATION.md`). El título de la lista, con «Ordenar», va aparte: se ve también mientras se
 * ordena.
 *
 * Mientras no se sabe nada no se pinta, para no decir «Todo en orden» sin saberlo. Si algún vehículo
 * falla, se dice, y lo de los demás se sigue viendo.
 *
 * Las claves llevan prefijo para no chocar con las de los vehículos, que son sus ids.
 */
fun LazyListScope.pendingSection(pending: Pending, onOpen: (vehicleId: String) -> Unit) {
    if (!pending.isShown) return

    item(key = "pending_title") {
        SectionTitle(stringResource(Res.string.pending_title), start = 20.dp)
    }
    if (!pending.isEmpty) {
        item(key = "pending_group") {
            RowGroup(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                val last = pending.reminders.size + pending.incidents.size - 1
                pending.reminders.forEachIndexed { index, row ->
                    PendingReminderRow(row, divider = index < last, onClick = { onOpen(row.vehicleId) })
                }
                pending.incidents.forEachIndexed { index, row ->
                    PendingIncidentRow(
                        row,
                        divider = pending.reminders.size + index < last,
                        onClick = { onOpen(row.vehicleId) }
                    )
                }
            }
        }
    }
    if (pending.failed) {
        item(key = "pending_status") {
            StatusLine(stringResource(Res.string.pending_load_error), AparKTheme.colors.danger)
        }
    } else if (pending.isEmpty) {
        item(key = "pending_status") {
            StatusLine(stringResource(Res.string.pending_all_clear), AparKTheme.colors.textSecondary)
        }
    }
}

/** Hay algo que decir: lo pendiente, que no hay nada, o que no se ha podido cargar. */
val Pending.isShown: Boolean
    get() = !isEmpty || complete || failed

/**
 * Un vencimiento: el icono de su tipo en el color de lo que falta, su nombre, y de qué vehículo es y
 * cuánto falta o cuánto hace que venció (spec 025).
 */
@Composable
private fun PendingReminderRow(row: PendingReminder, divider: Boolean, onClick: () -> Unit) {
    val color = reminderColor(row.daysLeft)
    AparkRow(
        title = row.reminder.displayName(),
        subtitle = "${row.vehicleName} · ${dueText(row.daysLeft)}",
        subtitleColor = if (row.daysLeft < 0) color else AparKTheme.colors.textSecondary,
        icon = row.reminder.reminderKind.icon,
        iconTint = color,
        divider = divider,
        onClick = onClick,
        trailing = { Chevron() }
    )
}

/** Una incidencia: su icono, su nombre, y de qué vehículo es y cuándo se reportó. Sin quién. */
@Composable
private fun PendingIncidentRow(row: PendingIncident, divider: Boolean, onClick: () -> Unit) {
    val whenText = whenWhoText(row.incident.createdAt, Who.Unknown, TimeAgoSentences)
    AparkRow(
        title = row.incident.displayName(),
        subtitle = "${row.vehicleName} · $whenText",
        icon = row.incident.icon,
        divider = divider,
        onClick = onClick,
        trailing = { Chevron() }
    )
}

@Composable
private fun Chevron() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = AparKTheme.colors.textTertiary
    )
}

/** El icono en su cuadrado gris de las filas del lienzo. */
@Composable
internal fun SquareIcon(icon: ImageVector) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(AparkRadius.sm)).background(AparKTheme.colors.bgSubtle),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = AparKTheme.colors.textPrimary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun StatusLine(text: String, color: Color) {
    Text(
        text,
        style = AparKTheme.type.body,
        color = color,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}
