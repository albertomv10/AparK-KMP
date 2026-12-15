package com.albertomedina.apark.presentation.reminders

import com.albertomedina.apark.ui.theme.AparKTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** El nombre de cada tipo de vencimiento (spec 025). */
val ReminderKind.label: StringResource
    get() = when (this) {
        ReminderKind.ITV -> Res.string.reminder_kind_itv
        ReminderKind.SERVICE -> Res.string.reminder_kind_service
        ReminderKind.INSURANCE -> Res.string.reminder_kind_insurance
        ReminderKind.TAX -> Res.string.reminder_kind_tax
        ReminderKind.CUSTOM -> Res.string.reminder_kind_custom
    }

val ReminderKind.icon: ImageVector
    get() = when (this) {
        @Suppress("DEPRECATION")
        ReminderKind.ITV -> Icons.Default.FactCheck
        ReminderKind.SERVICE -> Icons.Default.Build
        ReminderKind.INSURANCE -> Icons.Default.Shield
        ReminderKind.TAX -> Icons.AutoMirrored.Filled.ReceiptLong
        ReminderKind.CUSTOM -> Icons.Default.Event
    }

/**
 * Lo que se enseña como nombre: el del tipo, o el suyo si es personalizado. Uno personalizado sin
 * nombre —un tipo que solo conoce una versión más nueva— sale como «Vencimiento».
 */
@Composable
fun Reminder.displayName(): String = when (val kind = reminderKind) {
    ReminderKind.CUSTOM -> title.ifBlank { stringResource(Res.string.reminder_default_name) }
    else -> stringResource(kind.label)
}

/**
 * El color de un vencimiento según lo que falta (spec 031): el de peligro si ya venció, el del aviso si
 * avisa, y el secundario si queda tiempo. Son colores de texto: el ámbar de la chapita, como texto sobre
 * blanco, no se leía.
 */
@Composable
fun reminderColor(daysLeft: Int?): Color = when {
    daysLeft == null -> AparKTheme.colors.textSecondary
    daysLeft < 0 -> AparKTheme.colors.danger
    daysLeft <= Reminder.WARNING_DAYS -> AparKTheme.colors.warnText
    else -> AparKTheme.colors.textSecondary
}

/** El icono de un tipo en un círculo de su color, como el de las incidencias. Decorativo. */
@Composable
fun ReminderKindIcon(
    kind: ReminderKind,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp
) {
    Box(
        modifier.size(size).background(color.copy(alpha = 0.16f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(kind.icon, contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
    }
}
