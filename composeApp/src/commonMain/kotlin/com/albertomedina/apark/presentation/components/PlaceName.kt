package com.albertomedina.apark.presentation.components

import androidx.compose.runtime.Composable
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.place_unnamed
import com.albertomedina.apark.domain.model.Vehicle
import org.jetbrains.compose.resources.stringResource

/**
 * Cómo se nombra una ubicación predeterminada en un texto: su nombre, o «su plaza» si se guardó sin él
 * (spec 031). El botón de la tarjeta, en cambio, se queda con la casa sola.
 */
@Composable
fun Vehicle.DefaultPlace.textName(): String = name.ifBlank { stringResource(Res.string.place_unnamed) }
