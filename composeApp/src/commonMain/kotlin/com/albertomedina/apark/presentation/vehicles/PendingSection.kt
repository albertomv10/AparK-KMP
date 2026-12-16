package com.albertomedina.apark.presentation.vehicles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Pending
import com.albertomedina.apark.domain.model.PendingGroup
import com.albertomedina.apark.domain.model.PendingItem
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.domain.model.groupPending
import com.albertomedina.apark.presentation.components.AparkChip
import com.albertomedina.apark.presentation.components.ChipTone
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
import com.albertomedina.apark.presentation.vehicleform.icon
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import org.jetbrains.compose.resources.stringResource

/**
 * «Pendiente», arriba en *Vehículos*: lo que avisa de cada vehículo, **agrupado por vehículo** (spec
 * 031). Cada grupo dice cuántas cosas tiene y enseña las tres más urgentes —los vencimientos primero,
 * porque tienen fecha límite (spec 025), y después las incidencias (spec 020)—; tocarlo abre el detalle.
 * Lo que justifica la pestaña: el carrusel dice **dónde está** cada vehículo, y esto, **cómo está**
 * (`docs/NAVIGATION.md`). El título de la lista, con «Ordenar», va aparte: se ve también mientras se
 * ordena.
 *
 * Mientras no se sabe nada no se pinta, para no decir «Todo en orden» sin saberlo. Si algún vehículo
 * falla, se dice, y lo de los demás se sigue viendo.
 *
 * Las claves llevan prefijo para no chocar con las de los vehículos, que son sus ids.
 */
fun LazyListScope.pendingSection(pending: Pending, vehicles: List<Vehicle>, onOpen: (vehicleId: String) -> Unit) {
    if (!pending.isShown) return

    item(key = "pending_title") {
        SectionTitle(stringResource(Res.string.pending_title), start = 20.dp)
    }
    val types = vehicles.associate { it.id to VehicleType.fromCode(it.type) }
    items(groupPending(pending), key = { "pending_${it.vehicleId}" }) { group ->
        PendingGroupCard(group, types[group.vehicleId], onClick = { onOpen(group.vehicleId) })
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

/** Un vehículo y lo suyo: su icono, su nombre y cuántas cosas tiene, y debajo las más urgentes. */
@Composable
private fun PendingGroupCard(group: PendingGroup, type: VehicleType?, onClick: () -> Unit) {
    val colors = AparKTheme.colors
    RowGroup(
        Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(AparkRadius.card))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SquareIcon(type.icon)
            Text(
                group.vehicleName,
                style = AparKTheme.type.bodyStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            AparkChip(text = group.total.toString(), tone = ChipTone.Warn)
        }
        group.shown.forEach { item ->
            HorizontalDivider(color = colors.borderSubtle)
            when (item) {
                is PendingItem.Due -> PendingLine(
                    icon = item.row.reminder.reminderKind.icon,
                    name = item.row.reminder.displayName(),
                    status = dueText(item.row.daysLeft),
                    statusColor = reminderColor(item.row.daysLeft)
                )
                is PendingItem.Open -> PendingLine(
                    icon = item.row.incident.icon,
                    name = item.row.incident.displayName(),
                    status = whenWhoText(item.row.incident.createdAt, Who.Unknown, TimeAgoSentences),
                    statusColor = colors.textSecondary
                )
            }
        }
        if (group.more > 0) {
            HorizontalDivider(color = colors.borderSubtle)
            Text(
                stringResource(Res.string.pending_more, group.more),
                style = AparKTheme.type.label,
                color = colors.brand,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

/** Una cosa pendiente: su icono, su nombre y, a la derecha, cuánto falta o cuándo se reportó. */
@Composable
private fun PendingLine(icon: ImageVector, name: String, status: String, statusColor: Color) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = AparKTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
        Text(name, style = AparKTheme.type.bodyS, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(status, style = AparKTheme.type.bodyS, color = statusColor, maxLines = 1)
    }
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
