package com.albertomedina.apark.presentation.reminders

import com.albertomedina.apark.ui.theme.AparKTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

/** El icono de cada tipo, de línea como los del lienzo (spec 031). */
val ReminderKind.icon: ImageVector
    get() = when (this) {
        ReminderKind.ITV -> Icons.AutoMirrored.Outlined.FactCheck
        ReminderKind.SERVICE -> Icons.Outlined.Build
        ReminderKind.INSURANCE -> Icons.Outlined.Shield
        ReminderKind.TAX -> Icons.AutoMirrored.Outlined.ReceiptLong
        ReminderKind.CUSTOM -> Icons.Outlined.Event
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
