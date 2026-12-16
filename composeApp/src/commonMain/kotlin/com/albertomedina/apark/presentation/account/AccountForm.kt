package com.albertomedina.apark.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.back
import apark.composeapp.generated.resources.done
import com.albertomedina.apark.presentation.components.AparkButton
import com.albertomedina.apark.presentation.components.AparkButtonVariant
import com.albertomedina.apark.presentation.components.AparkTopBar
import com.albertomedina.apark.presentation.navigation.TabShellDefaults
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.getErrorMessage
import org.jetbrains.compose.resources.stringResource

/**
 * El armazón de los formularios de la cuenta: atrás y el título arriba, como el resto de pantallas
 * del rediseño (spec 031), y el contenido, que se desplaza y sube con el teclado. Sin barra de
 * pestañas, que es lo que declaran sus destinos.
 */
@Composable
internal fun AccountFormScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        contentWindowInsets = TabShellDefaults.contentWindowInsets,
        topBar = {
            AparkTopBar(
                title = title,
                navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                navigationDescription = stringResource(Res.string.back),
                onNavigate = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/**
 * El botón de enviar, que se convierte en un indicador mientras la petición está en marcha. Con
 * [destructive], en rojo: borrar la cuenta.
 */
@Composable
internal fun ColumnScope.SubmitButton(
    text: String,
    isSubmitting: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Spacer(Modifier.height(4.dp))
    if (isSubmitting) {
        CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
    } else {
        AparkButton(
            text = text,
            onClick = onClick,
            variant = if (destructive) AparkButtonVariant.Danger else AparkButtonVariant.Primary,
            fullWidth = true
        )
    }
}

/** Un fallo que no es de ningún campo: en el formulario mismo, junto al botón que lo provocó. */
@Composable
internal fun GeneralError(key: String?) {
    key ?: return
    Text(text = getErrorMessage(key), color = AparKTheme.colors.danger, style = AparKTheme.type.bodyS)
}

/** Un texto que explica, en gris: lo que va a pasar, o lo que hace falta. */
@Composable
internal fun FormHint(text: String) {
    Text(text = text, style = AparKTheme.type.bodyS, color = AparKTheme.colors.textSecondary)
}

/** Lo que se ve cuando la operación ha salido bien: qué ha pasado, y qué toca ahora. */
@Composable
internal fun ColumnScope.AccountFormDone(icon: ImageVector, title: String, body: String, onDone: () -> Unit) {
    val c = AparKTheme.colors
    Spacer(Modifier.height(36.dp))
    Box(
        Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(c.brandSoft)
            .align(Alignment.CenterHorizontally),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = c.brand, modifier = Modifier.size(40.dp))
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = title,
        style = AparKTheme.type.titleL,
        color = c.textPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading() }
    )
    Text(
        text = body,
        style = AparKTheme.type.bodyL,
        color = c.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(12.dp))
    AparkButton(text = stringResource(Res.string.done), onClick = onDone, fullWidth = true)
}
