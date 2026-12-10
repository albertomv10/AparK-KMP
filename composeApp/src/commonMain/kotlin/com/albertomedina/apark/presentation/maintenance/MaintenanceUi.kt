package com.albertomedina.apark.presentation.maintenance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.*
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.presentation.components.dayText
import com.albertomedina.apark.presentation.components.euroText
import com.albertomedina.apark.presentation.components.groupedNumber
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** El nombre de cada tipo de intervención (spec 027). La ITV y la revisión, como en los vencimientos. */
val MaintenanceType.label: StringResource
    get() = when (this) {
        MaintenanceType.SERVICE -> Res.string.reminder_kind_service
        MaintenanceType.OIL -> Res.string.maintenance_type_oil
        MaintenanceType.TYRES -> Res.string.maintenance_type_tyres
        MaintenanceType.BRAKES -> Res.string.maintenance_type_brakes
        MaintenanceType.BATTERY -> Res.string.maintenance_type_battery
        MaintenanceType.ITV -> Res.string.reminder_kind_itv
        MaintenanceType.REPAIR -> Res.string.maintenance_type_repair
        MaintenanceType.CUSTOM -> Res.string.maintenance_type_custom
    }

val MaintenanceType.icon: ImageVector
    get() = when (this) {
        MaintenanceType.SERVICE -> Icons.Default.Build
        MaintenanceType.OIL -> Icons.Default.OilBarrel
        MaintenanceType.TYRES -> Icons.Default.TireRepair
        MaintenanceType.BRAKES -> Icons.Default.DiscFull
        MaintenanceType.BATTERY -> Icons.Default.BatteryChargingFull
        @Suppress("DEPRECATION")
        MaintenanceType.ITV -> Icons.Default.FactCheck
        MaintenanceType.REPAIR -> Icons.Default.CarRepair
        MaintenanceType.CUSTOM -> Icons.Default.Handyman
    }

/**
 * Lo que se enseña como nombre: el del tipo, o el suyo si es «Otro». Una «Otro» sin nombre —un tipo
 * que solo conoce una versión más nueva— sale como «Intervención».
 */
@Composable
fun MaintenanceRecord.displayName(): String = when (val type = maintenanceType) {
    MaintenanceType.CUSTOM -> title.ifBlank { stringResource(Res.string.maintenance_default_name) }
    else -> stringResource(type.label)
}

/** «12 mar 2026 · 85.000 km · 120,00 €», con solo lo que tenga. */
@Composable
fun MaintenanceRecord.summary(): String = listOfNotNull(
    day?.let { dayText(it) },
    km?.let { stringResource(Res.string.maintenance_km, groupedNumber(it)) },
    costCents?.let { euroText(it) }
).joinToString(" · ")

/** El icono de un tipo en un círculo de su color, como el de los vencimientos. Decorativo. */
@Composable
fun MaintenanceTypeIcon(
    type: MaintenanceType,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp
) {
    Box(
        modifier.size(size).background(color.copy(alpha = 0.16f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(type.icon, contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
    }
}
