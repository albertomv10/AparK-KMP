package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.ic_google_24_webp
import org.jetbrains.compose.resources.painterResource

@Composable
actual fun GoogleSignInButton(
    modifier: Modifier,
    buttonText: String,
    onTokenReceived: (String, String?) -> Unit,
    onError: (SocialLoginFailure) -> Unit
) {
    SocialButton(
        text = buttonText,
        logo = painterResource(Res.drawable.ic_google_24_webp),
        onClick = {
            // Invocamos la función de Swift. Si no está configurada, lanzamos error.
            if (iosGoogleSignInProvider != null) {
                iosGoogleSignInProvider?.invoke(
                    { token, accessToken -> onTokenReceived(token, accessToken) },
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
                onError(SocialLoginFailure(SocialLoginReason.UNKNOWN, "Proveedor de Google no inicializado en Swift"))
            }
        },
        modifier = modifier
    )
}
