package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.apple_login
import apark.composeapp.generated.resources.ic_apple_white
import com.albertomedina.apark.data.auth.appleSignInEnabled
import com.albertomedina.apark.ui.theme.AparKTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun AppleSignInButton(
    modifier: Modifier,
    text: String?,
    onClick: () -> Unit
) {
    if (!appleSignInEnabled) return

    SocialButton(
        text = text ?: stringResource(Res.string.apple_login),
        logo = painterResource(Res.drawable.ic_apple_white),
        // El logo de Apple, de un solo color, va en el del texto: negro en claro, blanco en oscuro.
        logoTint = AparKTheme.colors.textPrimary,
        onClick = onClick,
        modifier = modifier
    )
}
