package com.albertomedina.apark.presentation.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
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
@Composable
fun EntryScreen(onCreateAccount: () -> Unit, onSignIn: () -> Unit) {
    LightStatusBarIcons()
    val c = AparKTheme.colors
    Column(Modifier.fillMaxSize().background(c.bgBase)) {
        Box(
            Modifier.fillMaxWidth().weight(0.59f).background(c.brandFill),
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
                AparkWordmark(44.sp, color = c.onBrand, kColor = c.onBrand)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(0.41f)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(Res.string.entry_title), style = AparKTheme.type.titleL, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            Text(stringResource(Res.string.entry_body), style = AparKTheme.type.bodyL, color = c.textSecondary)
            Spacer(Modifier.weight(1f))
            AparkButton(text = stringResource(Res.string.entry_create), onClick = onCreateAccount, fullWidth = true)
            AparkButton(
                text = stringResource(Res.string.entry_sign_in),
                onClick = onSignIn,
                variant = AparkButtonVariant.Tonal,
                fullWidth = true
            )
        }
    }
}
