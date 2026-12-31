package com.albertomedina.apark.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import apark.composeapp.generated.resources.account_link_apple
import apark.composeapp.generated.resources.account_link_apple_hint
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.auth.SignInProvider
import com.albertomedina.apark.domain.model.initialOf
import com.albertomedina.apark.domain.settings.ThemeMode
import com.albertomedina.apark.presentation.components.AparkRow
import com.albertomedina.apark.presentation.components.AvatarSize
import com.albertomedina.apark.presentation.components.PersonAvatar
import com.albertomedina.apark.presentation.components.RoundIconButton
import com.albertomedina.apark.presentation.components.RowGroup
import com.albertomedina.apark.presentation.notifications.NotificationSettingsSection
import com.albertomedina.apark.presentation.components.SectionTitle
import com.albertomedina.apark.presentation.components.SegmentedControl
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.AparkRadius
import com.albertomedina.apark.utils.appVersionName
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.ui.platform.LocalUriHandler
import apark.composeapp.generated.resources.account_about
import apark.composeapp.generated.resources.account_licenses
import apark.composeapp.generated.resources.privacy_policy
import apark.composeapp.generated.resources.privacy_policy_url
import apark.composeapp.generated.resources.terms
import apark.composeapp.generated.resources.terms_url
import androidx.compose.material.icons.outlined.Gavel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Cuenta: quién eres y cómo se comporta la app.
 *
 * Una sola pantalla y no «Cuenta → Ajustes»: para cinco opciones, una pantalla intermedia es
 * ceremonia. Cuando las notificaciones traigan varios interruptores, esas sí abrirán su subpantalla.
 * Ver `docs/NAVIGATION.md`.
 *
 * Aquí vive ahora el cierre de sesión, que estaba en un menú de tres puntos sobre el mapa: es una
 * acción de cuenta, no de mapa.
 *
 * Desde la spec 011 la cuenta se puede editar. El nombre se cambia en un diálogo, porque es una
 * edición rápida. El email y la contraseña llevan a su propia pantalla, y solo si la cuenta tiene
 * contraseña: a quien entró con Google o Apple se le explica de dónde viene su identidad, en vez de
 * esconderle las opciones sin decir nada.
 */
@Composable
fun AccountScreen(
    viewModel: AccountViewModel = koinViewModel(),
    onNavigateToChangeEmail: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToDeleteAccount: () -> Unit,
    onNavigateToLicenses: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val c = AparKTheme.colors
    val uriHandler = LocalUriHandler.current

    state.appleLinkResult?.let { result ->
        AppleLinkResultDialog(result, onDismiss = { viewModel.onEvent(AccountEvent.AppleLinkResultShown) })
    }

    state.nameDialog?.let { dialog ->
        EditNameDialog(
            state = dialog,
            currentName = state.name,
            onNameChange = { viewModel.onEvent(AccountEvent.NameDraftChanged(it)) },
            onSave = { viewModel.onEvent(AccountEvent.NameSaveClicked) },
            onDismiss = { viewModel.onEvent(AccountEvent.NameDialogDismissed) }
        )
    }

    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        // El título grande, como en *Vehículos* (spec 031).
        topBar = {
            Text(
                stringResource(Res.string.tab_account),
                style = AparKTheme.type.titleL,
                color = c.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
                    .semantics { heading() }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileCard(
                name = state.name,
                email = state.email,
                onEditName = { viewModel.onEvent(AccountEvent.EditNameClicked) }
            )

            SectionTitle(stringResource(Res.string.account_access), start = 4.dp)
            RowGroup {
                if (state.provider.canChangeCredentials) {
                    AparkRow(
                        title = stringResource(Res.string.account_change_email),
                        subtitle = state.email,
                        icon = Icons.Outlined.Mail,
                        divider = true,
                        onClick = onNavigateToChangeEmail,
                        trailing = { Chevron() }
                    )
                    AparkRow(
                        title = stringResource(Res.string.account_change_password),
                        subtitle = "••••••••",
                        icon = Icons.Outlined.Key,
                        divider = state.canLinkApple,
                        onClick = onNavigateToChangePassword,
                        trailing = { Chevron() }
                    )
                } else {
                    // A quien entró con Google o Apple se le explica de dónde viene su identidad, en
                    // vez de esconderle las opciones sin decir nada.
                    AparkRow(
                        title = stringResource(
                            if (state.provider == SignInProvider.APPLE) Res.string.account_managed_by_apple
                            else Res.string.account_managed_by_google
                        ),
                        icon = Icons.Outlined.Info,
                        titleColor = c.textSecondary,
                        divider = state.canLinkApple
                    )
                }
                // Para entrar también con Apple: sobre todo quien oculta su email, que si no acabaría
                // con una segunda cuenta vacía (spec 032, criterio 10b).
                if (state.canLinkApple) {
                    AparkRow(
                        title = stringResource(Res.string.account_link_apple),
                        subtitle = stringResource(Res.string.account_link_apple_hint),
                        icon = Icons.Outlined.Link,
                        onClick = { viewModel.onEvent(AccountEvent.LinkAppleClicked) }.takeUnless { state.isLinkingApple },
                        trailing = {
                            if (state.isLinkingApple) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Chevron()
                        }
                    )
                }
            }

            SectionTitle(stringResource(Res.string.account_theme), start = 4.dp)
            SegmentedControl(
                options = ThemeMode.entries.map { stringResource(it.label()) },
                selected = ThemeMode.entries.indexOf(state.themeMode),
                onSelect = { viewModel.onEvent(AccountEvent.ThemeSelected(ThemeMode.entries[it])) }
            )

            // Qué avisos quiere (spec 033).
            NotificationSettingsSection()

            // Qué se hace con sus datos, y lo que la app usa de otros (spec 034). La política va en la web,
            // en el idioma de la app: Google Play la pide en una dirección pública y enlazada desde aquí.
            SectionTitle(stringResource(Res.string.account_about), start = 4.dp)
            RowGroup {
                val termsUrl = stringResource(Res.string.terms_url)
                val policyUrl = stringResource(Res.string.privacy_policy_url)
                AparkRow(
                    title = stringResource(Res.string.terms),
                    icon = Icons.Outlined.Gavel,
                    divider = true,
                    onClick = { runCatching { uriHandler.openUri(termsUrl) } },
                    trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(20.dp)) }
                )
                AparkRow(
                    title = stringResource(Res.string.privacy_policy),
                    icon = Icons.Outlined.PrivacyTip,
                    divider = true,
                    onClick = { runCatching { uriHandler.openUri(policyUrl) } },
                    trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(20.dp)) }
                )
                AparkRow(
                    title = stringResource(Res.string.account_licenses),
                    icon = Icons.Outlined.Description,
                    onClick = onNavigateToLicenses,
                    trailing = { Chevron() }
                )
            }

            Spacer(Modifier.height(12.dp))
            RowGroup {
                if (state.isSigningOut) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator() }
                } else {
                    AparkRow(
                        title = stringResource(Res.string.account_sign_out),
                        icon = Icons.AutoMirrored.Outlined.Logout,
                        divider = true,
                        onClick = { viewModel.onEvent(AccountEvent.SignOutClicked) }
                    )
                }
                // Lo último de la pantalla, y debajo de cerrar sesión: es lo que menos se usa y lo que
                // no tiene vuelta atrás. Lleva a su propia pantalla, que explica qué se pierde antes de
                // pedir nada (spec 012).
                AparkRow(
                    title = stringResource(Res.string.account_delete),
                    subtitle = stringResource(Res.string.account_delete_hint),
                    icon = Icons.Outlined.DeleteForever,
                    iconTint = c.danger,
                    iconBackground = c.dangerBg,
                    titleColor = c.danger,
                    onClick = onNavigateToDeleteAccount
                )
            }

            if (state.error) {
                Text(
                    text = stringResource(Res.string.error_sign_out),
                    color = c.danger,
                    style = AparKTheme.type.bodyS,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (appVersionName.isNotBlank()) {
                Text(
                    "AparK $appVersionName",
                    style = AparKTheme.type.caption,
                    color = c.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
        }
    }
}

/**
 * Quién eres: tu inicial, tu nombre y tu email, y cambiar el nombre. Sin nombre, las tarjetas enseñan
 * el email a los demás miembros: invitar a ponerlo es más útil que dejar el hueco vacío.
 *
 * La inicial va en el azul de la marca y no en un color de persona: ese depende de cada vehículo.
 */
@Composable
private fun ProfileCard(name: String, email: String, onEditName: () -> Unit) {
    val c = AparKTheme.colors
    val shape = RoundedCornerShape(AparkRadius.card)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.bgSurface)
            .border(1.dp, c.borderSubtle, shape)
            .clickable(onClick = onEditName)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PersonAvatar(initialOf(name, email), c.brandFill, size = AvatarSize.L, textColor = c.onBrand)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (name.isBlank()) {
                Text(stringResource(Res.string.account_name_placeholder), style = AparKTheme.type.bodyStrong.copy(fontSize = 18.sp), color = c.brand)
            } else {
                Text(name, style = AparKTheme.type.bodyStrong.copy(fontSize = 18.sp), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(email, style = AparKTheme.type.rowSub, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RoundIconButton(Icons.Outlined.Edit, stringResource(Res.string.account_edit_name), onEditName)
    }
}

/** La flecha de una fila que lleva a otra pantalla. */
@Composable
private fun Chevron() {
    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = AparKTheme.colors.textTertiary)
}

private fun ThemeMode.label() = when (this) {
    ThemeMode.SYSTEM -> Res.string.account_theme_system
    ThemeMode.LIGHT -> Res.string.account_theme_light
    ThemeMode.DARK -> Res.string.account_theme_dark
}
