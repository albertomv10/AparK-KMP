package com.albertomedina.apark.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.apple_account_exists_text
import apark.composeapp.generated.resources.apple_account_exists_title
import apark.composeapp.generated.resources.done
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.back
import apark.composeapp.generated.resources.google_login
import com.albertomedina.apark.presentation.auth.social.SocialLoginEvent
import com.albertomedina.apark.presentation.auth.social.SocialLoginViewModel
import com.albertomedina.apark.presentation.components.AparkSnackbar
import com.albertomedina.apark.presentation.components.AparkDialog
import com.albertomedina.apark.presentation.components.AppleSignInButton
import com.albertomedina.apark.presentation.components.GoogleSignInButton
import com.albertomedina.apark.presentation.components.RoundIconButton
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import com.albertomedina.apark.utils.SnackbarMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * El armazón de las pantallas de acceso (spec 031): atrás arriba, si lo hay; el contenido, que se
 * desplaza; y [bottom], las acciones, siempre a la vista y encima del teclado.
 */
@Composable
internal fun AuthScaffold(
    onBack: (() -> Unit)?,
    snackbarHostState: SnackbarHostState,
    message: SnackbarMessage?,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) { data -> AparkSnackbar(data, message) } },
        topBar = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                if (onBack != null) {
                    RoundIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(Res.string.back), onBack)
                }
            }
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = bottom
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            content = content
        )
    }
}

/** El título grande de la pantalla y lo que la explica, debajo. */
@Composable
internal fun AuthHeader(title: String, subtitle: AnnotatedString) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = AparKTheme.type.display, color = AparKTheme.colors.textPrimary, modifier = Modifier.semantics { heading() })
        Text(subtitle, style = AparKTheme.type.bodyL, color = AparKTheme.colors.textSecondary)
    }
}

@Composable
internal fun AuthHeader(title: String, subtitle: String) = AuthHeader(title, AnnotatedString(subtitle))

/** «o con tu email», entre los botones sociales y el formulario. */
@Composable
internal fun OrDivider(text: String) {
    val c = AparKTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = c.borderSubtle)
        Text(text, style = AparKTheme.type.label, color = c.textTertiary)
        HorizontalDivider(Modifier.weight(1f), color = c.borderSubtle)
    }
}

/** Una nota en gris con su icono: lo que conviene saber, sin ser un error. */
@Composable
internal fun InfoNote(text: String) {
    val c = AparKTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AparkRadius.card))
            .background(c.bgSubtle)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
        Text(text, style = AparKTheme.type.bodyS, color = c.textSecondary)
    }
}

/**
 * Entrar con Apple —solo en iOS, y cuando esté activado— y con Google. Lo comparten iniciar sesión y
 * crear cuenta: con una cuenta social las dos cosas son la misma.
 *
 * @param onError recibe una llave de `getErrorMessage`, para el aviso de la pantalla.
 */
@Composable
internal fun SocialSignInButtons(
    onSignedIn: () -> Unit,
    onError: (String) -> Unit,
    viewModel: SocialLoginViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(state.signedIn) {
        if (state.signedIn) {
            onSignedIn()
            viewModel.onEvent(SocialLoginEvent.SignedInHandled)
        }
    }
    LaunchedEffect(state.errorKey) {
        val key = state.errorKey ?: return@LaunchedEffect
        onError(key)
        viewModel.onEvent(SocialLoginEvent.ErrorShown)
    }
    // Su email ya tenía cuenta (spec 032): que entre como siempre, y al llegar a las pestañas se le
    // vuelve a pedir Apple para añadirlo.
    if (state.accountExists) {
        AparkDialog(
            onDismissRequest = { viewModel.onEvent(SocialLoginEvent.AccountExistsDismissed) },
            title = stringResource(Res.string.apple_account_exists_title),
            confirmLabel = stringResource(Res.string.done),
            onConfirm = { viewModel.onEvent(SocialLoginEvent.AccountExistsDismissed) },
            text = { Text(stringResource(Res.string.apple_account_exists_text)) }
        )
    }
    if (state.isLoading) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppleSignInButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { viewModel.onEvent(SocialLoginEvent.AppleClicked) }
        )
        GoogleSignInButton(
            modifier = Modifier.fillMaxWidth(),
            buttonText = stringResource(Res.string.google_login),
            onTokenReceived = { idToken, accessToken -> viewModel.onEvent(SocialLoginEvent.GoogleTokenReceived(idToken, accessToken)) },
            onError = { viewModel.onEvent(SocialLoginEvent.Failed(it)) }
        )
    }
}
