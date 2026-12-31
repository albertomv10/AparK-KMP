package com.albertomedina.apark.presentation.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.account_sign_out
import apark.composeapp.generated.resources.privacy_policy
import apark.composeapp.generated.resources.privacy_policy_url
import apark.composeapp.generated.resources.terms_accept
import apark.composeapp.generated.resources.terms_intro
import apark.composeapp.generated.resources.terms_point_adults
import apark.composeapp.generated.resources.terms_point_content
import apark.composeapp.generated.resources.terms_point_report
import apark.composeapp.generated.resources.terms_point_surveillance
import apark.composeapp.generated.resources.terms_privacy_updated
import apark.composeapp.generated.resources.terms_read
import apark.composeapp.generated.resources.terms_title
import apark.composeapp.generated.resources.terms_url
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.ui.theme.AparKTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * Las normas de uso (spec 037): lo esencial, el enlace a la página entera y dos salidas, aceptar o cerrar
 * sesión. Sale una vez por cuenta, antes de las pestañas. El texto se desplaza; los botones, no.
 */
@Composable
fun TermsScreen(state: TermsUiState, onAccept: () -> Unit, onSignOut: () -> Unit) {
    val c = AparKTheme.colors
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().background(c.bgBase).safeDrawingPadding().padding(horizontal = 24.dp)
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 40.dp, bottom = 16.dp)
        ) {
            Text(
                stringResource(Res.string.terms_title),
                style = AparKTheme.type.display,
                color = c.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Res.string.terms_intro), style = AparKTheme.type.bodyL, color = c.textSecondary)
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Point(Icons.Outlined.PersonOutline, stringResource(Res.string.terms_point_adults))
                Point(Icons.Outlined.Block, stringResource(Res.string.terms_point_content))
                Point(Icons.Outlined.VisibilityOff, stringResource(Res.string.terms_point_surveillance))
                Point(Icons.Outlined.Flag, stringResource(Res.string.terms_point_report))
            }
            Spacer(Modifier.height(16.dp))
            val termsUrl = stringResource(Res.string.terms_url)
            val policyUrl = stringResource(Res.string.privacy_policy_url)
            // Los enlaces llevan 8 dp de margen propio: se corren para quedar alineados con el texto.
            AparkLink(
                stringResource(Res.string.terms_read),
                onClick = { runCatching { uriHandler.openUri(termsUrl) } },
                modifier = Modifier.offset(x = (-8).dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.terms_privacy_updated), style = AparKTheme.type.bodyS, color = c.textSecondary)
            AparkLink(
                stringResource(Res.string.privacy_policy),
                onClick = { runCatching { uriHandler.openUri(policyUrl) } },
                modifier = Modifier.offset(x = (-8).dp)
            )
        }
        Column(Modifier.padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AparkButton(
                text = stringResource(Res.string.terms_accept),
                onClick = onAccept,
                enabled = !state.isSigningOut,
                fullWidth = true
            )
            AparkButton(
                text = stringResource(Res.string.account_sign_out),
                onClick = onSignOut,
                variant = AparkButtonVariant.Ghost,
                enabled = !state.isSigningOut,
                fullWidth = true
            )
        }
    }
}

@Composable
private fun Point(icon: ImageVector, text: String) {
    val c = AparKTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = c.brand, modifier = Modifier.size(24.dp))
        Text(text, style = AparKTheme.type.body, color = c.textPrimary, modifier = Modifier.weight(1f))
    }
}

/**
 * Mientras se pregunta al servidor si la cuenta ya aceptó: el fondo liso, y el indicador solo si tarda.
 * Pasa una vez por móvil; después lo sabe él y no se ve.
 */
@Composable
fun TermsChecking() {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(500)
        slow = true
    }
    Box(Modifier.fillMaxSize().background(AparKTheme.colors.bgBase), contentAlignment = Alignment.Center) {
        if (slow) CircularProgressIndicator()
    }
}
