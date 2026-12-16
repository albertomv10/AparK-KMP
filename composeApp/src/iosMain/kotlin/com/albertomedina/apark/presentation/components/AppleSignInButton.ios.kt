package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.albertomedina.apark.ui.theme.AparKTheme
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.apple_login
import apark.composeapp.generated.resources.ic_apple_white
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** `onError` recibe `(mensaje, cancelledByUser)`; ver [iosGoogleSignInProvider]. */
var iosAppleSignInProvider: ((
    onSuccess: (String, String) -> Unit,
    onError: (String, Boolean) -> Unit
) -> Unit)? = null

/**
 * Entrar con Apple está a medias: el target de iOS no tiene el *entitlement*, que exige la cuenta de
 * pago de Apple Developer, y borrar una cuenta así está sin hacer (spec 012, criterio 6). Hasta
 * entonces el botón no se compone: antes se veía y fallaba. Al activarlo, esto pasa a `true`.
 */
internal const val appleSignInEnabled = false

@Composable
actual fun AppleSignInButton(
    modifier: Modifier,
    onTokenReceived: (String, String) -> Unit,
    onError: (SocialLoginFailure) -> Unit
) {
    if (!appleSignInEnabled) return

    SocialButton(
        text = stringResource(Res.string.apple_login),
        logo = painterResource(Res.drawable.ic_apple_white),
        // El logo de Apple, de un solo color, va en el del texto: negro en claro, blanco en oscuro.
        logoTint = AparKTheme.colors.textPrimary,
        onClick = {
            if (iosAppleSignInProvider != null) {
                iosAppleSignInProvider?.invoke(
                    { idToken, nonce -> onTokenReceived(idToken, nonce) },
                    { errorMsg, cancelled ->
                        onError(
                            SocialLoginFailure(
                                if (cancelled) SocialLoginReason.CANCELLED else SocialLoginReason.UNKNOWN,
                                errorMsg
                            )
                        )
                    }
                )
            } else {
                onError(SocialLoginFailure(SocialLoginReason.UNKNOWN, "Proveedor de Apple no inicializado en iOS"))
            }
        },
        modifier = modifier
    )
}
