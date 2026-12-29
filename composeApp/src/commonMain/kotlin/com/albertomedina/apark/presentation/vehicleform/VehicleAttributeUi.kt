package com.albertomedina.apark.presentation.vehicleform

import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.AirportShuttle
import androidx.compose.material.icons.outlined.RvHookup
import androidx.compose.material.icons.outlined.Garage
import androidx.compose.ui.graphics.vector.ImageVector
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.EmissionsLabel
import com.albertomedina.apark.domain.model.Fuel
import com.albertomedina.apark.domain.model.Powertrain
import com.albertomedina.apark.domain.model.VehicleAvatar
import com.albertomedina.apark.domain.model.VehicleColor
import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.ui.theme.RealWorldColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Los textos de cada código. Un código que esta versión no conoce ya llega como OTHER desde
// `fromCode`, o como `null` en el color y la etiqueta, así que aquí no hay caso desconocido que
// tratar (criterio 7).

val VehicleType.label: StringResource
    get() = when (this) {
        VehicleType.CAR -> Res.string.vehicle_type_car
        VehicleType.MOTORCYCLE -> Res.string.vehicle_type_motorcycle
        VehicleType.VAN -> Res.string.vehicle_type_van
        VehicleType.MOTORHOME -> Res.string.vehicle_type_motorhome
        VehicleType.OTHER -> Res.string.vehicle_type_other
    }

val VehicleType?.icon: ImageVector
    get() = when (this) {
        VehicleType.CAR -> Icons.Outlined.DirectionsCar
        VehicleType.MOTORCYCLE -> Icons.Outlined.TwoWheeler
        VehicleType.VAN -> Icons.Outlined.AirportShuttle
        VehicleType.MOTORHOME -> Icons.Outlined.RvHookup
        VehicleType.OTHER, null -> Icons.Outlined.Garage
    }

/** Los nombres de los avatares (spec 036). Los que son un tipo se llaman como él. */
val VehicleAvatar.label: StringResource
    get() = when (this) {
        VehicleAvatar.HATCHBACK -> Res.string.avatar_hatchback
        VehicleAvatar.SEDAN -> Res.string.avatar_sedan
        VehicleAvatar.WAGON -> Res.string.avatar_wagon
        VehicleAvatar.SUV -> Res.string.avatar_suv
        VehicleAvatar.VAN -> Res.string.vehicle_type_van
        VehicleAvatar.MOTORHOME -> Res.string.vehicle_type_motorhome
        VehicleAvatar.MOTORCYCLE -> Res.string.vehicle_type_motorcycle
    }

val Powertrain.label: StringResource
    get() = when (this) {
        Powertrain.COMBUSTION -> Res.string.powertrain_combustion
        Powertrain.MILD_HYBRID -> Res.string.powertrain_mild_hybrid
        Powertrain.HYBRID -> Res.string.powertrain_hybrid
        Powertrain.PLUG_IN_HYBRID -> Res.string.powertrain_plug_in_hybrid
        Powertrain.ELECTRIC -> Res.string.powertrain_electric
        Powertrain.FUEL_CELL -> Res.string.powertrain_fuel_cell
        Powertrain.OTHER -> Res.string.powertrain_other
    }

val Fuel.label: StringResource
    get() = when (this) {
        Fuel.PETROL -> Res.string.fuel_petrol
        Fuel.DIESEL -> Res.string.fuel_diesel
        Fuel.LPG -> Res.string.fuel_lpg
        Fuel.NATURAL_GAS -> Res.string.fuel_natural_gas
        Fuel.HYDROGEN -> Res.string.fuel_hydrogen
        Fuel.OTHER -> Res.string.fuel_other
    }

/** El nombre de cada color: lo que lee el lector de pantalla en la paleta (criterio 10). */
val VehicleColor.label: StringResource
    get() = when (this) {
        VehicleColor.WHITE -> Res.string.color_white
        VehicleColor.BLACK -> Res.string.color_black
        VehicleColor.GREY -> Res.string.color_grey
        VehicleColor.SILVER -> Res.string.color_silver
        VehicleColor.BLUE -> Res.string.color_blue
        VehicleColor.RED -> Res.string.color_red
        VehicleColor.GREEN -> Res.string.color_green
        VehicleColor.YELLOW -> Res.string.color_yellow
        VehicleColor.ORANGE -> Res.string.color_orange
        VehicleColor.BROWN -> Res.string.color_brown
        VehicleColor.PINK -> Res.string.color_pink
        VehicleColor.PURPLE -> Res.string.color_purple
    }

/**
 * La muestra de cada color. Son colores de carrocería y no del tema, así que no cambian en modo
 * oscuro; el borde de la paleta es lo que hace visible el blanco o el negro.
 */
val VehicleColor.swatch: Color
    get() = when (this) {
        VehicleColor.WHITE -> RealWorldColors.bodyWhite
        VehicleColor.BLACK -> RealWorldColors.bodyBlack
        VehicleColor.GREY -> RealWorldColors.bodyGrey
        VehicleColor.SILVER -> RealWorldColors.bodySilver
        VehicleColor.BLUE -> RealWorldColors.bodyBlue
        VehicleColor.RED -> RealWorldColors.bodyRed
        VehicleColor.GREEN -> RealWorldColors.bodyGreen
        VehicleColor.YELLOW -> RealWorldColors.bodyYellow
        VehicleColor.ORANGE -> RealWorldColors.bodyOrange
        VehicleColor.BROWN -> RealWorldColors.bodyBrown
        VehicleColor.PINK -> RealWorldColors.bodyPink
        VehicleColor.PURPLE -> RealWorldColors.bodyPurple
    }

val EmissionsLabel.label: StringResource
    get() = when (this) {
        EmissionsLabel.ZERO -> Res.string.emissions_zero
        EmissionsLabel.ECO -> Res.string.emissions_eco
        EmissionsLabel.C -> Res.string.emissions_c
        EmissionsLabel.B -> Res.string.emissions_b
        EmissionsLabel.NONE -> Res.string.emissions_none
    }

/** Los colores de la pegatina de la DGT, para reconocerla de un vistazo. Sin etiqueta, ninguno. */
val EmissionsLabel.badgeColor: Color?
    get() = when (this) {
        EmissionsLabel.ZERO -> RealWorldColors.labelZero
        EmissionsLabel.ECO -> RealWorldColors.labelEco
        EmissionsLabel.C -> RealWorldColors.labelC
        EmissionsLabel.B -> RealWorldColors.labelB
        EmissionsLabel.NONE -> null
    }
