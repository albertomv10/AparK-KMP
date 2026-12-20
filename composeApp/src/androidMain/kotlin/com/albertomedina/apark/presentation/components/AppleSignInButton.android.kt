package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** En Android no hay Apple: el botón no se compone. */
@Composable
actual fun AppleSignInButton(
    modifier: Modifier,
    text: String?,
    onClick: () -> Unit
) {
}
