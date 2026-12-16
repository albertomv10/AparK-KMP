package com.albertomedina.apark.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.albertomedina.apark.ui.theme.AparKTheme

sealed class SnackbarMessage(
    open val message: String,
    open val actionLabel: String? = null,
    open val onAction: (() -> Unit)? = null
) {
    // El aviso del lienzo (spec 031): el fondo de la acción principal, el texto encima, y la acción
    // del aviso en `snackAction`. El de error, en el rojo de peligro.
    @Composable
    open fun backgroundColor(): Color = AparKTheme.colors.action

    @Composable
    open fun contentColor(): Color = AparKTheme.colors.onAction

    // ---- Tipos ----
    data class Success(
        override val message: String,
        override val actionLabel: String? = null,
        override val onAction: (() -> Unit)? = null
    ) : SnackbarMessage(message, actionLabel, onAction) {
    }

    data class Error(
        override val message: String,
        override val actionLabel: String? = null,
        override val onAction: (() -> Unit)? = null
    ) : SnackbarMessage(message, actionLabel, onAction) {
        @Composable
        override fun backgroundColor(): Color = AparKTheme.colors.danger

        @Composable
        override fun contentColor(): Color = AparKTheme.colors.textInverse
    }

    data class Info(
        override val message: String,
        override val actionLabel: String? = null,
        override val onAction: (() -> Unit)? = null
    ) : SnackbarMessage(message, actionLabel, onAction) {
    }
}
