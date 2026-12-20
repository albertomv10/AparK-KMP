package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * «Continuar con Apple». La plataforma decide si existe: solo se compone en iOS. Tocarlo no abre nada
 * por sí mismo: quien lo usa pide la autorización a `AppleAuth` (spec 032), que es lo que deja abrir
 * la misma hoja desde *Cuenta* o al borrar la cuenta, sin botón de por medio.
 */
@Composable
expect fun AppleSignInButton(
    modifier: Modifier = Modifier,
    text: String? = null,
    onClick: () -> Unit
)
