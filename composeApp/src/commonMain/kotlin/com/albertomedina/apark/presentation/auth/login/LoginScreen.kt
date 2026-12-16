@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.albertomedina.apark.presentation.auth.login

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
import apark.composeapp.generated.resources.email_label
import apark.composeapp.generated.resources.forgot_password
import apark.composeapp.generated.resources.login_button
import apark.composeapp.generated.resources.login_create_one
import apark.composeapp.generated.resources.login_lead
import apark.composeapp.generated.resources.login_no_account
import apark.composeapp.generated.resources.login_title
import apark.composeapp.generated.resources.password_label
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
 * Iniciar sesión, como en el lienzo (spec 031): atrás a la entrada, Google —y Apple, cuando esté—
 * arriba, «o con tu email» y el formulario, y abajo el botón y crear una cuenta.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel = koinViewModel(),
    onNavigateToHome: (String) -> Unit,
    onNavigateToVerify: () -> Unit,
    onNavigateToResetPassword: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSnackbarMessage by remember { mutableStateOf<SnackbarMessage?>(null) }
    // Las llaves de error del login social, que tiene su propio ViewModel.
    var socialError by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(state.shouldNavigate) {
        if (state.shouldNavigate) {
            onNavigateToHome(state.email)
            viewModel.onEvent(LoginEvent.OnNavigated)
        }
    }
    LaunchedEffect(state.shouldVerificate) {
        if (state.shouldVerificate) {
            onNavigateToVerify()
            viewModel.onEvent(LoginEvent.OnNavigated)
        }
    }
    LaunchedEffect(state.shouldResetPassword) {
        if (state.shouldResetPassword) {
            onNavigateToResetPassword()
            viewModel.onEvent(LoginEvent.OnNavigated)
        }
    }
    LaunchedEffect(state.shouldRegister) {
        if (state.shouldRegister) {
            onNavigateToRegister()
            viewModel.onEvent(LoginEvent.OnNavigated)
        }
    }

    // El ViewModel emite llaves, no textos; `getErrorMessage` las traduce, y la que no conozca sale
    // como un error genérico, nunca como el texto técnico de Firebase.
    val loginText = state.snackbarMessage?.let { getErrorMessage(it.message) }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            activeSnackbarMessage = msg
            snackbarHostState.showSnackbar(
                message = loginText ?: "",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            viewModel.onEvent(LoginEvent.ErrorDismissed)
        }
    }
    val socialText = socialError?.let { getErrorMessage(it) }
    LaunchedEffect(socialError) {
        if (socialText == null) return@LaunchedEffect
        activeSnackbarMessage = SnackbarMessage.Error(socialText)
        snackbarHostState.showSnackbar(socialText, withDismissAction = true, duration = SnackbarDuration.Long)
        socialError = null
    }

    val login = {
        keyboardController?.hide()
        viewModel.onEvent(LoginEvent.LoginClicked)
    }

    AuthScaffold(
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        message = activeSnackbarMessage,
        bottom = {
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                AparkButton(text = stringResource(Res.string.login_button), onClick = login, fullWidth = true)
            }
            // Si no caben en una línea, el enlace baja a la siguiente: con la letra grande se quedaba en «Inicia».
            FlowRow(horizontalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.login_no_account), style = AparKTheme.type.bodyS, color = AparKTheme.colors.textSecondary)
                AparkLink(stringResource(Res.string.login_create_one), onClick = { viewModel.onEvent(LoginEvent.RegisterClicked) })
            }
        }
    ) {
        AuthHeader(stringResource(Res.string.login_title), stringResource(Res.string.login_lead))

        SocialSignInButtons(onSignedIn = { onNavigateToHome(state.email) }, onError = { socialError = it })

        OrDivider(stringResource(Res.string.auth_or_email))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AparkTextField(
                value = state.email,
                onValueChange = { viewModel.onEvent(LoginEvent.EmailChanged(it)) },
                label = stringResource(Res.string.email_label),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            PasswordField(
                value = state.password,
                onValueChange = { viewModel.onEvent(LoginEvent.PasswordChanged(it)) },
                label = stringResource(Res.string.password_label),
                modifier = Modifier.fillMaxWidth(),
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { login() })
            )
            AparkLink(
                stringResource(Res.string.forgot_password),
                onClick = { viewModel.onEvent(LoginEvent.ResetPasswordClicked) },
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
