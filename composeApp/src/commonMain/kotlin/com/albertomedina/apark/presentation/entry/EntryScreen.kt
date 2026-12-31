package com.albertomedina.apark.presentation.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.entry_body
import apark.composeapp.generated.resources.entry_create
import apark.composeapp.generated.resources.entry_sign_in
import apark.composeapp.generated.resources.entry_title
import apark.composeapp.generated.resources.privacy_policy
import apark.composeapp.generated.resources.privacy_policy_url
import apark.composeapp.generated.resources.terms
import apark.composeapp.generated.resources.terms_url
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkLink
import com.albertomedina.apark.presentation.components.AparkMark
import com.albertomedina.apark.presentation.components.AparkWordmark
import com.albertomedina.apark.presentation.components.MapSketch
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.ui.theme.LightStatusBarIcons
import org.jetbrains.compose.resources.stringResource

/**
 * La entrada (spec 031): la marca sobre el azul, con unas calles al 9 % detrás, y las dos puertas,
 * crear cuenta o entrar con la que ya se tiene. Aquí se llega tras el carrusel y al cerrar sesión.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryScreen(onCreateAccount: () -> Unit, onSignIn: () -> Unit) {
    LightStatusBarIcons()
    val c = AparKTheme.colors
    val uriHandler = LocalUriHandler.current
    // El texto y los botones miden lo que necesiten, y como poco el 41 % de abajo; el azul, lo que
    // quede. Con un reparto fijo, la letra grande dejaba «Ya tengo cuenta» cortado por abajo.
    BoxWithConstraints(Modifier.fillMaxSize().background(c.bgBase)) {
    val bottomMin = maxHeight * 0.41f
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().weight(1f).clipToBounds().background(c.brandFill),
            contentAlignment = Alignment.Center
        ) {
            MapSketch(c.onBrand.copy(alpha = 0.09f), c.onBrand.copy(alpha = 0.09f), Modifier.fillMaxSize())
            Column(
                Modifier.statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // El aro translúcido del lienzo, alrededor del isotipo.
                Box(
                    Modifier
                        .shadow(20.dp, RoundedCornerShape(36.dp))
                        .background(c.onBrand.copy(alpha = 0.18f), RoundedCornerShape(36.dp))
                        .padding(4.dp)
                ) {
                    AparkMark(112.dp)
                }
                // Es el logo, no texto: no crece con la letra del sistema.
                AparkWordmark(with(LocalDensity.current) { 44.dp.toSp() }, color = c.onBrand, kColor = c.onBrand)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = bottomMin)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(Res.string.entry_title), style = AparKTheme.type.titleL, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text(stringResource(Res.string.entry_body), style = AparKTheme.type.bodyL, color = c.textSecondary)
            }
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AparkButton(text = stringResource(Res.string.entry_create), onClick = onCreateAccount, fullWidth = true)
                AparkButton(
                    text = stringResource(Res.string.entry_sign_in),
                    onClick = onSignIn,
                    variant = AparkButtonVariant.Tonal,
                    fullWidth = true
                )
                // Antes de dar ningún dato: toda cuenta nueva pasa por aquí, también las de Google y Apple.
                val termsUrl = stringResource(Res.string.terms_url)
                val policyUrl = stringResource(Res.string.privacy_policy_url)
                FlowRow(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.Center) {
                    AparkLink(stringResource(Res.string.terms), onClick = { runCatching { uriHandler.openUri(termsUrl) } })
                    AparkLink(stringResource(Res.string.privacy_policy), onClick = { runCatching { uriHandler.openUri(policyUrl) } })
                }
            }
        }
    }
    }
}
