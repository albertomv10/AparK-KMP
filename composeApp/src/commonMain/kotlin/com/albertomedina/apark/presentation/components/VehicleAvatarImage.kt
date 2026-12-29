package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.avatar_hatchback_detail
import apark.composeapp.generated.resources.avatar_hatchback_paint
import apark.composeapp.generated.resources.avatar_motorcycle_detail
import apark.composeapp.generated.resources.avatar_motorcycle_paint
import apark.composeapp.generated.resources.avatar_motorhome_detail
import apark.composeapp.generated.resources.avatar_motorhome_paint
import apark.composeapp.generated.resources.avatar_sedan_detail
import apark.composeapp.generated.resources.avatar_sedan_paint
import apark.composeapp.generated.resources.avatar_suv_detail
import apark.composeapp.generated.resources.avatar_suv_paint
import apark.composeapp.generated.resources.avatar_van_detail
import apark.composeapp.generated.resources.avatar_van_paint
import apark.composeapp.generated.resources.avatar_wagon_detail
import apark.composeapp.generated.resources.avatar_wagon_paint
import com.albertomedina.apark.domain.model.VehicleAvatar
import com.albertomedina.apark.domain.model.VehicleColor
import com.albertomedina.apark.presentation.vehicleform.swatch
import com.albertomedina.apark.ui.theme.RealWorldColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * El avatar de un vehículo (spec 036), en el color de su carrocería; sin color, en gris. Es
 * decorativo: no se anuncia, porque el nombre está siempre a su lado.
 *
 * Cada uno son dos imágenes del mismo render (`tools/avatars`): la pintura, en gris y con su sombra,
 * que se tiñe; y el detalle, lo que no cambia de color —cristales, ruedas, luces— y el brillo.
 */
@Composable
fun VehicleAvatarImage(avatar: VehicleAvatar, colorCode: String, modifier: Modifier = Modifier) {
    val paint = VehicleColor.fromCode(colorCode).avatarPaint
    Box(modifier.aspectRatio(2f)) {
        // Multiplicar respeta las luces y las sombras del render, y deja negra la sombra del suelo.
        Image(
            painterResource(avatar.paint), contentDescription = null, modifier = Modifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(paint, BlendMode.Modulate)
        )
        Image(painterResource(avatar.detail), contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}

/**
 * El color con el que se tiñe. Es el de la muestra, salvo el negro: multiplicar por él dejaba una
 * mancha sin formas, que en modo oscuro se perdía contra la tarjeta.
 */
private val VehicleColor?.avatarPaint: Color
    get() = when (this) {
        null -> RealWorldColors.bodyGrey
        VehicleColor.BLACK -> RealWorldColors.bodyBlackPaint
        else -> swatch
    }

private val VehicleAvatar.paint: DrawableResource
    get() = when (this) {
        VehicleAvatar.HATCHBACK -> Res.drawable.avatar_hatchback_paint
        VehicleAvatar.SEDAN -> Res.drawable.avatar_sedan_paint
        VehicleAvatar.WAGON -> Res.drawable.avatar_wagon_paint
        VehicleAvatar.SUV -> Res.drawable.avatar_suv_paint
        VehicleAvatar.VAN -> Res.drawable.avatar_van_paint
        VehicleAvatar.MOTORHOME -> Res.drawable.avatar_motorhome_paint
        VehicleAvatar.MOTORCYCLE -> Res.drawable.avatar_motorcycle_paint
    }

private val VehicleAvatar.detail: DrawableResource
    get() = when (this) {
        VehicleAvatar.HATCHBACK -> Res.drawable.avatar_hatchback_detail
        VehicleAvatar.SEDAN -> Res.drawable.avatar_sedan_detail
        VehicleAvatar.WAGON -> Res.drawable.avatar_wagon_detail
        VehicleAvatar.SUV -> Res.drawable.avatar_suv_detail
        VehicleAvatar.VAN -> Res.drawable.avatar_van_detail
        VehicleAvatar.MOTORHOME -> Res.drawable.avatar_motorhome_detail
        VehicleAvatar.MOTORCYCLE -> Res.drawable.avatar_motorcycle_detail
    }
