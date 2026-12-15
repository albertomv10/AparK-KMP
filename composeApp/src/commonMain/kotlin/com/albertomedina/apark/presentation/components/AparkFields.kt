package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius

/**
 * El campo del lienzo (spec 031): fondo de superficie, borde gris, el foco en el azul de la marca y el
 * error en rojo. Lo aplican `DraftTextField`, `PasswordField` y `DateField`, y cualquier
 * `OutlinedTextField` de una pantalla.
 */
object AparkFieldDefaults {
    val shape: Shape = RoundedCornerShape(AparkRadius.field)

    @Composable
    fun colors(): TextFieldColors {
        val c = AparKTheme.colors
        return OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
            disabledTextColor = c.textTertiary,
            focusedContainerColor = c.bgSurface,
            unfocusedContainerColor = c.bgSurface,
            disabledContainerColor = c.bgSubtle,
            errorContainerColor = c.bgSurface,
            cursorColor = c.brand,
            errorCursorColor = c.danger,
            focusedBorderColor = c.brand,
            unfocusedBorderColor = c.borderStrong,
            disabledBorderColor = c.borderSubtle,
            errorBorderColor = c.danger,
            focusedLeadingIconColor = c.textSecondary,
            unfocusedLeadingIconColor = c.textSecondary,
            focusedTrailingIconColor = c.textSecondary,
            unfocusedTrailingIconColor = c.textSecondary,
            errorTrailingIconColor = c.danger,
            focusedPlaceholderColor = c.textTertiary,
            unfocusedPlaceholderColor = c.textTertiary,
            focusedSupportingTextColor = c.textSecondary,
            unfocusedSupportingTextColor = c.textSecondary,
            errorSupportingTextColor = c.danger,
            // La etiqueta va dentro, la de Material. El lienzo la pone encima, pero Material solo lo
            // permite con `TextFieldState` y estos campos usan `TextFieldValue` (spec 029): ver la
            // fase 4 de la spec 031.
            focusedLabelColor = c.brand,
            unfocusedLabelColor = c.textSecondary,
            errorLabelColor = c.danger,
        )
    }
}
