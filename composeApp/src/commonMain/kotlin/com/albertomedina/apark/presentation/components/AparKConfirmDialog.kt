package com.albertomedina.apark.presentation.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.albertomedina.apark.ui.theme.AparKTheme

/**
 * El «¿seguro?» antes de una acción: [AparkDialog] con un texto que explica qué pasará.
 *
 * Con [isDestructive], lo que no se puede deshacer, la acción va en rojo.
 */
@Composable
fun AparKConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    AparkDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        dismissLabel = dismissLabel,
        destructive = isDestructive,
        text = { Text(text, style = AparKTheme.type.body) }
    )
}
