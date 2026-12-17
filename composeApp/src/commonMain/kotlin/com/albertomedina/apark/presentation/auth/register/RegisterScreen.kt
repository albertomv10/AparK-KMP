@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.albertomedina.apark.presentation.auth.register

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.auth_or_email
import apark.composeapp.generated.resources.confirm_password_label
import apark.composeapp.generated.resources.email_label
import apark.composeapp.generated.resources.password_label
import apark.composeapp.generated.resources.register_button
import apark.composeapp.generated.resources.register_have_account
import apark.composeapp.generated.resources.register_sign_in
import apark.composeapp.generated.resources.register_subtitle
import apark.composeapp.generated.resources.register_title
import com.albertomedina.apark.presentation.auth.AuthHeader
import com.albertomedina.apark.presentation.auth.AuthScaffold
import com.albertomedina.apark.presentation.auth.OrDivider
import com.albertomedina.apark.presentation.auth.SocialSignInButtons
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.presentation.components.AparkTextField
import com.albertomedina.apark.presentation.components.PasswordField
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.SnackbarMessage
import com.albertomedina.apark.utils.getErrorMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Crear una cuenta, como en el lienzo (spec 031): los botones sociales arriba —con Google, crear y
 * entrar son lo mismo—, «o con tu email» y el formulario, y abajo el botón e iniciar sesión.
 */
@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel = koinViewModel(),
    onNavigateToVerify: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }
    var socialError by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(state.shouldNavigateToVerify) {
        if (state.shouldNavigateToVerify) {
            onNavigateToVerify()
            viewModel.onEvent(RegisterEvent.OnNavigated)
        }
    }

    // El ViewModel emite llaves, no textos: se traducen aquí, que es donde hay recursos.
    val snackbarText = state.snackbarMessage?.let { getErrorMessage(it.message) }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            activeSnackbarMessage = msg
            snackbarHostState.showSnackbar(
                message = snackbarText ?: "",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            viewModel.onEvent(RegisterEvent.ErrorDismissed)
        }
    }
    val socialText = socialError?.let { getErrorMessage(it) }
    LaunchedEffect(socialError) {
        if (socialText == null) return@LaunchedEffect
        activeSnackbarMessage = SnackbarMessage.Error(socialText)
        snackbarHostState.showSnackbar(socialText, withDismissAction = true, duration = SnackbarDuration.Long)
        socialError = null
    }

    val register = {
        keyboardController?.hide()
        viewModel.onEvent(RegisterEvent.RegisterClicked)
    }

    AuthScaffold(
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        message = activeSnackbarMessage,
        bottom = {
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                AparkButton(text = stringResource(Res.string.register_button), onClick = register, fullWidth = true)
            }
            // Si no caben en una línea, el enlace baja a la siguiente: con la letra grande se quedaba en «Inicia».
            FlowRow(horizontalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.register_have_account), style = AparKTheme.type.bodyS, color = AparKTheme.colors.textSecondary)
                AparkLink(stringResource(Res.string.register_sign_in), onClick = onNavigateToLogin)
            }
        }
    ) {
        AuthHeader(stringResource(Res.string.register_title), stringResource(Res.string.register_subtitle))

        SocialSignInButtons(onSignedIn = onNavigateToHome, onError = { socialError = it })

        OrDivider(stringResource(Res.string.auth_or_email))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AparkTextField(
                value = state.email,
                onValueChange = { viewModel.onEvent(RegisterEvent.EmailChanged(it)) },
                label = stringResource(Res.string.email_label),
                modifier = Modifier.fillMaxWidth(),
                isError = state.emailError != null,
                supportingText = state.emailError?.let { getErrorMessage(it) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            PasswordField(
                value = state.password,
                onValueChange = { viewModel.onEvent(RegisterEvent.PasswordChanged(it)) },
                label = stringResource(Res.string.password_label),
                modifier = Modifier.fillMaxWidth(),
                errorKey = state.passwordError
            )
            PasswordField(
                value = state.confirmPassword,
                onValueChange = { viewModel.onEvent(RegisterEvent.ConfirmPasswordChanged(it)) },
                label = stringResource(Res.string.confirm_password_label),
                modifier = Modifier.fillMaxWidth(),
                errorKey = state.confirmPasswordError,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { register() })
            )
        }
    }
}
