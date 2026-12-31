package com.albertomedina.apark.presentation.terms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.account_sign_out
import apark.composeapp.generated.resources.privacy_policy_url
import apark.composeapp.generated.resources.terms_check_accept
import apark.composeapp.generated.resources.terms_check_accept_link
import apark.composeapp.generated.resources.terms_check_policy
import apark.composeapp.generated.resources.terms_check_policy_link
import apark.composeapp.generated.resources.terms_continue
import apark.composeapp.generated.resources.terms_title
import apark.composeapp.generated.resources.terms_url
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.ui.theme.AparKTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * Las normas de uso y la política de privacidad (spec 037): dos casillas, con el enlace a cada página, y dos
 * salidas, continuar o cerrar sesión. Sale una vez por cuenta, antes de las pestañas. El texto se desplaza;
 * los botones, no.
 *
 * Las normas se **aceptan** y la política se **lee**: es información, no un acuerdo, y pedir que se acepte la
 * haría pasar por un consentimiento, que en el RGPD es otra cosa y se puede retirar.
 */
@Composable
fun TermsScreen(state: TermsUiState, onAccept: () -> Unit, onSignOut: () -> Unit) {
    val c = AparKTheme.colors
    // Sobreviven a salir al navegador a leerlas, que es justo lo que se hace desde aquí.
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    var policyRead by rememberSaveable { mutableStateOf(false) }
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
            Spacer(Modifier.height(20.dp))
            CheckRow(
                text = stringResource(Res.string.terms_check_accept),
                link = stringResource(Res.string.terms_check_accept_link),
                url = stringResource(Res.string.terms_url),
                checked = termsAccepted,
                onCheckedChange = { termsAccepted = it }
            )
            CheckRow(
                text = stringResource(Res.string.terms_check_policy),
                link = stringResource(Res.string.terms_check_policy_link),
                url = stringResource(Res.string.privacy_policy_url),
                checked = policyRead,
                onCheckedChange = { policyRead = it }
            )
        }
        Column(Modifier.padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AparkButton(
                text = stringResource(Res.string.terms_continue),
                onClick = onAccept,
                enabled = termsAccepted && policyRead && !state.isSigningOut,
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

/**
 * Una casilla con su frase, que acaba en un enlace. Tocar [link] abre [url]; tocar lo demás la marca.
 *
 * El enlace es una pieza aparte, no un `LinkAnnotation` dentro del texto: si uno de esos se parte en dos
 * líneas, Compose hace tocable todo el rectángulo que las contiene, y tocar la frase abría la página.
 */
@Composable
private fun CheckRow(text: String, link: String, url: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = AparKTheme.colors
    val uriHandler = LocalUriHandler.current
    val style = AparKTheme.type.bodyL
    // La casilla, de 24 dp, centrada en la primera línea, que baja 4 dp y crece con el tamaño de letra.
    val boxTop = with(LocalDensity.current) { (4.dp + style.fontSize.toDp() * 0.6f - 12.dp).coerceAtLeast(0.dp) }
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .heightIn(min = 56.dp)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.padding(top = boxTop),
            colors = CheckboxDefaults.colors(checkedColor = c.brandFill, uncheckedColor = c.textSecondary, checkmarkColor = c.onBrand)
        )
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text,
                style = style,
                color = c.textPrimary,
                // El lector de pantalla dice la frase entera en la casilla, y después el enlace aparte.
                modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { contentDescription = "$text $link" }
            )
            // Sin el margen táctil de 48 dp que añade Compose, que se comería media frase de encima.
            val exact = LocalViewConfiguration.current.let {
                remember(it) { object : ViewConfiguration by it { override val minimumTouchTargetSize = DpSize.Zero } }
            }
            CompositionLocalProvider(LocalViewConfiguration provides exact) {
                Text(
                    link,
                    style = style.copy(fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline),
                    color = c.brand,
                    // Sin el `runCatching`, un móvil sin navegador cerraría la app.
                    modifier = Modifier
                        .clickable { runCatching { uriHandler.openUri(url) } }
                        .padding(vertical = 4.dp)
                )
            }
        }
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
