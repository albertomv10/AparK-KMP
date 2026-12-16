package com.albertomedina.apark.presentation.auth.verification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.email_verification_button_back
import apark.composeapp.generated.resources.email_verification_button_check
import apark.composeapp.generated.resources.email_verification_button_resend
import apark.composeapp.generated.resources.email_verification_description
import apark.composeapp.generated.resources.email_verification_spam
import apark.composeapp.generated.resources.email_verification_title
import apark.composeapp.generated.resources.error_creating_user_db
import apark.composeapp.generated.resources.error_unknown
import apark.composeapp.generated.resources.info_not_verified_yet
import apark.composeapp.generated.resources.success_resend_email
import com.albertomedina.apark.presentation.auth.AuthHeader
import com.albertomedina.apark.presentation.auth.AuthScaffold
import com.albertomedina.apark.presentation.auth.InfoNote
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkMark
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.SnackbarMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * «Revisa tu correo» (spec 031): el sobre con la marca, a quién se ha enviado el enlace, qué hacer si
 * no llega, y las tres salidas: ya lo he abierto, reenviarlo o usar otro email.
 */
@Composable
fun EmailVerificationScreen(
    viewModel: EmailVerificationViewModel = koinViewModel(),
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }

    LaunchedEffect(state.isVerificationComplete) {
        if (state.isVerificationComplete) {
            onNavigateToHome()
            viewModel.onEvent(EmailVerificationEvent.NavigationHandled)
        }
    }
    LaunchedEffect(state.shouldNavigateToLogin) {
        if (state.shouldNavigateToLogin) {
            onNavigateToLogin()
            viewModel.onEvent(EmailVerificationEvent.NavigationHandled)
        }
    }

    val currentMessage = state.snackbarMessage
    val translatedText = when (currentMessage?.message) {
        "info_not_verified_yet" -> stringResource(Res.string.info_not_verified_yet)
        "success_resend_email" -> stringResource(Res.string.success_resend_email)
        "error_creating_user_db" -> stringResource(Res.string.error_creating_user_db)
        null -> null
        else -> stringResource(Res.string.error_unknown)
    }
    LaunchedEffect(currentMessage) {
        currentMessage?.let { msg ->
            activeSnackbarMessage = msg
            snackbarHostState.showSnackbar(
                message = translatedText ?: "",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            viewModel.onEvent(EmailVerificationEvent.ErrorDismissed)
        }
    }

    val c = AparKTheme.colors
    AuthScaffold(
        onBack = null,
        snackbarHostState = snackbarHostState,
        message = activeSnackbarMessage,
        bottom = {
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                AparkButton(
                    text = stringResource(Res.string.email_verification_button_check),
                    onClick = { viewModel.onEvent(EmailVerificationEvent.CheckVerificationClicked) },
                    fullWidth = true
                )
                AparkButton(
                    text = stringResource(Res.string.email_verification_button_resend),
                    onClick = { viewModel.onEvent(EmailVerificationEvent.ResendEmailClicked) },
                    variant = AparkButtonVariant.Tonal,
                    fullWidth = true
                )
                AparkButton(
                    text = stringResource(Res.string.email_verification_button_back),
                    onClick = { viewModel.onEvent(EmailVerificationEvent.BackToLoginClicked) },
                    variant = AparkButtonVariant.Ghost,
                    fullWidth = true
                )
            }
        }
    ) {
        // El sobre, con el isotipo en su esquina. Decorativo: el título ya lo dice.
        Box(Modifier.size(120.dp)) {
            Box(
                Modifier.size(120.dp).clip(RoundedCornerShape(36.dp)).background(c.brandSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Email, contentDescription = null, tint = c.brand, modifier = Modifier.size(60.dp))
            }
            // Con un aro del color del fondo, que lo separa del sobre.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp)
                    .background(c.bgBase, RoundedCornerShape(15.dp))
                    .padding(4.dp)
            ) {
                AparkMark(40.dp)
            }
        }

        val description = stringResource(Res.string.email_verification_description, state.email)
        AuthHeader(
            stringResource(Res.string.email_verification_title),
            buildAnnotatedString {
                // El email, en negrita y en el color del texto: es lo que hay que comprobar.
                val start = description.indexOf(state.email).takeIf { state.email.isNotEmpty() } ?: -1
                if (start < 0) {
                    append(description)
                } else {
                    append(description.substring(0, start))
                    withStyle(SpanStyle(color = c.textPrimary, fontWeight = FontWeight.SemiBold)) { append(state.email) }
                    append(description.substring(start + state.email.length))
                }
            }
        )

        InfoNote(stringResource(Res.string.email_verification_spam))
    }
}
