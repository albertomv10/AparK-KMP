package com.albertomedina.apark.presentation.vehicles

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Pending
import com.albertomedina.apark.domain.model.PendingIncident
import com.albertomedina.apark.domain.model.PendingReminder
import com.albertomedina.apark.presentation.components.dueText
import com.albertomedina.apark.presentation.reminders.ReminderKindIcon
import com.albertomedina.apark.presentation.reminders.displayName
import com.albertomedina.apark.presentation.reminders.reminderColor
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.Who
import com.albertomedina.apark.presentation.components.whenWhoText
import com.albertomedina.apark.presentation.incidents.IncidentTypeIcon
import com.albertomedina.apark.presentation.components.TimeAgoSentences
import com.albertomedina.apark.presentation.incidents.displayName
import org.jetbrains.compose.resources.stringResource

/**
 * «Pendiente», arriba en *Vehículos*: los vencimientos que avisan de todos los vehículos, el más
 * próximo primero (spec 025), y después las incidencias abiertas, la más reciente primero (spec 020).
 * Los vencimientos van arriba porque tienen fecha límite. Lo que justifica la pestaña: el carrusel dice **dónde está** cada vehículo, y
 * esto, **cómo está** (`docs/NAVIGATION.md`). El título de la lista, con «Ordenar», va aparte: se ve
 * también mientras se ordena.
 *
 * Mientras no se sabe nada no se pinta, para no decir «Todo en orden» sin saberlo. Si algún vehículo
 * falla, se dice, y lo de los demás se sigue viendo.
 *
 * Las claves llevan prefijo para no chocar con las de los vehículos, que son sus ids.
 */
fun LazyListScope.pendingSection(pending: Pending, onOpen: (vehicleId: String) -> Unit) {
    if (!pending.isShown) return

    item(key = "pending_title") {
        SectionTitle(stringResource(Res.string.pending_title), start = 16.dp)
    }
    items(pending.reminders, key = { "pending_due_${it.vehicleId}_${it.reminder.id}" }) { row ->
        PendingReminderRow(row, onClick = { onOpen(row.vehicleId) })
    }
    items(pending.incidents, key = { "pending_${it.vehicleId}_${it.incident.id}" }) { row ->
        PendingIncidentRow(row, onClick = { onOpen(row.vehicleId) })
    }
    if (pending.failed) {
        item(key = "pending_status") {
            StatusLine(stringResource(Res.string.pending_load_error), MaterialTheme.colorScheme.error)
        }
    } else if (pending.isEmpty) {
        item(key = "pending_status") {
            StatusLine(stringResource(Res.string.pending_all_clear), MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun PendingReminderRow(row: PendingReminder, onClick: () -> Unit) {
    val color = reminderColor(row.daysLeft)
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { ReminderKindIcon(row.reminder.reminderKind, color) },
        headlineContent = {
            Text(
                row.reminder.displayName(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                "${row.vehicleName} · ${dueText(row.daysLeft)}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (row.daysLeft < 0) color else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

/** Una incidencia: su icono, su nombre, y de qué vehículo es y cuándo se reportó. Sin quién. */
@Composable
private fun PendingIncidentRow(row: PendingIncident, onClick: () -> Unit) {
    val incident = row.incident
    val whenText = whenWhoText(incident.createdAt, Who.Unknown, TimeAgoSentences)
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { IncidentTypeIcon(incident.kind) },
        headlineContent = {
            Text(
                incident.displayName(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                "${row.vehicleName} · $whenText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@Composable
private fun StatusLine(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
