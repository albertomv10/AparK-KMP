package com.albertomedina.apark.presentation.auth.resetPassword

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.email_label
import apark.composeapp.generated.resources.error_invalid_email
import apark.composeapp.generated.resources.error_unknown
import apark.composeapp.generated.resources.reset_password_description
import apark.composeapp.generated.resources.reset_password_description_success
import apark.composeapp.generated.resources.reset_password_google_note
import apark.composeapp.generated.resources.reset_password_resend_button
import apark.composeapp.generated.resources.reset_password_send_button
import apark.composeapp.generated.resources.reset_password_title
import apark.composeapp.generated.resources.success_reset_password_sent
import com.albertomedina.apark.presentation.auth.AuthHeader
import com.albertomedina.apark.presentation.auth.AuthScaffold
import com.albertomedina.apark.presentation.auth.InfoNote
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkTextField
import com.albertomedina.apark.utils.SnackbarMessage
import com.albertomedina.apark.utils.getErrorMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Recuperar la contraseña (spec 031): el email, una nota para quien entró con Google —que no tiene
 * contraseña de AparK— y el botón abajo. Enviado, el texto lo dice y el botón pasa a reenviar.
 */
@Composable
fun ResetPasswordScreen(
    viewModel: ResetPassWordViewmodel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    val translatedText = when (state.snackbarMessage?.message) {
        "success_reset_password_sent" -> stringResource(Res.string.success_reset_password_sent)
        "error_invalid_email" -> stringResource(Res.string.error_invalid_email)
        null -> null
        else -> stringResource(Res.string.error_unknown)
    }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            activeSnackbarMessage = msg
            snackbarHostState.showSnackbar(
                message = translatedText ?: "",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            viewModel.onEvent(ResetPasswordEvent.ErrorDismissed)
        }
    }

    val send = {
        keyboardController?.hide()
        viewModel.onEvent(ResetPasswordEvent.ResetPasswordClicked)
    }

    AuthScaffold(
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        message = activeSnackbarMessage,
        bottom = {
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                AparkButton(
                    text = stringResource(if (state.emailSent) Res.string.reset_password_resend_button else Res.string.reset_password_send_button),
                    onClick = send,
                    fullWidth = true
                )
            }
        }
    ) {
        AuthHeader(
            stringResource(Res.string.reset_password_title),
            stringResource(if (state.emailSent) Res.string.reset_password_description_success else Res.string.reset_password_description)
        )
        AparkTextField(
            value = state.email,
            onValueChange = { viewModel.onEvent(ResetPasswordEvent.EmailChanged(email = it)) },
            label = stringResource(Res.string.email_label),
            modifier = Modifier.fillMaxWidth(),
            isError = state.emailError != null,
            supportingText = state.emailError?.let { getErrorMessage(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { send() })
        )
        InfoNote(stringResource(Res.string.reset_password_google_note))
    }
}
